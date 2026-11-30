-- =====================================================================
-- EcoLoop AI — V4: demo data
-- Clearly marked; safe to delete in production
--
-- Demo accounts:
--   admin@ecoloop.ai / Admin@123  (ADMIN)
--   seller@ecoloop.ai / Seller@123 (SELLER, "Green Boards")
--   buyer@ecoloop.ai / Buyer@123   (BUYER, "Eco Furniture")
--
-- Passwords are BCrypt-hashed (cost 10).
-- =====================================================================

INSERT INTO users
    (name, email, password_hash, phone, company_name, location,
     latitude, longitude, role, is_active)
VALUES
    ('EcoLoop Admin',
     'admin@ecoloop.ai',
     '$2b$10$0a4G5sVqutgFBZkdFoaxreWcLNFYq4X2jaIwpaqkBePcXMGJbnPA6',
     '+91-9000000001',
     'EcoLoop AI',
     'Hyderabad',
     17.3850440,
     78.4866710,
     'ADMIN',
     TRUE),

    ('Green Boards Pvt Ltd',
     'seller@ecoloop.ai',
     '$2b$10$cvf2kTqZc.Na0bDMzspsmutfb9wDq5f4r63guW1XBaP76rW5aGDYG',
     '+91-9000000002',
     'Green Boards',
     'Hyderabad',
     17.4123480,
     78.4747130,
     'SELLER',
     TRUE),

    ('Eco Furniture Works',
     'buyer@ecoloop.ai',
     '$2b$10$L00o9LkqKflMULUxpuKzueyiM7CwY4pJ0Lz.yDAk9oleY21EiCy/m',
     '+91-9000000003',
     'Eco Furniture',
     'Bengaluru',
     12.9715990,
     77.5945660,
     'BUYER',
     TRUE);