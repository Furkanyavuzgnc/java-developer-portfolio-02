-- An artist has many albums and an album has many tracks.
-- Deleting an artist also deletes the albums and tracks (ON DELETE CASCADE).

CREATE TABLE IF NOT EXISTS artist (
    id      INTEGER PRIMARY KEY,
    name    TEXT NOT NULL UNIQUE COLLATE NOCASE,
    country TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS album (
    id           INTEGER PRIMARY KEY,
    artist_id    INTEGER NOT NULL REFERENCES artist(id) ON DELETE CASCADE,
    title        TEXT NOT NULL,
    release_year INTEGER NOT NULL CHECK (release_year BETWEEN 1900 AND 2100),
    UNIQUE (artist_id, title)
);

CREATE TABLE IF NOT EXISTS track (
    id       INTEGER PRIMARY KEY,
    album_id INTEGER NOT NULL REFERENCES album(id) ON DELETE CASCADE,
    position INTEGER NOT NULL CHECK (position > 0),
    title    TEXT NOT NULL,
    seconds  INTEGER NOT NULL CHECK (seconds > 0),
    UNIQUE (album_id, position)
);

-- SQLite does not create an index for foreign keys automatically.
CREATE INDEX IF NOT EXISTS idx_album_artist ON album(artist_id);
