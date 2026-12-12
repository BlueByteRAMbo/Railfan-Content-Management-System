-- Tags and collections become private to each user.
ALTER TABLE tags        ADD COLUMN user_id BIGINT REFERENCES users(id) ON DELETE CASCADE;
ALTER TABLE collections ADD COLUMN user_id BIGINT REFERENCES users(id) ON DELETE CASCADE;

-- Existing rows go to the first user; names only need to be unique per user.
UPDATE tags        SET user_id = (SELECT MIN(id) FROM users) WHERE user_id IS NULL;
UPDATE collections SET user_id = (SELECT MIN(id) FROM users) WHERE user_id IS NULL;
ALTER TABLE tags        DROP CONSTRAINT tags_name_key;
ALTER TABLE collections DROP CONSTRAINT collections_name_key;

-- If several users already shared a tag or collection, give each of them their own copy.
INSERT INTO tags (name, user_id, created_at)
SELECT DISTINCT t.name, v.user_id, t.created_at
FROM video_tags vt
JOIN tags t   ON t.id = vt.tag_id
JOIN videos v ON v.id = vt.video_id
WHERE v.user_id IS NOT NULL AND v.user_id <> t.user_id;

UPDATE video_tags vt SET tag_id = nt.id
FROM videos v, tags t, tags nt
WHERE v.id = vt.video_id AND t.id = vt.tag_id
  AND v.user_id IS NOT NULL AND v.user_id <> t.user_id
  AND nt.user_id = v.user_id AND LOWER(nt.name) = LOWER(t.name);

INSERT INTO collections (name, description, cover_thumbnail, user_id)
SELECT DISTINCT c.name, c.description, c.cover_thumbnail, v.user_id
FROM video_collections vc
JOIN collections c ON c.id = vc.collection_id
JOIN videos v      ON v.id = vc.video_id
WHERE v.user_id IS NOT NULL AND v.user_id <> c.user_id;

UPDATE video_collections vc SET collection_id = nc.id
FROM videos v, collections c, collections nc
WHERE v.id = vc.video_id AND c.id = vc.collection_id
  AND v.user_id IS NOT NULL AND v.user_id <> c.user_id
  AND nc.user_id = v.user_id AND LOWER(nc.name) = LOWER(c.name);

-- Fresh installs: V2 seeded collections before any user existed. New users get defaults at registration instead.
DELETE FROM collections WHERE user_id IS NULL;
DELETE FROM tags        WHERE user_id IS NULL;

ALTER TABLE tags        ALTER COLUMN user_id SET NOT NULL;
ALTER TABLE collections ALTER COLUMN user_id SET NOT NULL;
CREATE UNIQUE INDEX uq_tags_user_name        ON tags (user_id, LOWER(name));
CREATE UNIQUE INDEX uq_collections_user_name ON collections (user_id, LOWER(name));
