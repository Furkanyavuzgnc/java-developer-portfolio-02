# ☕ Java Developer Portfolio 02 – Projects 051 to 150

This repository is the second part of my Java portfolio. It continues from the first
50 projects in [java-developer-portfolio](https://github.com/Furkanyavuzgnc/java-developer-portfolio)
and moves step by step from core Java to algorithms, concurrency, networking, security and Spring Boot.

---

## 🚀 How to Run

- Every folder is an independent project with its own `README.md`.
- Open the project folder (not the whole repository) in IntelliJ IDEA and use **JDK 25**.
- Projects without a `pom.xml` are plain Java. If IntelliJ IDEA does not detect the sources,
  right-click `src` and choose **Mark Directory as → Sources Root**.
- Projects with a `pom.xml` are Maven projects. IntelliJ IDEA downloads the libraries automatically.

---

## 📂 Projects

| No | Project | Description | Level | Topics |
|---|---|---|---|---|
| 051 | [051-roman-numeral-converter](051-roman-numeral-converter/) | Converts Roman numerals to numbers and back with strict validation | Easy | Maps, greedy algorithm, validation |
| 052 | [052-matrix-calculator](052-matrix-calculator/) | Adds, multiplies, transposes and inverts matrices and finds determinants | Easy | 2D arrays, recursion |
| 053 | [053-prime-number-explorer](053-prime-number-explorer/) | Finds primes, prime factors and twin primes with the Sieve of Eratosthenes | Easy | Sieve algorithm, complexity |
| 054 | [054-number-base-inspector](054-number-base-inspector/) | Converts between number bases and shows two's complement and IEEE 754 bits | Easy | Bit operations |
| 055 | [055-calendar-printer](055-calendar-printer/) | Prints month and year calendars and calculates date differences and workdays | Easy | java.time |
| 056 | [056-classic-cipher-toolkit](056-classic-cipher-toolkit/) | Encrypts with Caesar, Vigenere and Atbash and breaks Caesar by frequency analysis | Easy | String processing, interfaces |
| 057 | [057-sealed-shape-geometry](057-sealed-shape-geometry/) | Calculates areas and perimeters of shapes with modern Java types | Easy | Sealed interfaces, records, pattern matching |
| 058 | [058-recipe-stream-explorer](058-recipe-stream-explorer/) | Queries a recipe collection by time, ingredient and calories | Easy | Stream and lambda basics |
| 059 | [059-text-adventure-game](059-text-adventure-game/) | A text adventure with rooms, items and commands | Easy | OOP, enums, command parsing |
| 060 | [060-custom-linked-list](060-custom-linked-list/) | A doubly linked list written from scratch | Easy | Generics, Iterator |
| 061 | [061-sorting-algorithm-benchmark](061-sorting-algorithm-benchmark/) | Races eight sorting algorithms on different kinds of data | Easy | Sorting, Big-O, measurement |
| 062 | [062-shipping-cost-strategy](062-shipping-cost-strategy/) | Calculates shipping costs with interchangeable rules | Easy | Strategy pattern, BigDecimal |
| 063 | [063-hex-dump-viewer](063-hex-dump-viewer/) | Shows files as hex and ASCII and detects the type by signature | Easy | Byte streams, binary files |
| 064 | [064-tic-tac-toe-minimax](064-tic-tac-toe-minimax/) | Tic-tac-toe against an unbeatable computer | Easy | Minimax, recursion |
| 065 | [065-tdd-string-toolkit](065-tdd-string-toolkit/) | A small string library developed test first | Easy | JUnit, TDD, parameterized tests |
| 066 | [066-dice-probability-simulator](066-dice-probability-simulator/) | Estimates dice probabilities by simulation and compares them with theory | Easy | Monte Carlo, histograms |
| 067 | [067-expression-evaluator](067-expression-evaluator/) | Parses and evaluates math expressions with parentheses | Medium | Stacks, shunting-yard |
| 068 | [068-vending-machine-state](068-vending-machine-state/) | A vending machine driven by payment, selection and change states | Medium | State pattern |
| 069 | [069-hash-map-from-scratch](069-hash-map-from-scratch/) | A hash map with collision handling and resizing | Medium | Hashing, load factor |
| 070 | [070-game-of-life-swing](070-game-of-life-swing/) | Animates Conway's Game of Life on an editable grid | Medium | Swing painting, Timer |
| 071 | [071-duplicate-file-finder](071-duplicate-file-finder/) | Finds files with identical content by size and hash | Medium | NIO, SHA-256 |
| 072 | [072-stock-ticker-observer](072-stock-ticker-observer/) | Notifies subscribers about price changes on a virtual exchange | Medium | Observer pattern |
| 073 | [073-hospital-triage-heap](073-hospital-triage-heap/) | Orders patients with a hand-written priority queue | Medium | Binary heap |
| 074 | [074-expense-tracker-sqlite](074-expense-tracker-sqlite/) | Stores expenses and creates budgets and monthly reports | Medium | JDBC, SQLite, SQL grouping |
| 075 | [075-dining-philosophers](075-dining-philosophers/) | Demonstrates deadlock and three solutions with dining philosophers | Medium | Locks, deadlock |
| 076 | [076-snake-game-swing](076-snake-game-swing/) | A snake game with levels and a high score table | Medium | Game loop, key events |
| 077 | [077-sales-analytics-collectors](077-sales-analytics-collectors/) | Builds multi-dimensional summary reports from sales data | Medium | Custom collectors, teeing |
| 078 | [078-tcp-chat-room](078-tcp-chat-room/) | A multi-user chat room with nicknames and private messages | Medium | Sockets, virtual threads |
| 079 | [079-trie-autocomplete](079-trie-autocomplete/) | Suggests words by frequency while typing | Medium | Trie |
| 080 | [080-ini-config-parser](080-ini-config-parser/) | Reads INI files and binds them to typed classes | Medium | Parsing, reflection basics |
| 081 | [081-expense-approval-chain](081-expense-approval-chain/) | Routes expense requests to higher approvers by limit | Medium | Chain of Responsibility |
| 082 | [082-memory-card-game-javafx](082-memory-card-game-javafx/) | An animated card matching game | Medium | JavaFX animation, properties |
| 083 | [083-supermarket-queue-simulation](083-supermarket-queue-simulation/) | Measures how the number of checkouts affects waiting time | Medium | Discrete event simulation |
| 084 | [084-lru-cache-library](084-lru-cache-library/) | An LRU cache with expiry and statistics | Medium | HashMap plus linked list, JUnit |
| 085 | [085-virtual-file-system](085-virtual-file-system/) | An in-memory file system with cd, mkdir and find | Medium | Composite pattern |
| 086 | [086-minesweeper-swing](086-minesweeper-swing/) | Minesweeper with three difficulty levels | Medium | Flood fill, mouse events |
| 087 | [087-access-log-analyzer](087-access-log-analyzer/) | Analyzes large web server logs without loading them into memory | Medium | Files.lines, regex |
| 088 | [088-functional-validation-pipeline](088-functional-validation-pipeline/) | Validates records with composable rules and collects the errors | Medium | Function composition, Result type |
| 089 | [089-maze-generator-solver](089-maze-generator-solver/) | Generates mazes and animates BFS, DFS and A* solutions | Medium | Graph traversal, A* |
| 090 | [090-parking-garage-semaphore](090-parking-garage-semaphore/) | Simulates concurrent cars entering a garage with limited capacity | Medium | Semaphore, BlockingQueue |
| 091 | [091-route-planner-dijkstra](091-route-planner-dijkstra/) | Finds the shortest and cheapest routes between cities | Medium | Weighted graphs, Dijkstra |
| 092 | [092-totp-authenticator](092-totp-authenticator/) | Generates and verifies time-based one-time codes | Medium | HMAC, RFC 6238 |
| 093 | [093-undo-redo-text-editor](093-undo-redo-text-editor/) | A text editor with unlimited undo and redo | Medium | Command pattern, Swing |
| 094 | [094-subscription-billing-mockito](094-subscription-billing-mockito/) | Tests subscription renewal logic with a mocked payment service | Medium | Mockito, testable design |
| 095 | [095-localhost-port-scanner](095-localhost-port-scanner/) | Scans open ports on the local machine only | Medium | Virtual threads, timeouts |
| 096 | [096-directory-sync-tool](096-directory-sync-tool/) | Compares two folders and syncs one way with a preview | Medium | FileVisitor, diffing |
| 097 | [097-music-catalog-dao](097-music-catalog-dao/) | Stores artists, albums and tracks in related tables | Medium | DAO pattern, JOIN, foreign keys |
| 098 | [098-game-2048-javafx](098-game-2048-javafx/) | The 2048 game with sliding animations | Medium | Separating game logic and UI |
| 099 | [099-elevator-simulator](099-elevator-simulator/) | Simulates several elevators sharing calls | Medium | Scheduling algorithms |
| 100 | [100-spring-boot-task-api](100-spring-boot-task-api/) | A task API with validation and error handling | Medium | Spring Boot, REST, JPA |
| 101 | [101-huffman-file-compressor](101-huffman-file-compressor/) | Compresses and restores files with Huffman coding | Advanced | Huffman tree, bit streams |
| 102 | [102-encrypted-file-vault](102-encrypted-file-vault/) | Stores files in a password-encrypted vault | Advanced | AES-GCM, PBKDF2 |
| 103 | [103-avl-tree-visualizer](103-avl-tree-visualizer/) | Draws AVL tree rotations step by step | Advanced | Balanced trees |
| 104 | [104-custom-thread-pool](104-custom-thread-pool/) | A thread pool with a task queue and graceful shutdown | Advanced | wait/notify, thread lifecycle |
| 105 | [105-sql-query-builder](105-sql-query-builder/) | Builds parameterized SQL with a fluent interface | Advanced | Builder pattern, SQL injection prevention |
| 106 | [106-url-shortener-spring](106-url-shortener-spring/) | Shortens long links and counts clicks | Advanced | Spring Data, redirects, caching |
| 107 | [107-spell-checker-bk-tree](107-spell-checker-bk-tree/) | Finds misspelled words and suggests the closest ones | Advanced | Levenshtein, BK-tree |
| 108 | [108-cpu-scheduling-simulator](108-cpu-scheduling-simulator/) | Compares FCFS, SJF and Round Robin with Gantt charts | Advanced | Operating system scheduling |
| 109 | [109-image-steganography](109-image-steganography/) | Hides messages in image pixels and reads them back | Advanced | BufferedImage, LSB |
| 110 | [110-json-parser-from-scratch](110-json-parser-from-scratch/) | Parses and formats JSON without a library | Advanced | Lexer, recursive descent |
| 111 | [111-tetris-swing](111-tetris-swing/) | Tetris with ghost piece and next piece preview | Advanced | Collision, rotation matrix |
| 112 | [112-trip-price-aggregator](112-trip-price-aggregator/) | Collects prices from simulated providers concurrently | Advanced | CompletableFuture, timeouts |
| 113 | [113-http-server-from-scratch](113-http-server-from-scratch/) | An HTTP/1.1 file server on raw sockets | Advanced | HTTP protocol, routing |
| 114 | [114-text-diff-tool](114-text-diff-tool/) | Shows the difference of two texts in a git-like format | Advanced | Myers algorithm, dynamic programming |
| 115 | [115-mandelbrot-explorer-javafx](115-mandelbrot-explorer-javafx/) | Renders the Mandelbrot set in parallel with zoom | Advanced | Canvas, parallel computing |
| 116 | [116-flashcard-spaced-repetition](116-flashcard-spaced-repetition/) | Schedules flashcards along the forgetting curve | Advanced | JavaFX with SQLite, SM-2 |
| 117 | [117-udp-service-discovery](117-udp-service-discovery/) | Lets services find each other on the network | Advanced | UDP multicast, heartbeats |
| 118 | [118-event-bus-library](118-event-bus-library/) | Connects components through annotated event listeners | Advanced | Custom annotations, reflection |
| 119 | [119-string-search-benchmark](119-string-search-benchmark/) | Compares KMP, Boyer-Moore and Rabin-Karp | Advanced | Text search algorithms |
| 120 | [120-spring-boot-file-storage-api](120-spring-boot-file-storage-api/) | An API for uploading, downloading and versioning files | Advanced | Multipart, safe file paths |
| 121 | [121-bloom-filter-library](121-bloom-filter-library/) | Checks membership with little memory and measures the error rate | Advanced | Probabilistic data structures |
| 122 | [122-external-merge-sort](122-external-merge-sort/) | Sorts files that do not fit into memory | Advanced | K-way merge, buffered I/O |
| 123 | [123-digital-signature-tool](123-digital-signature-tool/) | Signs and verifies files with Ed25519 | Advanced | Public key cryptography |
| 124 | [124-ticket-booking-transactions](124-ticket-booking-transactions/) | Prevents selling a seat twice with transactions | Advanced | Transactions, rollback, race conditions |
| 125 | [125-boids-flocking-simulation](125-boids-flocking-simulation/) | Animates flocking birds with adjustable rules | Advanced | Vectors, spatial grid |
| 126 | [126-fork-join-image-filter](126-fork-join-image-filter/) | Applies blur and edge detection filters in parallel | Advanced | ForkJoinPool, convolution |
| 127 | [127-markdown-to-html-converter](127-markdown-to-html-converter/) | Converts Markdown files to safe HTML | Advanced | Text parsing, HTML escaping |
| 128 | [128-mini-test-framework](128-mini-test-framework/) | A small test framework with its own @Test annotation | Advanced | Reflection, how JUnit works |
| 129 | [129-kanban-board-javafx](129-kanban-board-javafx/) | A persistent kanban board with drag and drop | Advanced | MVVM, drag and drop |
| 130 | [130-spring-boot-jwt-notes-api](130-spring-boot-jwt-notes-api/) | A notes API where users can only reach their own notes | Advanced | Spring Security, JWT |
| 131 | [131-concurrent-skip-list](131-concurrent-skip-list/) | A sorted set that is safe for many threads | Expert | Skip list, fine-grained locking |
| 132 | [132-regex-engine-nfa](132-regex-engine-nfa/) | Compiles and runs regular expressions from scratch | Expert | Thompson NFA, automata |
| 133 | [133-database-connection-pool](133-database-connection-pool/) | Lends connections and detects leaks | Expert | Dynamic proxies, resource management |
| 134 | [134-sudoku-dancing-links](134-sudoku-dancing-links/) | Solves Sudoku and generates puzzles with one solution | Expert | Exact cover, Algorithm X |
| 135 | [135-mini-dependency-injection](135-mini-dependency-injection/) | A small Spring-like DI container | Expert | IoC, cycle detection |
| 136 | [136-genetic-algorithm-tsp](136-genetic-algorithm-tsp/) | Solves the traveling salesman problem by evolution and draws it live | Expert | Genetic algorithms |
| 137 | [137-websocket-whiteboard](137-websocket-whiteboard/) | A shared drawing board between browsers | Expert | WebSocket protocol, NIO |
| 138 | [138-property-based-testing-library](138-property-based-testing-library/) | Tests with random input and shrinks failures to the smallest example | Expert | Generators, shrinking |
| 139 | [139-mini-orm-annotations](139-mini-orm-annotations/) | Maps classes to SQLite tables with annotations | Expert | ORM, metadata |
| 140 | [140-blockchain-merkle-ledger](140-blockchain-merkle-ledger/) | An educational chain with mining and Merkle proofs | Expert | Hash chains, proof of work |
| 141 | [141-chess-engine-swing](141-chess-engine-swing/) | Chess with full rules against the computer | Expert | Alpha-beta pruning |
| 142 | [142-actor-model-library](142-actor-model-library/) | Message-passing actors with failure supervision | Expert | Actor model, supervision |
| 143 | [143-spring-boot-live-auction](143-spring-boot-live-auction/) | An auction service with live bids | Expert | Optimistic locking, SSE |
| 144 | [144-spreadsheet-formula-engine](144-spreadsheet-formula-engine/) | A mini spreadsheet with formulas and dependencies | Expert | Topological sorting, JTable |
| 145 | [145-b-plus-tree-storage](145-b-plus-tree-storage/) | A page-based key-value store on disk | Expert | B+ tree, RandomAccessFile |
| 146 | [146-reverse-proxy-load-balancer](146-reverse-proxy-load-balancer/) | Distributes requests to healthy servers | Expert | Load balancing, health checks |
| 147 | [147-redis-protocol-server](147-redis-protocol-server/) | A small server that speaks the Redis protocol | Expert | RESP, NIO Selector, persistence |
| 148 | [148-spring-boot-circuit-breaker](148-spring-boot-circuit-breaker/) | Keeps one service running when the other one fails | Expert | Microservices, resilience patterns |
| 149 | [149-bytecode-language-vm](149-bytecode-language-vm/) | A compiler and virtual machine for a small language | Expert | Compilers, stack machines |
| 150 | [150-raft-consensus-simulator](150-raft-consensus-simulator/) | Simulates leader election and log replication between servers | Expert | Distributed systems, Raft |
<!-- projects-end -->

---

## 👨‍💻 Author

Furkan Yavuz Genç  
Computer Engineer Student
