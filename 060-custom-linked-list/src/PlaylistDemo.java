// 060-PlaylistDemo.java
// Author: Furkan Yavuz Genç
// Description: Uses the linked list as a music playlist where songs can be
// added, moved and removed at any position.

import list.CustomLinkedList;

import java.util.Comparator;
import java.util.Iterator;
import java.util.Scanner;

public class PlaylistDemo {

    private record Song(String title, int seconds) {

        @Override
        public String toString() {
            return title + " (" + seconds / 60 + ":" + String.format("%02d", seconds % 60) + ")";
        }
    }

    private static final CustomLinkedList<Song> playlist = CustomLinkedList.of(
            new Song("Morning Light", 215), new Song("Blue River", 187),
            new Song("Night Train", 254), new Song("Old Friends", 98));

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.println("===== PLAYLIST (CUSTOM LINKED LIST) =====");
        showHelp();
        showPlaylist();

        while (true) {

            System.out.print("\n> ");

            if (!scanner.hasNextLine()) {
                break;
            }

            String[] parts = scanner.nextLine().trim().split("\\s+", 3);

            if (parts[0].equals("exit")) {
                break;
            }

            try {
                run(parts);
            } catch (NumberFormatException e) {
                System.out.println("Error: Please use whole numbers for positions and seconds.");
            } catch (ArrayIndexOutOfBoundsException e) {
                System.out.println("Error: The command is not complete. Type 'help'.");
            } catch (IndexOutOfBoundsException e) {
                System.out.println("Error: There is no such position.");
            }
        }

        System.out.println("Goodbye!");
    }

    private static void run(String[] parts) {

        switch (parts[0]) {
            case "add" -> playlist.addLast(new Song(parts[2], readSeconds(parts[1])));
            case "next" -> playlist.addFirst(new Song(parts[2], readSeconds(parts[1])));
            case "remove" -> System.out.println("Removed: " + playlist.removeAt(position(parts[1])));
            case "move" -> move(position(parts[1]), position(parts[2]));
            case "reverse" -> playlist.reverse();
            case "sort" -> playlist.sort(Comparator.comparing(Song::title, String.CASE_INSENSITIVE_ORDER));
            case "short" -> removeShort(Integer.parseInt(parts[1]));
            case "back" -> {
                for (Song song : playlist.backwards()) {
                    System.out.println("  " + song);
                }
                return;
            }
            case "links" -> {
                System.out.println(playlist);
                return;
            }
            case "help" -> {
                showHelp();
                return;
            }
            default -> {
                System.out.println("Unknown command. Type 'help'.");
                return;
            }
        }

        showPlaylist();
    }

    private static void showHelp() {

        System.out.println("""
                Commands:
                  add <seconds> <title>    add to the end
                  next <seconds> <title>   add to the beginning
                  remove <no>              remove a song
                  move <from> <to>         move a song
                  short <seconds>          remove songs that are shorter
                  sort, reverse            change the order
                  back, links              show from the end, show the links
                  help, exit""");
    }

    private static int readSeconds(String text) {
        return Math.max(1, Integer.parseInt(text));
    }

    // Users count from 1, but the list counts from 0.
    private static int position(String text) {
        return Integer.parseInt(text) - 1;
    }

    private static void move(int from, int to) {

        // Check the target first, so that the song cannot get lost.
        playlist.get(to);
        playlist.add(to, playlist.removeAt(from));
    }

    // Removing during a loop is only possible with the iterator itself.
    private static void removeShort(int seconds) {

        Iterator<Song> songs = playlist.iterator();

        while (songs.hasNext()) {
            if (songs.next().seconds() < seconds) {
                songs.remove();
            }
        }
    }

    private static void showPlaylist() {

        int number = 1;
        int total = 0;

        for (Song song : playlist) {
            System.out.println("  " + number++ + ". " + song);
            total += song.seconds();
        }

        System.out.println("  " + playlist.size() + " songs, " + total / 60 + " min " + total % 60 + " s");
    }
}
