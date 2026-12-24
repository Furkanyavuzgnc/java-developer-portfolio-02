// 097-MusicCatalogApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu. It works only with the DAO interfaces.

package catalog;

import catalog.dao.AlbumDao;
import catalog.dao.ArtistDao;
import catalog.dao.DaoException;
import catalog.dao.sqlite.Database;
import catalog.dao.sqlite.SqliteAlbumDao;
import catalog.dao.sqlite.SqliteArtistDao;
import catalog.model.Album;
import catalog.model.Artist;
import catalog.model.ArtistStatistics;
import catalog.model.Track;
import catalog.model.TrackHit;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class MusicCatalogApp {

    private final Scanner scanner = new Scanner(System.in);
    private final ArtistDao artists;
    private final AlbumDao albums;

    MusicCatalogApp(ArtistDao artists, AlbumDao albums) {
        this.artists = artists;
        this.albums = albums;
    }

    public static void main(String[] args) {

        String file = args.length > 0 ? args[0] : "music.db";

        try (Database database = new Database("jdbc:sqlite:" + file)) {

            ArtistDao artists = new SqliteArtistDao(database);
            AlbumDao albums = new SqliteAlbumDao(database);

            if (artists.findAll().isEmpty()) {
                ExampleData.insert(artists, albums);
                System.out.println("The empty catalog was filled with example data.");
            }

            new MusicCatalogApp(artists, albums).run();
        } catch (NoSuchElementException e) {
            System.out.println();
        } catch (DaoException e) {
            System.out.println("Error: " + e.getMessage());
        }

        System.out.println("Goodbye!");
    }

    private void run() {

        while (true) {

            System.out.println("\n===== MUSIC CATALOG =====");
            System.out.println("1. Show Artists and Statistics");
            System.out.println("2. Show the Albums of an Artist");
            System.out.println("3. Search for a Track");
            System.out.println("4. Add an Artist");
            System.out.println("5. Add an Album");
            System.out.println("6. Delete an Artist");
            System.out.println("7. Exit");

            try {
                switch (readLine("Enter your choice: ")) {
                    case "1" -> showStatistics();
                    case "2" -> showAlbums(readArtist());
                    case "3" -> search();
                    case "4" -> artists.insert(readText("Name: "), readText("Country: "));
                    case "5" -> addAlbum();
                    case "6" -> deleteArtist();
                    case "7" -> {
                        return;
                    }
                    default -> System.out.println("Invalid choice! Please select 1-7.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Error: Please enter a whole number.");
            } catch (IllegalArgumentException | DaoException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void showStatistics() {

        System.out.printf("%-20s %6s %6s %8s%n", "Artist", "Albums", "Tracks", "Minutes");

        for (ArtistStatistics row : artists.statistics()) {
            System.out.printf("%-20s %6d %6d %8d%n", row.artist(), row.albums(), row.tracks(), row.seconds() / 60);
        }
    }

    private void showAlbums(Artist artist) {

        List<Album> found = albums.findByArtist(artist.id());
        System.out.println(artist.name() + " (" + artist.country() + "), " + found.size() + " album(s)");

        for (Album album : found) {
            System.out.println("\n  " + album.title() + " (" + album.year() + ")");
            album.tracks().forEach(track -> System.out.printf("  %3d. %-25s %6s%n",
                    track.position(), track.title(), track.length()));
        }
    }

    private void search() {

        List<TrackHit> hits = albums.searchTracks(readText("Part of the title: "));

        if (hits.isEmpty()) {
            System.out.println("No track was found.");
        }

        for (TrackHit hit : hits) {
            System.out.println(hit.track().title() + " (" + hit.track().length() + ") - " + hit.artist()
                    + ", " + hit.album() + " " + hit.year());
        }
    }

    private void addAlbum() {

        Artist artist = readArtist();
        String title = readText("Album title: ");
        int year = Integer.parseInt(readLine("Year: "));
        List<Track> tracks = new ArrayList<>();

        System.out.println("Enter the tracks as 'title, m:ss'. An empty line finishes the album.");

        while (true) {
            String line = readLine((tracks.size() + 1) + ". ");

            if (line.isEmpty()) {
                break;
            }

            try {
                tracks.add(parseTrack(tracks.size() + 1, line));
            } catch (IllegalArgumentException e) {
                System.out.println("Please use the format 'Paper Moon, 3:07'.");
            }
        }

        Album album = albums.insert(artist.id(), title, year, tracks);
        System.out.println("The album was saved with " + album.tracks().size() + " track(s).");
    }

    private static Track parseTrack(int position, String line) {

        int comma = line.lastIndexOf(',');

        if (comma < 1 || !line.substring(comma + 1).strip().matches("\\d{1,3}:[0-5]\\d")) {
            throw new IllegalArgumentException();
        }

        String[] time = line.substring(comma + 1).strip().split(":");
        return new Track(position, line.substring(0, comma).strip(),
                Integer.parseInt(time[0]) * 60 + Integer.parseInt(time[1]));
    }

    private void deleteArtist() {

        Artist artist = readArtist();

        if (readLine("Delete " + artist.name() + " with all albums? (yes/no): ").equalsIgnoreCase("yes")) {
            artists.delete(artist.id());
            System.out.println("The artist was deleted.");
        }
    }

    private Artist readArtist() {
        String name = readText("Artist: ");
        return artists.findByName(name)
                .orElseThrow(() -> new IllegalArgumentException("There is no artist with this name."));
    }

    private String readText(String prompt) {

        String text = readLine(prompt);

        if (text.isEmpty()) {
            throw new IllegalArgumentException("This value cannot be empty.");
        }

        return text;
    }

    private String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
