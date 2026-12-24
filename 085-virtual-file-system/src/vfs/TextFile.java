// 085-TextFile.java
// Author: Furkan Yavuz Genç
// Description: A file with text. It is a leaf of the tree.

package vfs;

import java.nio.charset.StandardCharsets;

public final class TextFile extends Node {

    private String content;

    public TextFile(String name, String content) {
        super(name);
        this.content = content;
    }

    public String content() {
        return content;
    }

    public void write(String text) {
        content = text;
    }

    public void append(String text) {
        content += text;
    }

    @Override
    public long size() {
        return content.getBytes(StandardCharsets.UTF_8).length;
    }

    @Override
    public TextFile copy() {
        return new TextFile(name(), content);
    }
}
