// 127-Block.java
// Author: Furkan Yavuz Genç
// Description: The parts of a document. Containers such as quotes hold other
// blocks.

package markdown;

import java.util.List;

public sealed interface Block {

    record Heading(int level, String text) implements Block {
    }

    record Paragraph(String text) implements Block {
    }

    record Code(String language, String text) implements Block {
    }

    record Quote(List<Block> blocks) implements Block {
    }

    // In a tight list, the items are not separated by empty lines and need no
    // paragraphs in HTML.
    record ItemList(boolean ordered, int start, boolean tight, List<List<Block>> items) implements Block {
    }

    record Table(List<String> header, List<Align> alignment, List<List<String>> rows) implements Block {
    }

    record Rule() implements Block {
    }

    enum Align {
        NONE, LEFT, CENTER, RIGHT
    }
}
