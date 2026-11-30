package com.ecoloop.util;

import com.ecoloop.entity.Unit;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class UnitConverterTest {

    @Test
    void sameUnitPassesThrough() {
        assertEquals(new BigDecimal("5000"), UnitConverter.convert(new BigDecimal("5000"), Unit.KG, Unit.KG));
    }

    @Test
    void tonneToKg() {
        assertEquals(new BigDecimal("5000"), UnitConverter.convert(new BigDecimal("5"), Unit.TONNE, Unit.KG));
    }

    @Test
    void kgToTonne() {
        assertEquals(new BigDecimal("5.000000"), UnitConverter.convert(new BigDecimal("5000"), Unit.KG, Unit.TONNE));
    }

    @Test
    void incompatibleUnitsReturnNull() {
        assertNull(UnitConverter.convert(new BigDecimal("5"), Unit.M3, Unit.KG));
        assertNull(UnitConverter.convert(new BigDecimal("5"), Unit.KG, Unit.LITRE));
    }

    @Test
    void rateTonnesToKgDivides() {
        // ₹6 per TONNE = ₹0.006 per KG
        assertEquals(0, new BigDecimal("0.006").compareTo(
                UnitConverter.convertRate(new BigDecimal("6"), Unit.TONNE, Unit.KG)));
    }

    @Test
    void rateKgToTonnesMultiplies() {
        // ₹6 per KG = ₹6000 per TONNE
        assertEquals(0, new BigDecimal("6000").compareTo(
                UnitConverter.convertRate(new BigDecimal("6"), Unit.KG, Unit.TONNE)));
    }

    @Test
    void rateSameUnitUnchanged() {
        assertEquals(new BigDecimal("6"), UnitConverter.convertRate(new BigDecimal("6"), Unit.KG, Unit.KG));
        assertNull(UnitConverter.convertRate(new BigDecimal("6"), Unit.KG, Unit.M3));
    }
}
