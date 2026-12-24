# 080 – INI Config Parser

Reads INI files and converts them to type-safe Java records.

## Features

- Sections, comments, quoted values and escapes
- References: `${key}`, `${section:key}` and `${NAME:-default}` with environment variables
- Binds sections to records: text, numbers, booleans, enums, durations and lists
- Error messages with line numbers; missing and unknown keys are reported

## How to Run

Open this folder in IntelliJ IDEA with JDK 25 and run `IniConfigApp`.
If the sources are not detected, right-click `src` → **Mark Directory as → Sources Root**.

Or from a terminal:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out IniConfigApp
```

Use your own file with `java -cp out IniConfigApp example.ini`.

## Example

```ini
[server]
host = localhost
port = 8080
timeout = 45s
```

```java
AppConfig config = new ConfigBinder(document).bind(AppConfig.class);
Duration timeout = config.server().timeout();
```

## What I Learned

- Writing a parser that reads symbol by symbol
- Reading record components with reflection
- Creating an annotation for default values
- Failing early with helpful messages
