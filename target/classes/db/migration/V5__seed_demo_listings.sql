-- =====================================================================
-- EcoLoop AI — V5: demo marketplace data
-- Hyderabad area, within range of the demo buyer so
-- search/matching demos work with distance constraints.
--
-- Demo users:
--   seller = 2
--   buyer  = 3
--   (see V4)
-- =====================================================================

-- Demo buyer operates from Hyderabad so distance filters demo cleanly.
UPDATE users
SET
    location = 'Hyderabad',
    latitude = 17.4123480,
    longitude = 78.4747130
WHERE email = 'buyer@ecoloop.ai';


-- ---------------------------------------------------------------------
-- Demo Listing 1: Wood Sawdust
-- ---------------------------------------------------------------------
INSERT INTO listings
    (seller_id, material_name, category_id, description, quantity, unit,
     quality, price_per_unit, currency, location, latitude, longitude,
     availability, status, classified_material, classified_category,
     classification_method, images, created_at)
SELECT
    2,
    'Wood Sawdust',
    c.id,
    'Fine brown powder from furniture cutting. Ideal for particle board, briquettes and compost.',
    6000,
    'KG',
    'Grade A',
    7.00,
    'INR',
    'Hyderabad',
    17.4123480,
    78.4747130,
    'AVAILABLE',
    'ACTIVE',
    'Wood Sawdust',
    'Biomass',
    'LOCAL',
    JSON_ARRAY(),
    CURRENT_TIMESTAMP
FROM categories c
WHERE c.name = 'Biomass';


-- ---------------------------------------------------------------------
-- Demo Listing 2: Rice Husk
-- ---------------------------------------------------------------------
INSERT INTO listings
    (seller_id, material_name, category_id, description, quantity, unit,
     quality, price_per_unit, currency, location, latitude, longitude,
     availability, status, classified_material, classified_category,
     classification_method, images, created_at)
SELECT
    2,
    'Rice Husk',
    c.id,
    'Clean rice husk from milling, excellent for biofuel, briquettes and building material.',
    12000,
    'KG',
    'Grade A',
    2.50,
    'INR',
    'Hyderabad',
    17.5235730,
    78.3834120,
    'AVAILABLE',
    'ACTIVE',
    'Rice Husk',
    'Biomass',
    'LOCAL',
    JSON_ARRAY(),
    CURRENT_TIMESTAMP
FROM categories c
WHERE c.name = 'Biomass';


-- ---------------------------------------------------------------------
-- Demo Listing 3: HDPE Scrap
-- ---------------------------------------------------------------------
INSERT INTO listings
    (seller_id, material_name, category_id, description, quantity, unit,
     quality, price_per_unit, currency, location, latitude, longitude,
     availability, status, classified_material, classified_category,
     classification_method, images, created_at)
SELECT
    2,
    'HDPE Scrap',
    c.id,
    'Clean HDPE drums and containers, crushed. Good for recycling into pipes and pellets.',
    3000,
    'KG',
    'Grade B',
    18.00,
    'INR',
    'Hyderabad',
    17.4123480,
    78.4747130,
    'AVAILABLE',
    'ACTIVE',
    'HDPE Scrap',
    'Plastics',
    'LOCAL',
    JSON_ARRAY(),
    CURRENT_TIMESTAMP
FROM categories c
WHERE c.name = 'Plastics';
