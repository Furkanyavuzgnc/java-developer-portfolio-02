// 080-IniConfigApp.java
// Author: Furkan Yavuz Genç
// Description: Loads an INI file, shows its parsed content and binds it to
// typed records.

import ini.ConfigBinder;
import ini.IniDocument;
import ini.IniException;
import ini.IniParser;
import settings.AppConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class IniConfigApp {

    private static final String EXAMPLE = """
            ; Example configuration
            base-dir = /srv/shop

            [server]
            host = ${APP_HOST:-localhost}     # an environment variable with a default value
            port = 8080
            timeout = 45s
            allowed-origins = https://example.com, https://example.org

            [database]
            url = "jdbc:sqlite:${base-dir}/data;v2.db"   ; quotes protect the semicolon
            max-connections = 20

            [logging]
            level = debug
            file = ${base-dir}/logs/${server:host}.log
            """;

    public static void main(String[] args) {

        System.out.println("===== INI CONFIG PARSER =====");

        try {
            List<String> lines = args.length > 0 ? Files.readAllLines(Path.of(args[0])) : EXAMPLE.lines().toList();

            if (args.length == 0) {
                System.out.println("No file was given, so the built-in example is used:\n\n" + EXAMPLE);
            }

            IniDocument document = new IniParser(System.getenv()).parse(lines);
            System.out.println("Parsed document:\n\n" + document);

            AppConfig config = new ConfigBinder(document).bind(AppConfig.class);
            System.out.println("Typed configuration:\n");
            System.out.println("  " + config.server());
            System.out.println("  " + config.database());
            System.out.println("  " + config.logging());

            // The values are real Java types, so calculations need no parsing.
            System.out.println("\nThe timeout is " + config.server().timeout().toMillis() + " ms.");
        } catch (IniException e) {
            System.out.println("The configuration is not valid. " + e.getMessage());
        } catch (IOException e) {
            System.out.println("The file could not be read: " + e.getMessage());
        }
    }
}
