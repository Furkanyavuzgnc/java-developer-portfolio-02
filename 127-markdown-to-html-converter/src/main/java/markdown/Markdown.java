// 127-Markdown.java
// Author: Furkan Yavuz Genç
// Description: The entry point of the library. Creates the final HTML from
// the blocks.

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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Markdown {

    public record HeadingInfo(int level, String title, String id) {
    }

    public record Result(String html, List<HeadingInfo> headings) {
    }

    private final StringBuilder out = new StringBuilder();
    private final List<HeadingInfo> headings = new ArrayList<>();
    private final Map<String, Integer> usedIds = new HashMap<>();

    private Markdown() {
    }

    public static Result convert(String text) {

        List<String> lines = text.lines().map(line -> line.replace("\t", "    ")).toList();
        Markdown renderer = new Markdown();
        BlockParser.parse(lines).forEach(renderer::append);
        return new Result(renderer.out.toString(), List.copyOf(renderer.headings));
    }

    // A complete page that can be opened in a browser.
    public static String convertToPage(String text, String title) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                <meta charset="UTF-8">
                <title>%s</title>
                <style>
                body { font-family: system-ui, sans-serif; max-width: 720px; margin: 40px auto; padding: 0 16px; }
                pre { background: #f2f3f6; padding: 12px; overflow-x: auto; }
                table { border-collapse: collapse; }
                th, td { border: 1px solid #ccd; padding: 6px 12px; }
                blockquote { border-left: 4px solid #ccd; margin-left: 0; padding-left: 16px; }
                </style>
                </head>
                <body>
                %s</body>
                </html>
                """.formatted(Html.escape(title), convert(text).html());
    }

    private void append(Block block) {
        switch (block) {
            case Heading(var level, var text) -> appendHeading(level, text);
            case Paragraph(var text) -> out.append("<p>").append(InlineRenderer.render(text)).append("</p>\n");
            case Code(var language, var text) -> appendCode(language, text);
            case Quote(var blocks) -> {
                out.append("<blockquote>\n");
                blocks.forEach(this::append);
                out.append("</blockquote>\n");
            }
            case ItemList list -> appendList(list);
            case Table table -> appendTable(table);
            case Rule() -> out.append("<hr>\n");
        }
    }

    private void appendHeading(int level, String text) {

        String content = InlineRenderer.render(text);
        // The id contains only letters, digits and minus signs.
        String id = text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "-").replaceAll("^-|-$", "");
        id = id.isEmpty() ? "section" : id;
        int number = usedIds.merge(id, 1, Integer::sum);
        id = number == 1 ? id : id + "-" + number;

        headings.add(new HeadingInfo(level, text, id));
        out.append("<h").append(level).append(" id=\"").append(id).append("\">").append(content)
                .append("</h").append(level).append(">\n");
    }

    private void appendCode(String language, String text) {
        out.append("<pre><code");
        if (!language.isEmpty()) {
            out.append(" class=\"language-").append(Html.escape(language)).append('"');
        }
        out.append('>').append(Html.escape(text)).append("</code></pre>\n");
    }

    private void appendList(ItemList list) {

        String tag = list.ordered() ? "ol" : "ul";
        out.append('<').append(tag);

        if (list.ordered() && list.start() != 1) {
            out.append(" start=\"").append(list.start()).append('"');
        }

        out.append(">\n");

        for (List<Block> item : list.items()) {
            out.append("<li>");
            for (Block block : item) {
                if (list.tight() && block instanceof Paragraph(var text)) {
                    out.append(InlineRenderer.render(text));
                    out.append(item.size() > 1 ? "\n" : "");
                } else {
                    append(block);
                }
            }
            out.append("</li>\n");
        }

        out.append("</").append(tag).append(">\n");
    }

    private void appendTable(Table table) {
        out.append("<table>\n<thead>\n");
        appendRow("th", table.header(), table.alignment());
        out.append("</thead>\n<tbody>\n");
        table.rows().forEach(row -> appendRow("td", row, table.alignment()));
        out.append("</tbody>\n</table>\n");
    }

    private void appendRow(String tag, List<String> cells, List<Align> alignment) {
        out.append("<tr>");
        for (int i = 0; i < cells.size(); i++) {
            out.append('<').append(tag);
            if (alignment.get(i) != Align.NONE) {
                out.append(" style=\"text-align: ").append(alignment.get(i).name().toLowerCase(Locale.ROOT)).append('"');
            }
            out.append('>').append(InlineRenderer.render(cells.get(i))).append("</").append(tag).append('>');
        }
        out.append("</tr>\n");
    }
}
