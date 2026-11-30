CREATE TABLE IF NOT EXISTS trainer (
 id UUID PRIMARY KEY,
 name VARCHAR(120) NOT NULL
);

INSERT INTO trainer (id, name) VALUES
 ('11111111-1111-4111-8111-111111111111', 'Ash'),
 ('22222222-2222-4222-8222-222222222222', 'Misty')
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS pokemon_species (
 id INTEGER PRIMARY KEY,
 name VARCHAR(120) NOT NULL,
 types TEXT NOT NULL,
 base_stats TEXT NOT NULL,
 front_default_sprite TEXT,
 ability_ids TEXT NOT NULL DEFAULT '[]',
 move_ids TEXT NOT NULL DEFAULT '[]'
);

ALTER TABLE pokemon_species ADD COLUMN IF NOT EXISTS ability_ids TEXT NOT NULL DEFAULT '[]';
ALTER TABLE pokemon_species ADD COLUMN IF NOT EXISTS move_ids TEXT NOT NULL DEFAULT '[]';

CREATE TABLE IF NOT EXISTS capture_item (
 id INTEGER PRIMARY KEY,
 name VARCHAR(120) NOT NULL,
 category VARCHAR(120)
);

CREATE TABLE IF NOT EXISTS capture_location_area (
 id INTEGER PRIMARY KEY,
 name VARCHAR(160) NOT NULL
);

CREATE TABLE IF NOT EXISTS pokemon (
 id UUID PRIMARY KEY,
 owner_trainer_id UUID NOT NULL,
 species_id INTEGER NOT NULL,
 base_stats TEXT NOT NULL,
 individual_values TEXT NOT NULL,
 effort_values TEXT NOT NULL,
 nature VARCHAR(20) NOT NULL,
 ability_id INTEGER NOT NULL,
 gender VARCHAR(20) NOT NULL,
 shiny BOOLEAN NOT NULL,
 original_trainer_id UUID NOT NULL REFERENCES trainer(id),
 pokeball_id INTEGER NOT NULL,
 captured_on DATE NOT NULL,
 initial_level INTEGER NOT NULL CHECK (initial_level BETWEEN 1 AND 100),
 origin_location_id INTEGER NOT NULL,
 moves TEXT NOT NULL,
 equipped_item_id INTEGER,
 location VARCHAR(20) NOT NULL CHECK (location IN ('ACTIVE_TEAM','BOX')),
 slot INTEGER NOT NULL CHECK (
   (location = 'ACTIVE_TEAM' AND slot BETWEEN 0 AND 5)
   OR (location = 'BOX' AND slot BETWEEN 0 AND 29)
 )
);

-- Legacy rows are assigned to the explicit initial collection owner (Ash); OT remains historical metadata.
ALTER TABLE pokemon ADD COLUMN IF NOT EXISTS owner_trainer_id UUID;
UPDATE pokemon SET owner_trainer_id = '11111111-1111-4111-8111-111111111111' WHERE owner_trainer_id IS NULL;
ALTER TABLE pokemon ALTER COLUMN owner_trainer_id SET NOT NULL;
ALTER TABLE pokemon DROP CONSTRAINT IF EXISTS pokemon_owner_trainer_fk;
ALTER TABLE pokemon ADD CONSTRAINT pokemon_owner_trainer_fk FOREIGN KEY (owner_trainer_id) REFERENCES trainer(id);
ALTER TABLE pokemon DROP CONSTRAINT IF EXISTS pokemon_location_slot_key;
ALTER TABLE pokemon DROP CONSTRAINT IF EXISTS pokemon_owner_location_slot_key;
ALTER TABLE pokemon ADD CONSTRAINT pokemon_owner_location_slot_key UNIQUE(owner_trainer_id, location, slot);
