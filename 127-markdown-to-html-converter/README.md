# 127 – Markdown to HTML Converter

Converts Markdown files to HTML. The output is safe, even if the text comes from somebody you do not trust.

## Supported Syntax

- Headings, paragraphs, line breaks and horizontal lines
- **Bold**, *italic*, ~~deleted~~ and `code`
- Links, images and `<https://...>`
- Nested lists, quotes, code blocks and tables with alignment

## How to Run

Open this folder in IntelliJ IDEA with JDK 25, wait for Maven to download the libraries and run `MarkdownApp`.

Or from a terminal with Maven:

```
mvn compile exec:java
```

Without arguments `examples/sample.md` is converted. Other files:
`mvn compile exec:java -Dexec.args="notes.md notes.html"`. Run the tests with `mvn test`.

## How It Works

1. `BlockParser` splits the lines into headings, lists, tables, ...
2. `InlineRenderer` converts the text inside of each block
3. `Markdown` writes the HTML

## Security

HTML in the text is never copied but always escaped. Links are only created for `http`, `https`, `mailto`
and relative addresses, so `javascript:` links do not work.

## Differences to Other Converters

Indented code blocks, footnotes and HTML inside of Markdown are not supported. Some rare combinations of
`*` and `_` are treated differently from the CommonMark standard.

## What I Learned

- Parsing in two steps with sealed interfaces and records
- Escaping output and allowing only known addresses (prevention of XSS)
- Testing with random input to find problems nobody has thought of
