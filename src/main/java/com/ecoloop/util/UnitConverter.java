package com.ecoloop.util;

import com.ecoloop.entity.Unit;

import java.math.BigDecimal;

/**
 * Quantity/price unit conversion. Only mass units (KG ↔ TONNE) are
 * convertible; other units must match exactly. Returns null when a pair
 * cannot be converted — callers treat that as incompatible.
 */
public final class UnitConverter {

    private UnitConverter() {
    }

    /** Converts {@code value} in {@code from} to {@code to}; null when impossible. */
    public static BigDecimal convert(BigDecimal value, Unit from, Unit to) {
        if (value == null) {
            return null;
        }
        if (from == to) {
            return value;
        }
        if (from == Unit.TONNE && to == Unit.KG) {
            return value.multiply(BigDecimal.valueOf(1000));
        }
        if (from == Unit.KG && to == Unit.TONNE) {
            return value.divide(BigDecimal.valueOf(1000), 6, java.math.RoundingMode.HALF_UP);
        }
        return null;
    }

    /**
     * Converts a per-unit RATE ({@code price per `from` unit}) to a rate per
     * {@code to} unit. Direction is inverted vs {@link #convert}: ₹6/TONNE
     * is ₹0.006/KG. Null when the pair cannot be converted.
     */
    public static BigDecimal convertRate(BigDecimal ratePerFrom, Unit from, Unit to) {
        BigDecimal converted = convert(ratePerFrom, to, from);
        return converted;
    }
}
