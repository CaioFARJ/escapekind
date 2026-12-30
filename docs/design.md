# Designing a consequential choice

The initial question was how to give the bystander a meaningful role. Early feedback highlighted a gap. Players could react to an incident, but they wanted more ways to help later. The revised design gives a witness a memory of the player's earlier actions.

## What the player can change

1. The first two chapters each offer four responses. A player who ignores both incidents cannot persuade Rita to contribute. Intervening in one chapter makes her hesitant. Intervening twice makes her more willing.
2. The dialogue still matters. A refusal is final. Offering to accompany Rita can succeed when a demand would fail. A second request cannot duplicate a statement.
3. The puzzle combines earlier records, distractors and any witness statement. A strong file includes every available valid record and no distractors. A partial or mixed selection with at least one valid record is weak. Selecting no valid records produces an empty file.
4. Evidence changes the response in the narrative. The separate support score determines the ending. Players can see how the two mechanisms interact by repeating a route and changing only their evidence selection.

The fictional rules simplify a complex situation. The score gives more points to direct intervention than to asking an adult. Safety and context can make other choices appropriate. The game is intended to start a discussion. A player can seek help without first collecting proof.

## What is tested

The original puzzle checker duplicated parts of the decision logic. That let changes to the shipped code go undetected. The current [test](../src/test/js/puzzle.test.js) loads the same engine and story as the browser, drives each route, submits subsets through the public game interface and checks results against the evidence flags with an independent bit mask. A failure reports the route and selected IDs and makes the test process fail.

The 8,192 submissions cover the specified route and dialogue matrix. They do not exhaust every possible sequence of browser interactions. Separate tests reload saved sessions, check an English playthrough and exercise the REST API against H2. The demo duplicates the Java scoring thresholds in a small adapter. Changes to the thresholds require checking both editions.

## Data flow

| Mode | Data kept | Visibility |
| --- | --- | --- |
| Offline ZIP | State in memory while the document is open | Local browser only |
| Local static demo | Same gameplay state plus ordinary asset requests to the local file server | No game API or ranking |
| Server edition | Session ID, optional nickname, timestamps, choices and scores. The browser also saves progress. | A public leaderboard displays nicknames and scores. Administrative reports require the administrator role. |

The session ID allows the game to resume without a login. Treat it like a private link. The demo is the simplest option for a classroom walkthrough. The server is a prototype for local evaluation. It does not enforce verified player identity or independently reconstruct every valid game path from submitted events.

## Administration and upgrades

- Use a dedicated PostgreSQL database. Set `DB_URL`, `DB_USER` and `DB_PASSWORD` in the launching process or supply the corresponding Spring datasource properties. The current development setup allows Hibernate to update tables. Back up an existing database first.
- Optional first-run settings are `ESCAPE_ADMIN_USER` and `ESCAPE_ADMIN_PASSWORD`. Supply both through a private runtime configuration if you need the dashboard. Leave both unset to skip account creation. The application stores a BCrypt hash for a new administrator.
- Existing accounts are never reset by provisioning. Removing the settings also leaves existing accounts in place. If a previous configuration used repository defaults, rotate the database password and reset or retire the old administrator in the database. A source update cannot revoke an existing password.
- The dashboard at `/admin.html` reads protected endpoints using HTTP Basic authentication. Keep local testing on loopback. An external deployment would need TLS, access restrictions, a retention policy and a review of the public session endpoints.

## Evaluation questions

A follow-up usability study could compare the same story with and without the witness mechanic. Can players explain why Rita reacted differently? Can they distinguish a first-hand account from an assumption? A separate study would be needed to evaluate any change in behavior beyond the game. The repository contains no playtester records.
