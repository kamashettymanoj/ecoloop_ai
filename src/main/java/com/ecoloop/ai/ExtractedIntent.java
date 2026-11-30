package com.ecoloop.ai;

import com.ecoloop.entity.Frequency;
import com.ecoloop.entity.Unit;

import java.math.BigDecimal;

/**
 * Structured extraction of a buyer's natural-language search or
 * procurement requirement. All fields optional — never trust AI output;
 * validated server-side before use.
 */
public record ExtractedIntent(
        String materialName,
        String purpose,
        BigDecimal quantity,
        Unit unit,
        String location,
        BigDecimal maxPricePerUnit,
        BigDecimal maxDistanceKm,
        Frequency frequency,
        String rawQuery
) {
}
