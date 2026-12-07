# Mini Redis

[![CI](https://github.com/mertatan12/mini-redis-java/actions/workflows/ci.yml/badge.svg)](https://github.com/mertatan12/mini-redis-java/actions/workflows/ci.yml)

A small in-memory key-value server, built from scratch in plain Java 21 (no frameworks) to learn how a database like Redis works inside: the network protocol, concurrency, key expiry, memory limits and persistence.

It speaks the Redis protocol (RESP) and supports a subset of Redis commands.

## Features

| Command | Example | Reply |
|---|---|---|
| `PING [message]` | `PING` | `PONG` |
| `ECHO message` | `ECHO hello` | `"hello"` |
| `SET key value [EX seconds]` | `SET code 1234 EX 60` | `OK` |
| `GET key` | `GET code` | `"1234"` or `(nil)` |
| `DEL key [key ...]` | `DEL a b` | number of deleted keys |
| `INCR key` | `INCR visits` | new value |
| `EXPIRE key seconds` | `EXPIRE session 30` | `1` / `0` |
| `TTL key` | `TTL code` | seconds left, `-1` = no expiry, `-2` = no key |
| `DBSIZE` | `DBSIZE` | number of keys |
| `SAVE` | `SAVE` | `OK` (writes a snapshot to disk) |

Also:
- **Many clients at once**: one virtual thread per connection
- **Key expiry**: lazy and active, like Redis
- **Memory limit**: maximum key count with LRU eviction
- **Persistence**: snapshot file with atomic writes, auto-save every 5 seconds, loaded again on startup

## Demo

```
> SET user alice
OK
> GET user
"alice"
> SET code 1234 EX 10
OK
> TTL code
(integer) 10
> INCR visits
(integer) 1
```

## Architecture

```mermaid
flowchart LR
    C[Client] -- RESP over TCP --> S[Server<br/>virtual thread per client]
    S --> P[RespParser]
    S --> R[CommandRegistry]
    R --> CMD[SetCommand / GetCommand / ...<br/>one class per command]
    CMD --> D[(DataStore<br/>LinkedHashMap + TTL + LRU)]
    B[Background thread] -- every 1s: remove expired keys --> D
    B -- every 5s: save if changed --> F[Persistence]
    F -- snapshot --> FILE[(dump.mrdb)]
```

| Class | Responsibility |
|---|---|
| `Server` | Accepts connections and gives each client its own virtual thread |
| `RespParser` / `Resp` | Reads commands and writes replies in the RESP format |
| `CommandRegistry` + `commands/*` | Command pattern: each command is a small class with one job |
| `DataStore` | The data, with expiry times and LRU order |
| `Persistence` | Saves and loads snapshots |

Adding a new command means writing one new class and registering it in one line. The server code does not change.

## Design decisions and trade-offs

### Concurrency: finding and fixing a race condition
Once the server handled many clients at the same time, I wrote a stress test (`StressTest`): 10 clients each send `INCR counter` 1,000 times, so the result must be exactly 10,000.

| Version | Result |
|---|---|
| `ConcurrentHashMap` with `get` + `put` | **9,540** (460 updates lost) |
| `ConcurrentHashMap.compute()` (atomic) | **10,000** every run |

Each `ConcurrentHashMap` operation is thread-safe on its own, but read and write were two separate operations, so another thread could slip in between them (a lost update). Making read-modify-write a single atomic step fixed it.

Later than, LRU needed access order, which `ConcurrentHashMap` does not track. I switched to `LinkedHashMap` with one lock (`synchronized`). It is simpler and clearly correct, at the cost of parallelism. Real Redis avoids locks completely by running commands on a single thread.

### A bug the tests found: the "Turkish i"
The first time I ran the tests on my own laptop (Windows, Turkish locale), one failed: `ping` in lowercase returned `unknown command`. The reason: `"ping".toUpperCase()` uses the computer's language, and in Turkish the capital of `i` is `İ` (with a dot), so the result was `PİNG`, not `PING`. Any lowercase command containing an `i` was broken on Turkish machines, but worked everywhere else.

The fix is `toUpperCase(Locale.ROOT)`, which does not depend on the language. A test now switches the locale to Turkish on purpose, so this bug is caught on every machine, including the CI server.

### Key expiry: lazy + active
- **Lazy**: a key is checked when someone reads it. This is cheap, but keys that nobody reads would stay in memory forever.
- **Active**: a background thread removes expired keys every second.

Expiry is stored as an absolute timestamp, not as "seconds left", so it stays correct after a restart. Time comes from an injected `Clock`, so the tests move a fake clock forward instead of sleeping.

### Memory limit: LRU eviction
When the store full, the least recently used key is removed. This uses `LinkedHashMap` in access-order mode, which keeps a hash map plus a doubly linked list, so every operation is O(1). Real Redis uses an *approximated* LRU (it samples a few random keys) to save memory.

### Persistence: snapshots (like Redis RDB)
- The data is copied while holding the lock (fast) and written to disk without the lock (slow), so clients are not blocked during the write.
- It is written to `dump.mrdb.tmp` first and then atomically renamed. A crash during the write leaves the old file intact, never a half-written one.
- The file starts with a magic header (`MINIREDIS1`) so a wrong file is never loaded as data.
- Trade-off: after a hard crash, up to the last 5 seconds of writes can be lost. An append-only log (Redis AOF) would lose less, but the file keeps growing and startup gets slower.

## Running

Requires Java 21 or newer and Maven (or open the project in IntelliJ IDEA).

```bash
mvn package
java -cp target/classes com.mertatan.miniredis.Server
```

In a second terminal, start the bundled client:

```bash
java -cp target/classes com.mertatan.miniredis.Client
```

Run the stress test while the server is running:

```bash
java -cp target/classes com.mertatan.miniredis.StressTest
```

## Tests

```bash
mvn test
```

39 JUnit 5 tests cover the data store (including expiry with a fake clock, LRU order and concurrent increments), the protocol parser, every command's exact RESP reply, and save/load round-trips. They also run on every push with GitHub Actions.

## Limitations

These are known and intentional, to keep the project small:
- The parser reads line by line, so values containing `\r\n` are not supported. Real Redis reads by byte length.
- Active expiry scans every key each second. Redis samples random keys instead, which scales to millions.
- The memory limit counts keys, not bytes.
- Only string values; no lists, hashes or sets.
- No authentication, replication or AOF. For safety the server only accepts connections from the same machine (`127.0.0.1`), like Redis does by default.
