// 085-Node.java
// Author: Furkan Yavuz Genç
// Description: The common type of files and directories. This is the
// component of the Composite pattern.

package vfs;

public abstract sealed class Node permits Directory, TextFile {

    private String name;
    private Directory parent;

    protected Node(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    public Directory parent() {
        return parent;
    }

    // Only a directory may move a node, because it must also update its list.
    void attach(Directory newParent, String newName) {
        parent = newParent;
        name = newName;
    }

    // The size of a file or of everything inside a directory.
    public abstract long size();

    public abstract Node copy();

    // Build the path by walking up to the root.
    public String path() {

        if (parent == null) {
            return "/";
        }

        String parentPath = parent.path();
        return parentPath.equals("/") ? "/" + name : parentPath + "/" + name;
    }
}
