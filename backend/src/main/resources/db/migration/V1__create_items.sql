-- Lesson 2: the items table.
-- One table holds every kind of item ("single-table inheritance"). The category column says
-- which Java class a row belongs to; columns that only one category uses are NULL for the others.

CREATE TABLE items (
    id                   UUID          PRIMARY KEY,
    version              BIGINT        NOT NULL,
    category             VARCHAR(20)   NOT NULL,
    name                 VARCHAR(120)  NOT NULL,
    description          VARCHAR(1000),
    date_found           DATE          NOT NULL,
    building             VARCHAR(100),
    room                 VARCHAR(100),
    status               VARCHAR(20)   NOT NULL,
    created_at           TIMESTAMPTZ   NOT NULL,

    -- Category-specific columns
    brand                VARCHAR(100),   -- Electronics, Bag
    serial_number        VARCHAR(100),   -- Electronics
    size                 VARCHAR(20),    -- Clothing
    colour               VARCHAR(50),    -- Clothing, Bag, Accessory
    document_type        VARCHAR(50),    -- Document
    owner_name           VARCHAR(120),   -- Document
    contents_description VARCHAR(500),   -- Bag
    accessory_type       VARCHAR(50),    -- Accessory
    material             VARCHAR(50),    -- Jewellery
    estimated_value      INTEGER,        -- Jewellery
    number_of_keys       INTEGER,        -- Keys
    has_keyring          BOOLEAN,        -- Keys
    kind                 VARCHAR(50),    -- Other

    CONSTRAINT items_category_check CHECK (category IN
        ('ELECTRONICS', 'CLOTHING', 'DOCUMENT', 'BAG', 'ACCESSORY', 'JEWELLERY', 'KEYS', 'OTHER')),
    CONSTRAINT items_status_check CHECK (status IN ('HELD', 'CLAIMED')),
    CONSTRAINT items_keys_count_check CHECK (category <> 'KEYS' OR number_of_keys >= 1),
    CONSTRAINT items_value_check CHECK (estimated_value IS NULL OR estimated_value >= 0)
);

-- The staff list screen asks "items with this status, newest first" all the time.
CREATE INDEX items_status_date_found_idx ON items (status, date_found DESC);
