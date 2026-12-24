// 085-Shell.java
// Author: Furkan Yavuz Genç
// Description: Understands the commands of the user and calls the file
// system.

package shell;

import vfs.Directory;
import vfs.FileSystem;
import vfs.Node;
import vfs.TextFile;
import vfs.VfsException;

import java.util.List;

public class Shell {

    private final FileSystem files;

    public Shell(FileSystem files) {
        this.files = files;
    }

    public String prompt() {
        return files.current().path() + " $ ";
    }

    // Run one command and return its output.
    public String execute(String line) {

        List<String> words = CommandLine.split(line);

        if (words.isEmpty()) {
            return "";
        }

        List<String> arguments = words.subList(1, words.size());

        return switch (words.getFirst()) {
            case "help" -> help();
            case "pwd" -> files.current().path() + "\n";
            case "cd" -> {
                files.changeDirectory(arguments.isEmpty() ? "/" : one(arguments));
                yield "";
            }
            case "ls" -> list(files.resolve(arguments.isEmpty() ? "." : one(arguments)));
            case "tree" -> {
                StringBuilder text = new StringBuilder();
                drawTree(files.directory(arguments.isEmpty() ? "." : one(arguments)), "", text);
                yield text.toString();
            }
            case "mkdir" -> {
                boolean parents = hasOption(arguments, "-p");
                files.makeDirectory(one(withoutOption(arguments, "-p")), parents);
                yield "";
            }
            case "touch" -> {
                files.write(one(arguments), "", true);
                yield "";
            }
            case "echo" -> echo(arguments);
            case "cat" -> files.file(one(arguments)).content();
            case "rm" -> {
                boolean recursive = hasOption(arguments, "-r");
                files.delete(one(withoutOption(arguments, "-r")), recursive);
                yield "";
            }
            case "mv" -> {
                check(arguments, 2, "mv <from> <to>");
                files.move(arguments.get(0), arguments.get(1));
                yield "";
            }
            case "cp" -> {
                check(arguments, 2, "cp <from> <to>");
                files.copy(arguments.get(0), arguments.get(1));
                yield "";
            }
            case "find" -> paths(files.findByName(files.current(), one(arguments)));
            case "grep" -> paths(files.findByContent(files.current(), one(arguments)));
            case "du" -> {
                Node node = files.resolve(arguments.isEmpty() ? "." : one(arguments));
                yield node.size() + " bytes in " + node.path() + "\n";
            }
            default -> throw new VfsException("Unknown command '" + words.getFirst() + "'. Type help.");
        };
    }

    private static boolean hasOption(List<String> arguments, String option) {
        return !arguments.isEmpty() && arguments.getFirst().equals(option);
    }

    private static List<String> withoutOption(List<String> arguments, String option) {
        return hasOption(arguments, option) ? arguments.subList(1, arguments.size()) : arguments;
    }

    private static String one(List<String> arguments) {
        check(arguments, 1, "one argument");
        return arguments.getFirst();
    }

    private static void check(List<String> arguments, int count, String usage) {
        if (arguments.size() != count) {
            throw new VfsException("Expected: " + usage);
        }
    }

    // echo text | echo text > file | echo text >> file
    private String echo(List<String> arguments) {

        int size = arguments.size();
        boolean toFile = size >= 2 && arguments.get(size - 2).matches(">>?");
        String text = String.join(" ", toFile ? arguments.subList(0, size - 2) : arguments) + "\n";

        if (!toFile) {
            return text;
        }

        files.write(arguments.getLast(), text, arguments.get(size - 2).equals(">>"));
        return "";
    }

    private static String list(Node node) {

        List<Node> nodes = node instanceof Directory directory ? List.copyOf(directory.children()) : List.of(node);
        StringBuilder text = new StringBuilder();

        for (Node entry : nodes) {
            text.append(String.format("%-5s %6d  %s%n", entry instanceof Directory ? "dir" : "file",
                    entry.size(), entry.name()));
        }

        return text.toString();
    }

    private static void drawTree(Directory directory, String indent, StringBuilder text) {

        if (indent.isEmpty()) {
            text.append(directory.path()).append('\n');
        }

        List<Node> children = List.copyOf(directory.children());

        for (int i = 0; i < children.size(); i++) {

            boolean last = i == children.size() - 1;
            Node child = children.get(i);
            text.append(indent).append(last ? "`-- " : "|-- ").append(child.name());

            // The compiler knows that there are only two types of nodes.
            switch (child) {
                case Directory next -> {
                    text.append("/\n");
                    drawTree(next, indent + (last ? "    " : "|   "), text);
                }
                case TextFile file -> text.append(" (").append(file.size()).append(")\n");
            }
        }
    }

    private static String paths(List<Node> nodes) {

        if (nodes.isEmpty()) {
            return "Nothing was found.\n";
        }

        StringBuilder text = new StringBuilder();
        nodes.forEach(node -> text.append(node.path()).append('\n'));
        return text.toString();
    }

    private static String help() {
        return """
                pwd, cd <dir>, ls [path], tree [dir]
                mkdir [-p] <dir>, touch <file>, rm [-r] <path>
                echo <text> > <file>, echo <text> >> <file>, cat <file>
                mv <from> <to>, cp <from> <to>
                find <name with * or ?>, grep <text>, du [path]
                exit
                """;
    }
}
