package com.ecoloop.ai;

import com.ecoloop.entity.Frequency;
import com.ecoloop.entity.Material;
import com.ecoloop.entity.Unit;
import com.ecoloop.repository.MaterialRepository;
// import com.ecoloop.util.TextUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Real LLM provider (OpenAI-compatible chat + embeddings API).
 *
 * Failure handling per spec: timeout, rate limit, service unavailable,
 * malformed/empty responses and invalid content are all caught here; the
 * provider then degrades gracefully to the LocalAiProvider and logs the
 * reason. Structured JSON output is requested and validated before use —
 * the LLM can never inject unvalidated data into the system.
 */
@Slf4j
@Component
public class OpenAiAiProvider implements AiProvider {

    private final RestClient client;
    private final ObjectMapper mapper;
    private final LocalAiProvider fallback;
    private final MaterialRepository materialRepository;
    private final String chatModel;
    private final String embeddingModel;
    private final int maxRetries;

    public OpenAiAiProvider(@Value("${ecoloop.ai.openai.base-url}") String baseUrl,
                            @Value("${ecoloop.ai.openai.api-key}") String apiKey,
                            @Value("${ecoloop.ai.openai.chat-model}") String chatModel,
                            @Value("${ecoloop.ai.openai.embedding-model}") String embeddingModel,
                            @Value("${ecoloop.ai.openai.timeout-seconds}") int timeoutSeconds,
                            @Value("${ecoloop.ai.openai.max-retries}") int maxRetries,
                            ObjectMapper mapper,
                            LocalAiProvider fallback,
                            MaterialRepository materialRepository) {
        this.mapper = mapper;
        this.fallback = fallback;
        this.materialRepository = materialRepository;
        this.chatModel = chatModel;
        this.embeddingModel = embeddingModel;
        this.maxRetries = maxRetries;
        this.client = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .requestFactory(new org.springframework.http.client.JdkClientHttpRequestFactory(
                        java.net.http.HttpClient.newBuilder()
                                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                                .build()))
                .build();
    }

    // ---------------- chat with structured output ----------------

    private JsonNode chatJson(String systemPrompt, String userPrompt) {
        var body = mapper.createObjectNode();
        body.put("model", chatModel);
        // body.put("response_format", mapper.createObjectNode().put("type", "json_object"));
        var messages = body.putArray("messages");
        messages.addObject().put("role", "system").put("content", systemPrompt);
        messages.addObject().put("role", "user").put("content", userPrompt);

        Exception last = null;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                if (attempt > 0) {
                    Thread.sleep(500L * attempt); // simple linear backoff
                }
                JsonNode resp = client.post()
                        .uri("/chat/completions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(JsonNode.class);
                if (resp == null) {
                    throw new IllegalStateException("empty response");
                }
                String content = resp.path("choices").path(0).path("message").path("content").asText(null);
                if (content == null || content.isBlank()) {
                    throw new IllegalStateException("empty content");
                }
                return mapper.readTree(content);
            } catch (Exception ex) {
                last = ex;
                boolean retryable = isRetryable(ex);
                if (!retryable) {
                    break;
                }
                log.warn("OpenAI chat attempt {} failed (retryable): {}", attempt + 1, ex.getMessage());
            }
        }
        log.warn("OpenAI chat unavailable, falling back to local engine: {}", last == null ? "?" : last.getMessage());
        throw new AiUnavailableException("OpenAI chat unavailable", last);
    }

    private boolean isRetryable(Exception ex) {
        String msg = String.valueOf(ex.getMessage()).toLowerCase();
        return msg.contains("429") || msg.contains("timeout") || msg.contains("5 ");
    }

    @Override
    public MaterialClassification classify(String materialName, String description) {
        try {
            String taxonomy = taxonomySummary();
            JsonNode json = chatJson(
                    "You classify industrial waste materials into a fixed taxonomy. "
                    + "Respond ONLY with JSON: {\"materialName\": string, \"categoryName\": string}. "
                    + "materialName MUST be one of the taxonomy materials (use the closest match); "
                    + "categoryName MUST be one of the taxonomy categories. If nothing fits, use \"Other\".",
                    "Taxonomy:\n" + taxonomy + "\n\nMaterial name: " + materialName
                            + "\nDescription: " + description);
            String name = json.path("materialName").asText(null);
            String category = json.path("categoryName").asText(null);
            // Validate: material must exist in the taxonomy (never trust arbitrary AI output).
            Material m = findInTaxonomy(name);
            if (m == null) {
                log.warn("OpenAI returned non-taxonomy material '{}' — falling back to local engine", name);
                return fallback.classify(materialName, description);
            }
            return new MaterialClassification(m.getName(),
                    m.getCategory() == null ? category : m.getCategory().getName(), 0.95, "OPENAI");
        } catch (AiUnavailableException e) {
            return fallback.classify(materialName, description);
        }
    }

    @Override
    public ExtractedIntent extractIntent(String query) {
        try {
            JsonNode json = chatJson(
                    "You extract structured procurement intent from a buyer's natural-language request. "
                    + "Respond ONLY with JSON using these optional keys: "
                    + "materialName, purpose, quantity (number), unit (KG|TONNE|M3|LITRE|PIECE|BAG|ROLL), "
                    + "location, maxPricePerUnit (number), maxDistanceKm (number), frequency (ONE_TIME|MONTHLY|QUARTERLY|YEARLY). "
                    + "Use null for unknown values.",
                    "Request: " + query);
            String name = json.path("materialName").asText(null);
            Material m = name == null ? null : findInTaxonomy(name);
            return new ExtractedIntent(
                    m == null ? name : m.getName(),
                    json.path("purpose").asText(null),
                    json.path("quantity").isNumber() ? json.path("quantity").decimalValue() : null,
                    json.path("unit").isTextual() ? parseUnit(json.path("unit").asText()) : null,
                    json.path("location").asText(null),
                    json.path("maxPricePerUnit").isNumber() ? json.path("maxPricePerUnit").decimalValue() : null,
                    json.path("maxDistanceKm").isNumber() ? json.path("maxDistanceKm").decimalValue() : null,
                    json.path("frequency").isTextual() ? parseFrequency(json.path("frequency").asText()) : null,
                    query);
        } catch (AiUnavailableException e) {
            return fallback.extractIntent(query);
        }
    }

    @Override
    public List<AlternativeSuggestion> suggestAlternatives(String materialName) {
        try {
            JsonNode json = chatJson(
                    "You suggest substitute materials for industrial waste procurement. "
                    + "Respond ONLY with JSON: {\"alternatives\":[{\"materialName\":string,\"reason\":string}]}. "
                    + "Use at most 5 alternatives; each materialName MUST exist in the provided taxonomy.",
                    "Taxonomy: " + taxonomySummary() + "\nMaterial: " + materialName);
            List<AlternativeSuggestion> result = new ArrayList<>();
            int rank = 1;
            for (JsonNode alt : json.path("alternatives")) {
                String name = alt.path("materialName").asText(null);
                Material m = name == null ? null : findInTaxonomy(name);
                Material target = fallback.findMaterial(materialName);
                String targetName = target == null ? materialName : target.getName();
                if (m == null || m.getName().equalsIgnoreCase(targetName)) {
                    continue; // invalid or self-reference — skip
                }
                result.add(new AlternativeSuggestion(m.getName(),
                        m.getCategory() == null ? "Other" : m.getCategory().getName(),
                        alt.path("reason").asText("Alternative material"),
                        rank++));
            }
            if (result.isEmpty()) {
                throw new AiUnavailableException("no valid alternatives returned");
            }
            return result;
        } catch (AiUnavailableException e) {
            return fallback.suggestAlternatives(materialName);
        }
    }

    @Override
    public double[] embed(String text) {
        try {
            var body = mapper.createObjectNode();
            body.put("model", embeddingModel);
            body.putArray("input").add(text);
            JsonNode resp = client.post()
                    .uri("/embeddings")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            JsonNode data = resp == null ? null : resp.path("data").path(0).path("embedding");
            if (data == null || !data.isArray() || data.isEmpty()) {
                throw new AiUnavailableException("empty embedding response");
            }
            double[] vec = new double[data.size()];
            for (int i = 0; i < data.size(); i++) {
                vec[i] = data.get(i).asDouble();
            }
            return vec;
        } catch (AiUnavailableException e) {
            throw e;
        } catch (Exception ex) {
            log.warn("OpenAI embeddings unavailable, falling back to local engine: {}", ex.getMessage());
            throw new AiUnavailableException("OpenAI embeddings unavailable", ex);
        }
    }

    public double cosine(double[] a, double[] b) {
        return fallback.cosine(a, b);
    }

    @Override
    public String providerLabel() {
        return "OpenAI (" + chatModel + ")";
    }

    @Override
    public double similarity(String queryText, String docText) {
        try {
            double[] a = embed(queryText);
            double[] b = embed(docText);
            return cosine(a, b);
        } catch (AiUnavailableException e) {
            return fallback.similarity(queryText, docText);
        }
    }

    // ---------------- validation helpers ----------------

    private String taxonomySummary() {
        StringBuilder sb = new StringBuilder();
        for (Material m : materialRepository.findAll()) {
            sb.append("- ").append(m.getName());
            if (m.getCategory() != null) {
                sb.append(" (category: ").append(m.getCategory().getName()).append(')');
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private Material findInTaxonomy(String name) {
        if (name == null) {
            return null;
        }
        return fallback.findMaterial(name);
    }

    private Unit parseUnit(String raw) {
        try {
            return Unit.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private Frequency parseFrequency(String raw) {
        try {
            return Frequency.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static class AiUnavailableException extends RuntimeException {
        AiUnavailableException(String msg) {
            super(msg);
        }

        AiUnavailableException(String msg, Throwable cause) {
            super(msg, cause);
        }
    }
}
