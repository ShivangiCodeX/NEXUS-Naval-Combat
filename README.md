# NEXUS: Naval Combat — Milestone 1

A Java Swing desktop prototype with a custom dark-navy/electric-cyan interface and a playable local pass-and-play Battleship game.

## Requirements
- Windows 10/11
- JDK 17 or newer (the JDK includes `java` and `javac`)

## Run on Windows
1. Extract the ZIP folder.
2. Install a JDK if you do not already have one.
3. Double-click `run.bat`.

Or open a terminal in this folder and run:
```bat
javac -encoding UTF-8 -d out src\Main.java
java -cp out Main
```

## What works in this build
- Custom NEXUS title screen
- How-to-play briefing
- 10 x 10 target grid
- Random placement of the five-ship fleet for each player
- Hit and miss feedback
- Turn switching and win detection
- Local pass-and-play on one computer

## Important
This is Milestone 1, not the final submission. It currently uses local pass-and-play. The next development milestone will add actual server/client multiplayer using Java sockets, followed by manual ship placement, improved game feedback, persistent scores, and Windows installer packaging.

## Source overview
- `src/Main.java` — application entry point, Swing screens, board generation, attack logic and drawing.

The code is intentionally kept in one source file for the first milestone so it is easy to run. We will split it into well-named classes as the project grows.
