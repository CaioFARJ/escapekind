# Play EscapeKind in English

The story puts you in the corridor as older students shove a classmate against a locker. Your first two choices change who is prepared to help you later. You can play all three chapters and the evidence puzzle in either English mode.

## Play without installing anything

[Download the offline ZIP](https://github.com/CaioFARJ/escapekind/raw/refs/heads/master/docs/EscapeKind.zip), extract it and open **EscapeKind.html**. The file includes the story and illustrations.

## Run from a source checkout

Run this command from the repository root with Python 3 installed.

```sh
python3 -m http.server 8000 --bind 127.0.0.1 --directory src/main/resources/static
```

Open [the local demo](http://127.0.0.1:8000/demo.html) in a browser. The first chapter starts immediately. Press **Ctrl+C** in the terminal to stop the server. Opening the unbundled demo.html file directly can prevent the browser from loading the story.

The demo loads the scripts, story and illustrations from the local server. It keeps your decisions in memory, makes no game API requests and has no nickname field or leaderboard. Reload to start over. **Text only** hides the illustrations and **Larger text** increases the type size. You can also use Tab, Space and Enter.

![The first scene with four possible responses to bullying in the school corridor.](images/corridor.png)

## Compare two paths

1. Speak up in the corridor. On LinkUp, report the post and leave a supportive comment. Offer to go into the office with Rita. Look for her statement in the list.
2. Restart and walk past the group. Close LinkUp without responding. Make the same offer to Rita. What changed?
3. On another run, vary the documents you take inside. In the final chapter, ask to speak to the teacher. Compare the teacher’s response with your previous ending.

![Rita has given the player a written account. Three records are selected for the school office.](images/evidence.png)

The order of the records changes each time. The puzzle assesses which documents are verifiable in this fictional story. A person can always ask for help without having a record of what happened.

## Use the server-backed game

Follow the [server setup](../README.md#run-the-server-edition) and open `/en.html` on the running Spring application. Use a fictional nickname or leave it blank. The server records gameplay events and calculates the score. Completed scores and nicknames can appear in the public ranking. The browser stores a session ID and progress locally to offer a resume option. Treat saved session IDs as private.

The Portuguese version remains at `/index.html`. Each language uses a separate browser save. The Python file server serves the demo assets only and cannot provide the session API.

## What the demo exercises

- [The original narrative](../src/main/resources/static/narrative.json) defines the routes, evidence flags, companion thresholds and response outcomes.
- [The English text](../src/main/resources/static/js/english.js) uses the original IDs. The [shared engine](../src/main/resources/static/js/engine.js) still decides what Rita does and how to classify each set of records.
- In the local demo, defending, supporting, reporting and walking away earn 3, 2, 1 and 0 points respectively. The three endings start at 0, 3 and 7 points. Those rules mirror the Java services and should be reviewed together if the scoring changes. The puzzle alters the story without adding points.

The score describes a route through this game. It cannot measure how someone would behave outside it.
