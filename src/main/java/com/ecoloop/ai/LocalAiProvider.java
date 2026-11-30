package com.ecoloop.ai;

import com.ecoloop.entity.Category;
import com.ecoloop.entity.Frequency;
import com.ecoloop.entity.Material;
import com.ecoloop.entity.Unit;
import com.ecoloop.repository.CategoryRepository;
import com.ecoloop.repository.MaterialAlternativeRepository;
import com.ecoloop.repository.MaterialRepository;
import com.ecoloop.util.TextUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * DETERMINISTIC LOCAL AI ENGINE (fallback provider).
 *
 * This is the default implementation and is deliberately transparent:
 *  - Classification: weighted keyword scoring over the canonical taxonomy
 *    (names, aliases, typical uses, category).
 *  - Semantic embeddings: TF-IDF + cosine similarity computed in Java over
 *    the material taxonomy corpus.
 *  - Alternatives: curated substitute graph stored in the database.
 *  - Intent extraction: regex + taxonomy matching.
 *
 * It is NOT a fake "AI": every result is deterministic, reproducible and
 * unit-tested. It exists so the application remains fully usable when no
 * external LLM is configured or available (spec: graceful AI fallback).
 * Replace/upgrade by setting ECOLOPO_AI_PROVIDER=openai.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LocalAiProvider implements AiProvider {

    private static final Pattern QUANTITY_PATTERN = Pattern.compile(
            "(\\d+(?:[.,]\\d+)?)\\s*(kg|kgs|kilogram|kilograms|tonne|ton|tonnes|tons|mt|metric\\s*ton|m3|cu\\s*m|cubic\\s*metre|cubic\\s*meter|litre|liter|litres|liters|ltrs?|pieces|pcs|bags|rolls|units)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern PRICE_PATTERN = Pattern.compile(
            "(?:under|below|max|maximum|upto|up\\s*to|less\\s*than)?\\s*(?:rs\\.?|₹|inr)?\\s*(\\d+(?:[.,]\\d+)?)\\s*(?:rs\\.?|₹|inr)?\\s*(?:per|/)\\s*(kg|tonne|ton|kgs|kg)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern DISTANCE_PATTERN = Pattern.compile(
            "within\\s*(\\d+(?:[.,]\\d+)?)\\s*(km|kms|kilometers?|kilometres?|miles)", Pattern.CASE_INSENSITIVE);
    private static final Pattern LOCATION_PATTERN = Pattern.compile(
            "(?:in|near|around|from|at)\\s+([A-Z][a-zA-Z]+(?:\\s+[A-Z][a-zA-Z]+)?)");

    private static final java.util.Set<String> FILLER_WORDS = java.util.Set.of(
            "india", "the", "this", "my", "our", "their", "your", "a", "an");

    private final MaterialRepository materialRepository;
    private final CategoryRepository categoryRepository;
    private final MaterialAlternativeRepository alternativeRepository;

    @Override
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public MaterialClassification classify(String materialName, String description) {

    String input = (materialName == null ? "" : materialName)
            + " "
            + (description == null ? "" : description);

    List<String> inputTokens = TextUtil.tokens(input);

    if (inputTokens.isEmpty()) {
        return new MaterialClassification(null, "Other", 0.0, "LOCAL");
    }

    // Exact name/alias match wins immediately.
    for (Material m : materialRepository.findAll()) {

        String normalizedMaterialName =
                TextUtil.normalize(materialName);

        boolean nameMatch =
                TextUtil.normalize(m.getName())
                        .equals(normalizedMaterialName);

        boolean aliasMatch =
                m.getAliases() != null
                        && m.getAliases().stream()
                        .filter(Objects::nonNull)
                        .anyMatch(a ->
                                TextUtil.normalize(a)
                                        .equals(normalizedMaterialName)
                        );

        if (nameMatch || aliasMatch) {
            return new MaterialClassification(
                    m.getName(),
                    m.getCategory().getName(),
                    0.99,
                    "LOCAL"
            );
        }
    }

    // Weighted token scoring over the taxonomy.
    Material best = null;
    double bestScore = 0;

    for (Material m : materialRepository.findAll()) {

        double score = scoreMaterial(m, inputTokens);

        if (score > bestScore) {
            bestScore = score;
            best = m;
        }
    }

    if (best == null || bestScore <= 0) {
        return new MaterialClassification(
                null,
                "Other",
                0.0,
                "LOCAL"
        );
    }

    double confidence =
            Math.min(0.98, 1 - Math.exp(-bestScore / 4.0));

    return new MaterialClassification(
            best.getName(),
            best.getCategory().getName(),
            confidence,
            "LOCAL"
    );
}

    private double scoreMaterial(Material m, List<String> inputTokens) {

    if (m.getCategory() == null) {
        return 0;
    }

    double score = 0;

    String nameN = TextUtil.normalize(m.getName());

    Set<String> nameTokens =
            new HashSet<>(TextUtil.tokens(m.getName()));

    Set<String> aliasTokens = new HashSet<>();

    if (m.getAliases() != null) {
        aliasTokens = m.getAliases().stream()
                .filter(Objects::nonNull)
                .flatMap(a -> TextUtil.tokens(a).stream())
                .collect(Collectors.toSet());
    }

    Set<String> categoryTokens =
            new HashSet<>(TextUtil.tokens(m.getCategory().getName()));

    String joinedInput =
            TextUtil.normalize(String.join(" ", inputTokens));

    // Check individual input tokens
    for (String tok : inputTokens) {

        if (nameTokens.contains(tok)) {
            score += 3;
        }

        if (aliasTokens.contains(tok)) {
            score += 2.5;
        }

        if (categoryTokens.contains(tok)) {
            score += 1;
        }
    }

    // Whole material name containment
    if (!nameN.isEmpty() && joinedInput.contains(nameN)) {
        score += 4;
    }

    // Whole alias containment
    if (m.getAliases() != null) {

        for (String alias : m.getAliases()) {

            if (alias == null) {
                continue;
            }

            String an = TextUtil.normalize(alias);

            if (!an.isEmpty() && joinedInput.contains(an)) {
                score += 3;
            }
        }
    }

    // Typical-use phrases
    if (m.getTypicalUses() != null) {

        for (String use : m.getTypicalUses()) {

            if (use == null) {
                continue;
            }

            String un = TextUtil.normalize(use);

            if (!un.isEmpty() && joinedInput.contains(un)) {
                score += 2;
            }
        }
    }

    return score;
}
    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public ExtractedIntent extractIntent(String query) {
        if (query == null || query.isBlank()) {
            return new ExtractedIntent(null, null, null, null, null, null, null, null, query);
        }
        String q = query.trim();

        BigDecimal quantity = null;
        Unit unit = null;
        Matcher qm = QUANTITY_PATTERN.matcher(q);
        if (qm.find()) {
            quantity = new BigDecimal(qm.group(1).replace(",", "."));
            unit = mapUnit(qm.group(2));
        }

        BigDecimal maxPrice = null;
        Matcher pm = PRICE_PATTERN.matcher(q);
        if (pm.find()) {
            maxPrice = new BigDecimal(pm.group(1).replace(",", "."));
        }

        BigDecimal maxDistance = null;
        Matcher dm = DISTANCE_PATTERN.matcher(q);
        if (dm.find()) {
            double d = Double.parseDouble(dm.group(1).replace(",", "."));
            maxDistance = BigDecimal.valueOf(dm.group(2).toLowerCase().startsWith("mile") ? d * 1.60934 : d);
        }

        Frequency frequency = Frequency.ONE_TIME;
        String lq = q.toLowerCase(Locale.ROOT);
        if (lq.contains("monthly") || lq.contains("every month")) {
            frequency = Frequency.MONTHLY;
        } else if (lq.contains("quarterly") || lq.contains("every quarter")) {
            frequency = Frequency.QUARTERLY;
        } else if (lq.contains("yearly") || lq.contains("annual")) {
            frequency = Frequency.YEARLY;
        }

        MaterialClassification cls = classify(q, null);
        String material = cls.materialName();
        String purpose = null;
        for (Material m : materialRepository.findAll()) {
            for (String use : m.getTypicalUses()) {
                if (!TextUtil.normalize(use).isEmpty()
                        && TextUtil.normalize(q).contains(TextUtil.normalize(use))) {
                    purpose = use;
                    break;
                }
            }
            if (purpose != null) {
                break;
            }
        }

        String location = null;
        Matcher lm = LOCATION_PATTERN.matcher(q);
        while (lm.find()) {
            String candidate = lm.group(1);
            String norm = TextUtil.normalize(candidate);
            if (norm.isEmpty() || FILLER_WORDS.contains(norm)) {
                continue;
            }
            // ignore candidates that are actually material names ("near sawdust")
            MaterialClassification locCls = classify(candidate, null);
            if (locCls.materialName() != null && locCls.confidence() > 0.8) {
                continue;
            }
            location = candidate;
            break;
        }

        return new ExtractedIntent(material, purpose, quantity, unit, location, maxPrice, maxDistance,
                frequency, query);
    }

    private Unit mapUnit(String raw) {
        String u = raw.toLowerCase(Locale.ROOT);
        if (u.startsWith("ton")) {
            return Unit.TONNE;
        }
        if (u.contains("m3") || u.startsWith("cu") || u.startsWith("cubic")) {
            return Unit.M3;
        }
        if (u.startsWith("lit") || u.equals("l")) {
            return Unit.LITRE;
        }
        if (u.startsWith("piece") || u.startsWith("pc")) {
            return Unit.PIECE;
        }
        if (u.startsWith("bag")) {
            return Unit.BAG;
        }
        if (u.startsWith("roll")) {
            return Unit.ROLL;
        }
        return Unit.KG;
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<AlternativeSuggestion> suggestAlternatives(String materialName) {
        Material target = findMaterial(materialName);
        if (target == null) {
            return List.of();
        }
        return alternativeRepository.findByMaterialIdOrderByRankAsc(target.getId()).stream()
                .map(a -> new AlternativeSuggestion(
                        a.getAlternativeMaterial().getName(),
                        a.getAlternativeMaterial().getCategory() == null ? "Other"
                                : a.getAlternativeMaterial().getCategory().getName(),
                        a.getReason(),
                        a.getRank()))
                .toList();
    }

    @Override
    public double[] embed(String text) {
        Map<String, Double> tfidf = tfidfVector(TextUtil.tokens(text), idf());
        return toDense(tfidf, idf().keySet());
    }

    @Override
    public double similarity(String queryText, String docText) {
        return semanticSimilarity(queryText, docText);
    }

    // ---------------- TF-IDF semantic similarity ----------------

    private record CorpusRow(String doc, Map<String, Integer> tf) {
    }

    private Map<String, Double> idfCache;

    /** Vocabulary + idf computed over the taxonomy corpus (materials + categories). */
    private synchronized Map<String, Double> idf() {
        if (idfCache != null) {
            return idfCache;
        }
        List<CorpusRow> rows = corpus();
        Map<String, Integer> df = new HashMap<>();
        for (CorpusRow row : rows) {
            for (String t : new HashSet<>(row.tf().keySet())) {
                df.merge(t, 1, Integer::sum);
            }
        }
        double n = Math.max(1, rows.size());
        Map<String, Double> idfMap = new HashMap<>();
        for (Map.Entry<String, Integer> e : df.entrySet()) {
            idfMap.put(e.getKey(), Math.log(1 + n / (1 + e.getValue())));
        }
        idfCache = idfMap;
        return idfMap;
    }

    private List<CorpusRow> corpus() {
        List<CorpusRow> rows = new ArrayList<>();
        for (Material m : materialRepository.findAll()) {
            StringBuilder sb = new StringBuilder(m.getName());
            for (String a : m.getAliases()) {
                sb.append(' ').append(a);
            }
            for (String u : m.getTypicalUses()) {
                sb.append(' ').append(u);
            }
            if (m.getCategory() != null) {
                sb.append(' ').append(m.getCategory().getName());
            }
            rows.add(new CorpusRow(sb.toString(), termFreq(TextUtil.tokens(sb.toString()))));
        }
        return rows;
    }

    private Map<String, Integer> termFreq(List<String> tokens) {
        Map<String, Integer> tf = new HashMap<>();
        for (String t : tokens) {
            tf.merge(t, 1, Integer::sum);
        }
        return tf;
    }

    private Map<String, Double> tfidfVector(List<String> tokens, Map<String, Double> idf) {
        Map<String, Integer> tf = termFreq(tokens);
        Map<String, Double> vec = new HashMap<>();
        for (Map.Entry<String, Integer> e : tf.entrySet()) {
            Double w = idf.get(e.getKey());
            if (w != null) {
                vec.put(e.getKey(), e.getValue() * w);
            }
        }
        return vec;
    }

    private double[] toDense(Map<String, Double> vec, Set<String> vocab) {
        double[] dense = new double[vocab.size()];
        int i = 0;
        for (String term : vocab) {
            dense[i++] = vec.getOrDefault(term, 0.0);
        }
        return dense;
    }

    /** Cosine similarity between the taxonomy corpus and the query. */
    public double semanticSimilarity(String queryText, String docText) {
        Map<String, Double> idf = idf();
        double[] q = toDense(tfidfVector(TextUtil.tokens(queryText), idf), idf.keySet());
        double[] d = toDense(tfidfVector(TextUtil.tokens(docText), idf), idf.keySet());
        return cosine(q, d);
    }

    public double cosine(double[] a, double[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("vector dimension mismatch");
        }
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        if (na == 0 || nb == 0) {
            return 0;
        }
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    // ---------------- helpers ----------------

    public Material findMaterial(String name) {
        if (name == null) {
            return null;
        }
        String n = TextUtil.normalize(name);
        for (Material m : materialRepository.findAll()) {
            if (TextUtil.normalize(m.getName()).equals(n)) {
                return m;
            }
            for (String a : m.getAliases()) {
                if (TextUtil.normalize(a).equals(n)) {
                    return m;
                }
            }
        }
        return null;
    }

    public List<Category> allCategories() {
        return categoryRepository.findAll();
    }

    @Override
    public String providerLabel() {
        return "Local engine";
    }
}
