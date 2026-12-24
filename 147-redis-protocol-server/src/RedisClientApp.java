// 147-RedisClientApp.java
// Author: Furkan Yavuz Genç
// Description: A console for typing commands, and a speed test.

import client.RedisClient;
import resp.Reply;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RedisClientApp {

    // A word, or a text in quotation marks
    private static final Pattern ARGUMENT = Pattern.compile("\"([^\"]*)\"|(\\S+)");

    public static void main(String[] args) {

        int port = args.length > 0 && args[0].matches("\\d{1,5}") ? Integer.parseInt(args[0]) : 6380;
        System.out.println("===== REDIS CLIENT =====");

        try (RedisClient client = new RedisClient("localhost", port)) {

            System.out.println("Examples: SET name \"Ann Lee\" EX 60, GET name, RPUSH list a b c, LRANGE list 0 -1");
            System.out.println("Also: benchmark, exit");
            Scanner scanner = new Scanner(System.in);

            while (true) {
                System.out.print("> ");
                List<String> command = split(scanner.nextLine());
                if (command.isEmpty()) {
                    continue;
                }
                switch (command.getFirst().toLowerCase(Locale.ROOT)) {
                    case "exit" -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                    case "benchmark" -> benchmark(client);
                    case "subscribe" -> {
                        client.sendOnly(command);
                        System.out.println("Waiting for messages. Stop the program to end.");
                        while (true) {
                            System.out.println(format(client.receive(), ""));
                        }
                    }
                    default -> System.out.println(format(client.send(command.toArray(String[]::new)), ""));
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage() + ". Is RedisServerApp running?");
        }
    }

    private static List<String> split(String line) {
        List<String> result = new ArrayList<>();
        Matcher matcher = ARGUMENT.matcher(line);
        while (matcher.find()) {
            result.add(matcher.group(1) != null ? matcher.group(1) : matcher.group(2));
        }
        return result;
    }

    private static String format(Reply reply, String indent) {
        return switch (reply) {
            case Reply.Simple(var text) -> text;
            case Reply.Error(var text) -> "(error) " + text;
            case Reply.Int(var value) -> "(integer) " + value;
            case Reply.Bulk(var value) -> value == null ? "(nil)" : "\"" + value + "\"";
            case Reply.Array(var items) -> {
                if (items == null || items.isEmpty()) {
                    yield "(empty)";
                }
                StringBuilder text = new StringBuilder();
                for (int i = 0; i < items.size(); i++) {
                    text.append(i > 0 ? "\n" + indent : "").append(i + 1).append(") ")
                            .append(format(items.get(i), indent + "   "));
                }
                yield text.toString();
            }
        };
    }

    // Waiting for every answer costs much more time than the work itself.
    private static void benchmark(RedisClient client) throws IOException {

        int count = 50_000;
        long start = System.nanoTime();
        for (int i = 0; i < count; i++) {
            client.send("INCR", "benchmark");
        }
        print("one by one", count, start);

        start = System.nanoTime();
        for (int i = 0; i < count; i += 100) {
            for (int k = 0; k < 100; k++) {
                client.sendOnly(List.of("INCR", "benchmark"));
            }
            for (int k = 0; k < 100; k++) {
                client.receive();
            }
        }
        print("100 at once", count, start);
        client.send("DEL", "benchmark");
    }

    private static void print(String name, int count, long start) {
        double seconds = (System.nanoTime() - start) / 1e9;
        System.out.printf(Locale.ROOT, "%-12s %,9.0f commands per second%n", name, count / seconds);
    }
}
