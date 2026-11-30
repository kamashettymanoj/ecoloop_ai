-- =====================================================================
-- EcoLoop AI — V2: master data
-- MySQL 8.0+ · managed by Flyway
-- Categories, materials (aliases + uses), alternatives, carbon factors.
-- =====================================================================


-- ---------- categories ----------
INSERT INTO categories (id, name, description) VALUES
(1,  'Biomass',                    'Wood, agricultural and plant-based residues used as fuel, board, feed or compost'),
(2,  'Plastics',                   'Polymer scrap and regrind streams for recycling or reprocessing'),
(3,  'Metals',                     'Ferrous and non-ferrous scrap for remelting'),
(4,  'Paper & Cardboard',          'Paper, board and packaging waste for recycling'),
(5,  'Textiles',                   'Fabric and garment waste for recycling, wipers or insulation'),
(6,  'Glass',                      'Cullet and glass waste for remelting'),
(7,  'Construction & Demolition',  'C&D waste, rubble and mineral by-products for reuse'),
(8,  'Electronics',                'E-waste streams for component and metal recovery'),
(9,  'Chemicals & Solvents',       'Solvents, oils and chemical by-products for recovery'),
(10, 'Organic & Food Waste',       'Biodegradable waste for composting or biogas'),
(11, 'Rubber & Tyres',              'Rubber and tyre waste for crumb, recycling or pyrolysis'),
(12, 'Other',                       'Materials that do not fit another category');


-- ---------- materials ----------
-- PostgreSQL ARRAY[...] values have been converted to MySQL JSON arrays.

INSERT INTO materials
(id, category_id, name, aliases, typical_uses, description)
VALUES

-- Biomass
(1, 1, 'Wood Sawdust',
 JSON_ARRAY('saw dust','wood dust','furniture dust','wood powder','sawdust'),
 JSON_ARRAY('particle board','biofuel','compost','animal bedding','briquettes'),
 'Fine wood residue from cutting, sawing or sanding operations'),

(2, 1, 'Wood Chips',
 JSON_ARRAY('wood shavings','wood waste','chipped wood','wood scrap'),
 JSON_ARRAY('particle board','mulch','biofuel','compost'),
 'Chipped or shredded wood waste from timber processing'),

(3, 1, 'Rice Husk',
 JSON_ARRAY('rice hull','paddy husk','rice husk ash'),
 JSON_ARRAY('biofuel','building material','silica extraction','animal bedding'),
 'Outer husk of rice grains, a common agricultural residue'),

(4, 1, 'Coconut Shell',
 JSON_ARRAY('coconut husk','coir pith','coconut waste'),
 JSON_ARRAY('charcoal','activated carbon','biofuel','coir products'),
 'Hard shell and husk residue from coconut processing'),

(5, 1, 'Sugarcane Bagasse',
 JSON_ARRAY('bagasse','cane fibre','sugarcane waste'),
 JSON_ARRAY('biofuel','paper','packaging','board'),
 'Fibrous residue left after sugarcane crushing'),

(6, 1, 'Groundnut Shell',
 JSON_ARRAY('peanut shell','groundnut husk'),
 JSON_ARRAY('biofuel','animal feed','abrasive'),
 'Shell residue from groundnut processing'),

(7, 1, 'Corn Cob',
 JSON_ARRAY('maize cob','corn husk'),
 JSON_ARRAY('biofuel','animal feed','abrasive','chemicals'),
 'Cob residue from maize processing'),

(8, 1, 'Palm Kernel Shell',
 JSON_ARRAY('palm shell','pks'),
 JSON_ARRAY('biofuel','activated carbon'),
 'Hard shell fraction from palm oil milling'),

(9, 1, 'Wheat Straw',
 JSON_ARRAY('paddy straw','rice straw','cereal straw'),
 JSON_ARRAY('biofuel','paper','animal feed','packaging'),
 'Straw residue from wheat and paddy harvesting'),

(10, 1, 'Bamboo Waste',
 JSON_ARRAY('bamboo scrap','bamboo dust'),
 JSON_ARRAY('board','paper','biofuel','handicrafts'),
 'Bamboo offcuts and dust from processing'),


-- Plastics
(11, 2, 'Plastic Scrap',
 JSON_ARRAY('plastic waste','plastic regrind','mixed plastic'),
 JSON_ARRAY('recycling','pellets','injection moulding'),
 'Mixed or unspecified plastic waste stream'),

(12, 2, 'PET Scrap',
 JSON_ARRAY('pet bottles','pet waste','pet flakes','polyester bottles'),
 JSON_ARRAY('recycling','fibre','strapping','flakes'),
 'Polyethylene terephthalate waste, mainly bottles'),

(13, 2, 'HDPE Scrap',
 JSON_ARRAY('hdpe waste','hdpe drums','milk bottle scrap'),
 JSON_ARRAY('recycling','pipes','pellets'),
 'High-density polyethylene waste'),

(14, 2, 'LDPE Film',
 JSON_ARRAY('ldpe waste','plastic film','polythene scrap','stretch film'),
 JSON_ARRAY('recycling','pellets','carrier bags'),
 'Low-density polyethylene film waste'),

(15, 2, 'PP Scrap',
 JSON_ARRAY('polypropylene scrap','pp waste','pp bags'),
 JSON_ARRAY('recycling','pellets','woven bags'),
 'Polypropylene waste'),

(16, 2, 'PVC Scrap',
 JSON_ARRAY('pvc waste','pvc pipe scrap'),
 JSON_ARRAY('recycling','pipes','profiles'),
 'Polyvinyl chloride waste'),

(17, 2, 'ABS Scrap',
 JSON_ARRAY('abs waste','abs regrind'),
 JSON_ARRAY('recycling','injection moulding'),
 'Acrylonitrile butadiene styrene waste'),

(18, 2, 'Plastic Pellets',
 JSON_ARRAY('regrind','granules','plastic granules'),
 JSON_ARRAY('injection moulding','extrusion','manufacturing'),
 'Processed plastic granules from recycling'),


-- Metals
(19, 3, 'Aluminium Scrap',
 JSON_ARRAY('alu scrap','aluminium waste','alu cans'),
 JSON_ARRAY('remelting','casting','extrusion'),
 'Aluminium waste including cans, profiles and machining scrap'),

(20, 3, 'Steel Scrap',
 JSON_ARRAY('iron scrap','mild steel scrap','ms scrap'),
 JSON_ARRAY('steel making','rebar','casting'),
 'Ferrous scrap including structural and sheet steel'),

(21, 3, 'Copper Scrap',
 JSON_ARRAY('copper waste','cu scrap','copper wire'),
 JSON_ARRAY('smelting','wiring','alloys'),
 'Copper waste including wire, pipe and mill scale'),

(22, 3, 'Brass Scrap',
 JSON_ARRAY('brass waste','yellow scrap'),
 JSON_ARRAY('remelting','fittings','alloys'),
 'Brass machining and fixture waste'),

(23, 3, 'Stainless Steel Scrap',
 JSON_ARRAY('ss scrap','stainless waste'),
 JSON_ARRAY('remelting','utensils','alloys'),
 'Stainless steel waste'),

(24, 3, 'Zinc Scrap',
 JSON_ARRAY('zinc waste','galvanising dross'),
 JSON_ARRAY('remelting','galvanising'),
 'Zinc waste and galvanising residue'),

(25, 3, 'Lead Scrap',
 JSON_ARRAY('lead waste','battery lead'),
 JSON_ARRAY('remelting','batteries'),
 'Lead waste, mainly from batteries and cable sheathing'),


-- Paper & cardboard
(26, 4, 'Waste Paper',
 JSON_ARRAY('paper scrap','office paper waste','mixed paper'),
 JSON_ARRAY('recycling','packaging','tissue'),
 'Paper waste from offices, printing and packaging'),

(27, 4, 'Cardboard Waste',
 JSON_ARRAY('corrugated waste','carton waste','obo','kraft waste'),
 JSON_ARRAY('recycling','packaging','board'),
 'Corrugated and carton board waste'),

(28, 4, 'Newsprint Waste',
 JSON_ARRAY('newspaper waste','news waste'),
 JSON_ARRAY('recycling','egg trays','insulation'),
 'Waste newspapers and print'),


-- Textiles
(29, 5, 'Textile Waste',
 JSON_ARRAY('fabric waste','garment cut pieces','clothing waste'),
 JSON_ARRAY('recycling','rags','insulation','wipers'),
 'Post-industrial and post-consumer fabric waste'),

(30, 5, 'Cotton Waste',
 JSON_ARRAY('cotton dust','cotton yarn waste'),
 JSON_ARRAY('yarn','wipes','absorbents'),
 'Cotton fibre and yarn waste'),

(31, 5, 'Polyester Fabric Waste',
 JSON_ARRAY('polyester waste','synthetic fabric waste'),
 JSON_ARRAY('recycling','fibre','insulation'),
 'Polyester textile waste'),


-- Glass
(32, 6, 'Glass Scrap',
 JSON_ARRAY('broken glass','cullet','glass waste'),
 JSON_ARRAY('remelting','glass production','abrasive'),
 'Glass waste and cullet from any source'),

(33, 6, 'Glass Bottle Waste',
 JSON_ARRAY('bottle glass','container glass'),
 JSON_ARRAY('remelting','bottles','jars'),
 'Container glass waste'),


-- Construction
(34, 7, 'Construction Demolition Waste',
 JSON_ARRAY('c&d waste','rubble','demolition waste','debris'),
 JSON_ARRAY('aggregate','road base','backfill'),
 'Mixed construction and demolition debris'),

(35, 7, 'Concrete Waste',
 JSON_ARRAY('concrete rubble','old concrete','rcc waste'),
 JSON_ARRAY('aggregate','road base','blocks'),
 'Reclaimed concrete from demolition'),

(36, 7, 'Brick Waste',
 JSON_ARRAY('brick bats','broken bricks'),
 JSON_ARRAY('aggregate','reclamation','landscaping'),
 'Broken brick and masonry waste'),

(37, 7, 'Fly Ash',
 JSON_ARRAY('pulverised fuel ash','pfa','coal ash'),
 JSON_ARRAY('cement','construction','bricks'),
 'Fine ash from coal combustion'),

(38, 7, 'Gypsum Waste',
 JSON_ARRAY('drywall waste','plasterboard waste'),
 JSON_ARRAY('cement','plaster','soil amendment'),
 'Gypsum board and plaster waste'),


-- Electronics
(39, 8, 'E-Waste',
 JSON_ARRAY('electronic scrap','electronic waste','waste electronics'),
 JSON_ARRAY('metal recovery','recycling','component reuse'),
 'Discarded electronic devices and components'),

(40, 8, 'PCB Scrap',
 JSON_ARRAY('printed circuit board waste','pcb waste'),
 JSON_ARRAY('metal recovery','recycling'),
 'Waste printed circuit boards'),

(41, 8, 'Battery Scrap',
 JSON_ARRAY('battery waste','used batteries'),
 JSON_ARRAY('metal recovery','lead recovery'),
 'Spent batteries of any chemistry'),


-- Chemicals
(42, 9, 'Waste Solvents',
 JSON_ARRAY('solvent waste','thinner waste','used solvent'),
 JSON_ARRAY('recovery','distillation','fuel blending'),
 'Spent industrial solvents'),

(43, 9, 'Used Oil',
 JSON_ARRAY('waste oil','lubricant waste','engine oil waste'),
 JSON_ARRAY('re-refining','fuel','lubricants'),
 'Used lubricating and industrial oils'),

(44, 9, 'Acid Waste',
 JSON_ARRAY('spent acid','acid solution waste'),
 JSON_ARRAY('neutralisation','recovery'),
 'Spent acidic solutions'),


-- Organic
(45, 10, 'Food Waste',
 JSON_ARRAY('kitchen waste','organic waste','canteen waste'),
 JSON_ARRAY('composting','biogas','animal feed'),
 'Biodegradable food residue'),

(46, 10, 'Vegetable Waste',
 JSON_ARRAY('vegetable peels','horticulture waste'),
 JSON_ARRAY('composting','biogas'),
 'Vegetable and horticultural residue'),

(47, 10, 'Manure',
 JSON_ARRAY('cattle dung','farmyard manure','poultry litter'),
 JSON_ARRAY('composting','biogas','fertiliser'),
 'Animal manure from farms'),


-- Rubber
(48, 11, 'Rubber Scrap',
 JSON_ARRAY('rubber waste','rubber offcuts'),
 JSON_ARRAY('crumb rubber','recycling','moulding'),
 'Rubber waste from manufacturing'),

(49, 11, 'Tyre Waste',
 JSON_ARRAY('tyre scrap','used tyres','end of life tyres'),
 JSON_ARRAY('pyrolysis','crumb rubber','retreading'),
 'End-of-life vehicle tyres');


-- ---------- material alternatives ----------
INSERT INTO material_alternatives
(material_id, alternative_material_id, reason, `rank`)
VALUES
(1, 3,  'Comparable calorific biomass residue for fuel or briquettes', 1),
(1, 5,  'Comparable fibre residue usable in board and fuel', 2),
(1, 2,  'Similar wood-based material for board, mulch or fuel', 3),
(1, 4,  'Hard biomass with similar energy value', 4),

(3, 1,  'Comparable calorific biomass residue for fuel or briquettes', 1),
(3, 5,  'Similar fibrous agricultural residue', 2),
(3, 6,  'Similar agricultural shell residue', 3),
(3, 7,  'Similar agricultural residue for fuel or feed', 4),

(5, 3,  'Similar fibrous agricultural residue for fuel or board', 1),
(5, 1,  'Comparable biomass for fuel, board or compost', 2),
(5, 9,  'Similar straw residue for fuel or packaging', 3),

(4, 6,  'Similar hard shell residue for fuel or activated carbon', 1),
(4, 8,  'Similar hard biomass shell for fuel', 2),
(4, 1,  'Comparable biomass for fuel or briquettes', 3),

(11, 12, 'Common recyclable plastic stream', 1),
(11, 13, 'Common recyclable plastic stream', 2),
(11, 15, 'Common recyclable plastic stream', 3),

(12, 13, 'Recyclable polymer suitable for similar moulding uses', 1),
(12, 15, 'Recyclable polymer suitable for similar moulding uses', 2),
(12, 14, 'Recyclable polymer film stream', 3),

(13, 12, 'Recyclable polymer suitable for similar moulding uses', 1),
(13, 15, 'Recyclable polymer suitable for similar moulding uses', 2),
(13, 14, 'Recyclable polymer film stream', 3),

(19, 20, 'Structural metal scrap for casting', 1),
(19, 22, 'Non-ferrous scrap for remelting', 2),

(20, 23, 'Ferrous scrap for remelting', 1),
(20, 19, 'Metal scrap for casting', 2),

(21, 19, 'Conductive non-ferrous scrap for remelting', 1),
(21, 22, 'Non-ferrous scrap for remelting', 2),

(26, 27, 'Comparable pulp fibre for recycling', 1),
(26, 28, 'Comparable pulp fibre for recycling', 2),
(27, 26, 'Comparable pulp fibre for recycling', 1),

(29, 30, 'Comparable fibre waste for wipers, yarn or insulation', 1),
(29, 31, 'Comparable synthetic fibre waste for recycling', 2),

(32, 33, 'Same material class, container glass', 1),

(35, 34, 'Mineral aggregate for construction fill', 1),
(35, 36, 'Mineral aggregate for construction fill', 2),

(37, 38, 'Mineral by-product usable in cement and construction', 1),

(39, 40, 'E-waste stream with recoverable metals', 1),
(39, 41, 'E-waste stream with recoverable metals', 2),

(42, 43, 'Recoverable liquid stream for energy or reuse', 1),

(45, 46, 'Similar biodegradable feedstock for compost or biogas', 1),
(45, 47, 'Similar biodegradable feedstock for compost or biogas', 2),

(48, 49, 'Rubber feedstock for crumb or recycling', 1);


-- ---------- carbon factors ----------
-- Sources:
--  * CO2 factors: US EPA WARM model (waste reduction) category averages and
--    published recycling LCA literature.
--  * Landfill factor: 1.0 kg diverted per kg reused.
--  * Trees: a mature tree absorbs ~21.77 kg CO2 per year.
-- These are documented defaults; override via the carbon_factors table.

INSERT INTO carbon_factors
(category_id, co2_factor_per_kg, landfill_factor_per_kg, trees_per_tonne, source)
VALUES
(1,  0.430, 1.0, 45.93, 'EPA WARM wood waste combustion with energy recovery'),
(2,  1.800, 1.0, 45.93, 'EPA WARM mixed plastics recycling average'),
(3,  2.500, 1.0, 45.93, 'Metal recycling LCA average (Al 10.0 / steel 1.8 / Cu 4.0)'),
(4,  3.000, 1.0, 45.93, 'EPA WARM mixed paper recycling'),
(5,  2.000, 1.0, 45.93, 'Textile recycling LCA average'),
(6,  0.300, 1.0, 45.93, 'Glass recycling LCA'),
(7,  0.300, 1.0, 45.93, 'C&D recycling LCA average'),
(8,  2.000, 1.0, 45.93, 'E-waste metal recovery LCA'),
(9,  1.500, 1.0, 45.93, 'Solvent/oil recovery LCA'),
(10, 1.200, 1.0, 45.93, 'Composting vs landfill methane avoidance'),
(11, 1.000, 1.0, 45.93, 'Rubber recycling LCA'),
(12, 0.500, 1.0, 45.93, 'Generic default');


-- ---------- per-material overrides ----------
INSERT INTO carbon_factors
(material_id, co2_factor_per_kg, landfill_factor_per_kg, trees_per_tonne, source)
VALUES
(19, 10.000, 1.0, 45.93, 'Aluminium recycling vs primary production LCA'),
(20, 1.800, 1.0, 45.93, 'Steel recycling vs primary production LCA'),
(21, 4.000, 1.0, 45.93, 'Copper recycling vs primary production LCA'),
(12, 2.500, 1.0, 45.93, 'PET recycling LCA'),
(27, 3.500, 1.0, 45.93, 'Cardboard recycling LCA (EPA WARM corrugated)');