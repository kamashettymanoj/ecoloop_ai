-- =====================================================================
-- EcoLoop AI — V3: align tree-equivalent factor with the project spec
--
-- Spec worked example:
-- 500 kg reused wood sawdust
-- → 215 kg CO2 saved
-- → 0.8 m3 landfill reduction
-- → 10 trees equivalent
--
-- Therefore:
-- 20 trees per tonne
--
-- The biomass CO2 factor (0.43 kg/kg) already reproduces:
-- 500 × 0.43 = 215 kg CO2 saved.
--
-- Source: EcoLoop AI project specification,
-- Carbon Impact Agent example.
-- =====================================================================

UPDATE carbon_factors
SET
    trees_per_tonne = 20.0,
    source = CASE
        WHEN source LIKE '%EPA WARM%'
          OR source LIKE '%LCA%'
          OR source LIKE '%recycling%'
        THEN CONCAT(
            source,
            '; tree factor per project spec example (500 kg -> 10 trees)'
        )
        ELSE
            'EcoLoop AI project spec example: 500 kg -> 10 trees (20 trees/tonne)'
    END,
    updated_at = CURRENT_TIMESTAMP
WHERE trees_per_tonne = 45.93;