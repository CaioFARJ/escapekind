# EscapeKind

**Would a classmate agree to speak up with you if you walked away the first time?**

EscapeKind is a branching escape room about bullying and cyberbullying. You play a bystander. Your choices in a school corridor and on a social network affect whether a witness will help you piece together what happened.

[Download the offline game](https://github.com/CaioFARJ/escapekind/raw/refs/heads/master/docs/EscapeKind.zip) · [Compare two routes](docs/demo.md) · [Read the design notes](docs/design.md) · [See test runs](https://github.com/CaioFARJ/escapekind/actions)

![EscapeKind’s opening scene, with the school corridor on the left and four ways to respond on the right.](docs/images/corridor.png)

## Play in English

Download the ZIP, extract it and open **EscapeKind.html** in a modern browser. The English demo runs offline, keeps progress in memory and needs no account. It includes all three chapters, the evidence puzzle and three possible endings. Reloading starts a new game.

To run the same demo from a checkout instead, use Python 3 from the repository root.

```sh
python3 -m http.server 8000 --bind 127.0.0.1 --directory src/main/resources/static
```

Open [the local demo](http://127.0.0.1:8000/demo.html). Choose **Larger text** or **Text only** to adjust the reading experience. The [walkthrough](docs/demo.md) suggests two paths through the story.

## The design question

Early playtesters wanted more ways to help. A witness named Rita now remembers how you responded in earlier chapters. Telling her what to do, reassuring her and offering to go together can lead to different outcomes. The evidence puzzle asks you to distinguish records someone could verify from guesses.

![An evidence file with a witness statement and a selection of possible records.](docs/images/evidence.png)

An ending describes a sequence of choices under the game's rules. There has been no controlled evaluation of changes in real-world behavior. [Design, evidence and limitations](docs/design.md)

## Architecture

```mermaid
flowchart TD
    A[English interface] --> B[Shared story engine]
    C[Portuguese interface] --> B
    D[Story graph and translations] --> B
    B --> E[In-memory demo]
    B --> F[Spring Boot REST API]
    F --> G[Session and event services]
    G --> H[(PostgreSQL)]
    I[Admin dashboard] --> J[Restricted reports]
    J --> G
```

The [engine](src/main/resources/static/js/engine.js) handles scene transitions, evidence, dialogue and saved progress. In the server edition, the [Java services](src/main/java/org/escapekind/service) score events, store sessions and generate rankings. The demo uses a small in-memory scoring adapter.

## Run the server edition

Use JDK 17, PostgreSQL and the included Maven wrapper. Start with a dedicated local database named `escapekind` and an account that can create tables in it. From a Bash shell, provide the connection settings at runtime. The password prompt keeps the value out of shell history.

```bash
export DB_URL='jdbc:postgresql://127.0.0.1:5432/escapekind'
read -r -p 'Database user: ' DB_USER
read -r -s -p 'Database password: ' DB_PASSWORD
printf '\n'
export DB_USER DB_PASSWORD
SERVER_ADDRESS=127.0.0.1 ./mvnw spring-boot:run
```

Open [the English game](http://127.0.0.1:8080/) or [the original Portuguese edition](http://127.0.0.1:8080/index.html). The server keeps game events. A nickname is optional and can appear with a score in the public ranking. Use a fictional name. Each language keeps a separate browser save.

**Upgrading an existing installation?** The server now needs database settings at runtime. No administrator is created on a new database unless both optional settings are present. Existing accounts retain their stored credentials. [Read the migration notes](docs/design.md#administration-and-upgrades) before starting the server.

## Verify the game

```sh
./mvnw -Dspring.profiles.active=test test
node --test src/test/js/puzzle.test.js
python3 tools/bundle.py
git diff --exit-code -- docs/EscapeKind.zip
```

- Java tests use an isolated H2 database. They cover session lifecycle, scoring, ranking, access to reports and the English routes.
- Node.js 24 runs the actual browser engine with simulated storage and HTTP. The [puzzle test](src/test/js/puzzle.test.js) checks 8,192 selections across 16 starting routes and five dialogue sequences, plus separate resume and English demo tests.
- The [offline builder](tools/bundle.py) combines the same assets into one HTML file. The workflow rebuilds the archive and checks for changes.

EscapeKind began as a computer engineering capstone. AI assistance supported the English edition, test improvements, packaging and documentation.
