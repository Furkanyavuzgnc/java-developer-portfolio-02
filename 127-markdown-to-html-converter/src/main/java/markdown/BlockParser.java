// 127-BlockParser.java
// Author: Furkan Yavuz Genç
// Description: The first step: splits the lines into blocks.

package markdown;

import markdown.Block.Align;
import markdown.Block.Code;
import markdown.Block.Heading;
import markdown.Block.ItemList;
import markdown.Block.Paragraph;
import markdown.Block.Quote;
import markdown.Block.Rule;
import markdown.Block.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class BlockParser {

    private static final Pattern HEADING = Pattern.compile(" {0,3}(#{1,6})(?:[ \t]+(.*?))?(?:[ \t]+#+)?[ \t]*");
    private static final Pattern FENCE = Pattern.compile("( {0,3})(`{3,}|~{3,})[ \t]*([^`]*)");
    private static final Pattern QUOTE = Pattern.compile(" {0,3}> ?(.*)");
    private static final Pattern ITEM = Pattern.compile("( {0,3})([-*+]|(\\d{1,9})[.)])( +)(\\S.*)");
    private static final Pattern TABLE_CELL = Pattern.compile(":?-+:?");

    // Protects against a StackOverflowError for text like ">>>>>>>>>>...".
    private static final int MAX_DEPTH = 30;

    private final List<String> lines;
    private final int depth;
    private int position;

    private BlockParser(List<String> lines, int depth) {
        this.lines = lines;
        this.depth = depth;
    }

    static List<Block> parse(List<String> lines) {
        return new BlockParser(lines, 0).parseAll();
    }

    private List<Block> parseAll() {

        List<Block> blocks = new ArrayList<>();

        while (position < lines.size()) {
            if (lines.get(position).isBlank()) {
                position++;
            } else {
                blocks.add(parseBlock());
            }
        }

        return blocks;
    }

    private Block parseBlock() {

        String line = lines.get(position);
        Matcher heading = HEADING.matcher(line);

        if (heading.matches()) {
            position++;
            String text = heading.group(2);
            return new Heading(heading.group(1).length(), text == null ? "" : text);
        }

        // Before lists, because "* * *" is a line and not a list.
        if (isRule(line)) {
            position++;
            return new Rule();
        }

        Matcher fence = FENCE.matcher(line);

        if (fence.matches()) {
            return parseCode(fence);
        }
        if (depth < MAX_DEPTH && QUOTE.matcher(line).matches()) {
            return parseQuote();
        }
        if (depth < MAX_DEPTH && ITEM.matcher(line).matches()) {
            return parseList();
        }
        if (isTableStart()) {
            return parseTable();
        }

        return parseParagraph();
    }

    // Everything until the closing fence is code. If it is missing, the code
    // goes to the end of the document.
    private Block parseCode(Matcher fence) {

        int indent = fence.group(1).length();
        String end = fence.group(2);
        List<String> code = new ArrayList<>();
        position++;

        while (position < lines.size()) {

            String line = lines.get(position++);
            String trimmed = line.strip();

            if (trimmed.length() >= end.length() && trimmed.chars().allMatch(c -> c == end.charAt(0))) {
                break;
            }

            code.add(removeSpaces(line, indent));
        }

        return new Code(fence.group(3).strip().split("\\s", 2)[0], String.join("\n", code));
    }

    private Block parseQuote() {

        List<String> content = new ArrayList<>();

        while (position < lines.size()) {

            Matcher quote = QUOTE.matcher(lines.get(position));

            if (!quote.matches()) {
                break;
            }

            content.add(quote.group(1));
            position++;
        }

        return new Quote(new BlockParser(content, depth + 1).parseAll());
    }

    /*
     * All lines that are indented at least as far as the text of the item
     * belong to it. They are parsed again as an own small document, so an item
     * can contain every kind of block.
     */
    private Block parseList() {

        Matcher first = ITEM.matcher(lines.get(position));
        first.matches();
        char marker = marker(first);
        boolean ordered = first.group(3) != null;
        int start = ordered ? Integer.parseInt(first.group(3)) : 1;
        boolean tight = true;
        List<List<Block>> items = new ArrayList<>();

        while (position < lines.size()) {

            Matcher item = ITEM.matcher(lines.get(position));

            // Another marker starts another list.
            if (!item.matches() || marker(item) != marker || isRule(lines.get(position))) {
                break;
            }

            // Five or more spaces would be code, but we only support fences.
            int indent = item.group(1).length() + item.group(2).length() + item.group(4).length();
            List<String> content = new ArrayList<>(List.of(item.group(5)));
            position++;

            while (position < lines.size()) {

                String line = lines.get(position);

                if (line.isBlank()) {
                    // An empty line only belongs to the item if indented text follows.
                    int next = nextLineWithText();
                    if (next == lines.size() || spaces(lines.get(next)) < indent) {
                        break;
                    }
                    content.add("");
                    tight = false;
                } else if (spaces(line) >= indent) {
                    content.add(line.substring(indent));
                } else if (isContinuation(line)) {
                    content.add(line.strip());
                } else {
                    break;
                }

                position++;
            }

            items.add(new BlockParser(content, depth + 1).parseAll());

            // Empty lines between two items of the same list
            int next = nextLineWithText();

            if (next > position && next < lines.size()) {
                Matcher following = ITEM.matcher(lines.get(next));
                if (following.matches() && marker(following) == marker) {
                    tight = false;
                    position = next;
                }
            }
        }

        return new ItemList(ordered, start, tight, items);
    }

    // '-', '*', '+', '.' or ')'
    private static char marker(Matcher item) {
        String text = item.group(2);
        return text.charAt(text.length() - 1);
    }

    private int nextLineWithText() {
        int next = position;
        while (next < lines.size() && lines.get(next).isBlank()) {
            next++;
        }
        return next;
    }

    private boolean isTableStart() {

        if (position + 1 >= lines.size() || !lines.get(position).contains("|")) {
            return false;
        }

        // The second line looks like |:---|---:|
        List<String> second = splitRow(lines.get(position + 1));
        return second.size() == splitRow(lines.get(position)).size()
                && second.stream().allMatch(cell -> TABLE_CELL.matcher(cell).matches());
    }

    private Block parseTable() {

        List<String> header = splitRow(lines.get(position++));
        List<Align> alignment = splitRow(lines.get(position++)).stream().map(BlockParser::alignment).toList();
        List<List<String>> rows = new ArrayList<>();

        while (position < lines.size() && lines.get(position).contains("|")) {

            // Too many cells are ignored and missing ones are empty.
            List<String> cells = new ArrayList<>(splitRow(lines.get(position++)));

            while (cells.size() < header.size()) {
                cells.add("");
            }

            rows.add(List.copyOf(cells.subList(0, header.size())));
        }

        return new Table(header, alignment, rows);
    }

    private static Align alignment(String cell) {
        boolean left = cell.startsWith(":");
        boolean right = cell.endsWith(":");
        return left && right ? Align.CENTER : left ? Align.LEFT : right ? Align.RIGHT : Align.NONE;
    }

    // "\|" is a normal character and not the end of the cell.
    private static List<String> splitRow(String line) {

        String text = line.strip();
        text = text.startsWith("|") ? text.substring(1) : text;
        text = text.endsWith("|") && !text.endsWith("\\|") ? text.substring(0, text.length() - 1) : text;

        List<String> cells = new ArrayList<>();
        for (String cell : text.split("(?<!\\\\)\\|", -1)) {
            cells.add(cell.strip().replace("\\|", "|"));
        }
        return cells;
    }

    private Block parseParagraph() {

        List<String> text = new ArrayList<>(List.of(lines.get(position++).stripLeading()));

        while (position < lines.size() && isContinuation(lines.get(position))) {
            text.add(lines.get(position++).stripLeading());
        }

        return new Paragraph(String.join("\n", text).stripTrailing());
    }

    // Is this line only more text, or does it start a new block?
    private static boolean isContinuation(String line) {
        return !line.isBlank() && !HEADING.matcher(line).matches() && !isRule(line)
                && !FENCE.matcher(line).matches() && !QUOTE.matcher(line).matches()
                && !ITEM.matcher(line).matches();
    }

    // At least three equal characters and nothing else, for example "- - -". A
    // regular expression with a repeated group would overflow the stack for
    // very long lines.
    private static boolean isRule(String line) {
        String text = line.replace(" ", "");
        return spaces(line) <= 3 && text.length() >= 3 && "-*_".indexOf(text.charAt(0)) >= 0
                && text.chars().allMatch(c -> c == text.charAt(0));
    }

    private static int spaces(String line) {
        int count = 0;
        while (count < line.length() && line.charAt(count) == ' ') {
            count++;
        }
        return count;
    }

    private static String removeSpaces(String line, int max) {
        return line.substring(Math.min(max, spaces(line)));
    }
}
