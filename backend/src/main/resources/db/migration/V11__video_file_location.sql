-- Where the footage lives, so you can find the actual file again.
ALTER TABLE videos ADD COLUMN file_path     VARCHAR(1000);
ALTER TABLE videos ADD COLUMN storage_label VARCHAR(100);   -- e.g. 'SSD-2024-A', 'Phone', 'Drive'
