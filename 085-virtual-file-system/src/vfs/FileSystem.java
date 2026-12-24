// 085-FileSystem.java
// Author: Furkan Yavuz Genç
// Description: All operations on the tree: resolving paths, creating,
// moving, copying, deleting and searching.

package vfs;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;

public class FileSystem {

    private final Directory root = new Directory("");
    private Directory current = root;

    // The directory and the last name of a path that may not exist yet.
    private record Target(Directory directory, String name) {
    }

    public Directory root() {
        return root;
    }

    public Directory current() {
        return current;
    }

    public void changeDirectory(String path) {
        current = directory(path);
    }

    // Accepts absolute paths, relative paths, "." and "..".
    public Node resolve(String path) {

        Node node = path.startsWith("/") ? root : current;

        for (String part : path.split("/")) {

            if (part.isEmpty() || part.equals(".")) {
                continue;
            }

            if (!(node instanceof Directory directory)) {
                throw new VfsException("'" + node.name() + "' is not a directory.");
            }

            if (part.equals("..")) {
                // As in Linux, the parent of the root is the root itself.
                node = directory.parent() == null ? root : directory.parent();
            } else {
                node = directory.child(part);
            }

            if (node == null) {
                throw new VfsException("'" + path + "' does not exist.");
            }
        }

        return node;
    }

    public Directory directory(String path) {

        if (resolve(path) instanceof Directory directory) {
            return directory;
        }

        throw new VfsException("'" + path + "' is not a directory.");
    }

    public TextFile file(String path) {

        if (resolve(path) instanceof TextFile file) {
            return file;
        }

        throw new VfsException("'" + path + "' is a directory.");
    }

    public void makeDirectory(String path, boolean withParents) {

        if (!withParents) {
            Target target = target(path);
            target.directory().add(new Directory(target.name()), target.name());
            return;
        }

        Directory directory = path.startsWith("/") ? root : current;

        for (String part : path.split("/")) {

            if (part.isEmpty() || part.equals(".")) {
                continue;
            }
            if (part.equals("..")) {
                directory = directory.parent() == null ? root : directory.parent();
                continue;
            }

            if (directory.child(part) == null) {
                directory.add(new Directory(part), part);
            }
            if (!(directory.child(part) instanceof Directory next)) {
                throw new VfsException("'" + part + "' is a file.");
            }

            directory = next;
        }
    }

    // Write a file. It is created when it does not exist.
    public void write(String path, String text, boolean append) {

        Target target = target(path);
        Node node = target.directory().child(target.name());

        switch (node) {
            case null -> target.directory().add(new TextFile(target.name(), text), target.name());
            case Directory _ -> throw new VfsException("'" + path + "' is a directory.");
            case TextFile file when append -> file.append(text);
            case TextFile file -> file.write(text);
        }
    }

    public void delete(String path, boolean recursive) {

        Node node = resolve(path);

        if (node instanceof Directory directory) {

            if (directory.contains(current)) {
                throw new VfsException("You cannot delete the directory you are in.");
            }
            if (!recursive && !directory.children().isEmpty()) {
                throw new VfsException("The directory is not empty. Use rm -r.");
            }
        }

        node.parent().remove(node);
    }

    public void move(String from, String to) {

        Node node = resolve(from);
        Target target = destination(node, to);

        // Otherwise the directory would contain itself and leave the tree.
        if (node instanceof Directory directory && directory.contains(target.directory())) {
            throw new VfsException("A directory cannot be moved into itself.");
        }

        if (target.directory().child(target.name()) != null) {
            throw new VfsException("'" + target.name() + "' already exists.");
        }

        node.parent().remove(node);
        target.directory().add(node, target.name());
    }

    public void copy(String from, String to) {

        Node node = resolve(from);

        if (node == root) {
            throw new VfsException("The root directory cannot be copied.");
        }

        Target target = destination(node, to);

        // The copy is complete before it is added, so copying into itself is safe.
        target.directory().add(node.copy(), target.name());
    }

    // If the destination is a directory, the node keeps its name inside of it.
    private Target destination(Node node, String path) {

        Node existing;

        try {
            existing = resolve(path);
        } catch (VfsException e) {
            existing = null;
        }

        return existing instanceof Directory directory ? new Target(directory, node.name()) : target(path);
    }

    private Target target(String path) {

        String clean = path.endsWith("/") && path.length() > 1 ? path.substring(0, path.length() - 1) : path;
        int slash = clean.lastIndexOf('/');
        String name = clean.substring(slash + 1);

        if (name.isEmpty() || name.equals(".") || name.equals("..")) {
            throw new VfsException("'" + path + "' is not a valid name.");
        }

        String parent = slash < 0 ? "." : slash == 0 ? "/" : clean.substring(0, slash);
        return new Target(directory(parent), name);
    }

    // Find names with the wildcards * and ?.
    public List<Node> findByName(Directory start, String wildcard) {

        StringBuilder regex = new StringBuilder();

        for (char symbol : wildcard.toCharArray()) {
            regex.append(switch (symbol) {
                case '*' -> ".*";
                case '?' -> ".";
                default -> Pattern.quote(String.valueOf(symbol));
            });
        }

        Predicate<String> matches = Pattern.compile(regex.toString()).asMatchPredicate();
        return find(start, node -> matches.test(node.name()));
    }

    public List<Node> findByContent(Directory start, String text) {
        return find(start, node -> node instanceof TextFile file && file.content().contains(text));
    }

    private List<Node> find(Directory start, Predicate<Node> condition) {

        List<Node> result = new ArrayList<>();

        for (Node child : start.children()) {

            if (condition.test(child)) {
                result.add(child);
            }
            if (child instanceof Directory directory) {
                result.addAll(find(directory, condition));
            }
        }

        return result;
    }
}
