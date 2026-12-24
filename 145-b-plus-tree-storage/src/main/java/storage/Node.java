// 145-Node.java
// Author: Furkan Yavuz Genç
// Description: A node of the tree. It is stored in one page.

package storage;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/*
 * Leaf:   keys and values, next = the number of the leaf to the right
 * Inner:  children[0] | keys[0] | children[1] | keys[1] | children[2] ...
 *         All keys below children[i + 1] are at least as large as keys[i].
 *
 * Page:   type (1 byte), number of keys (2), next or first child (4), then for
 *         every key: length (2), key, and length (2) + value or a child (4)
 */
final class Node {

    private static final int HEADER = 7;

    final int id;
    final boolean leaf;
    final List<byte[]> keys = new ArrayList<>();
    final List<byte[]> values = new ArrayList<>();
    final List<Integer> children = new ArrayList<>();
    int next;

    Node(int id, boolean leaf) {
        this.id = id;
        this.leaf = leaf;
    }

    static Node decode(int id, byte[] page) throws IOException {

        ByteBuffer buffer = ByteBuffer.wrap(page);
        byte type = buffer.get();

        if (type != 1 && type != 2) {
            throw new IOException("The page " + id + " does not contain a node.");
        }

        Node node = new Node(id, type == 1);
        int count = buffer.getShort();

        if (node.leaf) {
            node.next = buffer.getInt();
        } else {
            node.children.add(buffer.getInt());
        }

        for (int i = 0; i < count; i++) {
            node.keys.add(readBytes(buffer));
            if (node.leaf) {
                node.values.add(readBytes(buffer));
            } else {
                node.children.add(buffer.getInt());
            }
        }

        return node;
    }

    private static byte[] readBytes(ByteBuffer buffer) {
        byte[] bytes = new byte[buffer.getShort()];
        buffer.get(bytes);
        return bytes;
    }

    byte[] encode() {

        ByteBuffer buffer = ByteBuffer.allocate(Pager.PAGE_SIZE);
        buffer.put((byte) (leaf ? 1 : 2)).putShort((short) keys.size()).putInt(leaf ? next : children.getFirst());

        for (int i = 0; i < keys.size(); i++) {
            buffer.putShort((short) keys.get(i).length).put(keys.get(i));
            if (leaf) {
                buffer.putShort((short) values.get(i).length).put(values.get(i));
            } else {
                buffer.putInt(children.get(i + 1));
            }
        }

        return buffer.array();
    }

    int entrySize(int index) {
        return 2 + keys.get(index).length + (leaf ? 2 + values.get(index).length : 4);
    }

    int size() {
        int size = HEADER;
        for (int i = 0; i < keys.size(); i++) {
            size += entrySize(i);
        }
        return size;
    }

    boolean fits() {
        return size() <= Pager.USABLE;
    }

    // Like Collections.binarySearch: negative if the key does not exist. The
    // bytes are compared as numbers from 0 to 255.
    int find(byte[] key) {
        int low = 0;
        int high = keys.size() - 1;
        while (low <= high) {
            int middle = (low + high) >>> 1;
            int order = Arrays.compareUnsigned(keys.get(middle), key);
            if (order == 0) {
                return middle;
            }
            if (order < 0) {
                low = middle + 1;
            } else {
                high = middle - 1;
            }
        }
        return -low - 1;
    }

    // The position of the child that is responsible for the key
    int childIndex(byte[] key) {
        int index = find(key);
        return index >= 0 ? index + 1 : -index - 1;
    }
}
