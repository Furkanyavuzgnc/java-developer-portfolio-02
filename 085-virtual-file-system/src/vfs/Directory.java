// 085-Directory.java
// Author: Furkan Yavuz Genç
// Description: A directory that contains files and other directories. It is
// the composite of the tree.

package vfs;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

public final class Directory extends Node {

    // A TreeMap keeps the names sorted.
    private final Map<String, Node> children = new TreeMap<>();

    public Directory(String name) {
        super(name);
    }

    public Collection<Node> children() {
        return Collections.unmodifiableCollection(children.values());
    }

    // Returns null when there is no such child.
    public Node child(String name) {
        return children.get(name);
    }

    void add(Node node, String name) {

        if (children.putIfAbsent(name, node) != null) {
            throw new VfsException("'" + name + "' already exists.");
        }

        node.attach(this, name);
    }

    void remove(Node node) {
        children.remove(node.name());
        node.attach(null, node.name());
    }

    // The same call works for files and directories, no matter how deep.
    @Override
    public long size() {
        return children.values().stream().mapToLong(Node::size).sum();
    }

    @Override
    public Directory copy() {

        Directory copy = new Directory(name());
        children.values().forEach(child -> copy.add(child.copy(), child.name()));
        return copy;
    }

    // Is the other node this directory or somewhere below it?
    public boolean contains(Node other) {

        for (Node node = other; node != null; node = node.parent()) {
            if (node == this) {
                return true;
            }
        }

        return false;
    }
}
