# 097 – Music Catalog with DAOs

Stores artists, albums and tracks in three related SQLite tables. All SQL is hidden behind
**Data Access Objects**.

## Features

- Statistics, track search and complete album lists
- Adding an album saves all tracks together or nothing at all
- Deleting an artist also deletes the albums and tracks
- Invented example data for the first start

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `MusicCatalogApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Run the tests with `mvn test`. They use an in-memory database.

## Structure

```
MusicCatalogApp  ->  ArtistDao, AlbumDao (interfaces)
                          |
                     SqliteArtistDao, SqliteAlbumDao  ->  Database  ->  SQLite

artist 1 --- n album 1 --- n track
```

## What I Learned

- The DAO pattern: only one package knows SQL
- Foreign keys with `ON DELETE CASCADE`
- Loading a one-to-many relation with one `JOIN` instead of N + 1 queries
- Transactions, rollback and batch inserts
- Testing SQL with an in-memory database
