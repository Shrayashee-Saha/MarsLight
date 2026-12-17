# MARS: LAST LIGHT (Android, 3D OpenGL ES, 5-level campaign)

A 3D survival game on a Mars map. Walk with the on-screen joystick, collect oxygen tanks (cyan)
and energy cells (amber), and find the stranded rover (red) before your oxygen runs out.

What you see:
- A 3D terrain built from the map: rock ridges, craters (slow) and canyons (dangerous)
- A day and night cycle with sun lighting, ambient light and fog
- Dust storms every 2 minutes that thin the fog and drift dust past the camera
- A third-person camera that follows the astronaut
- SCAN ROUTE runs Dijkstra on the terrain and draws the cheapest path in 3D

## Requirements
- Android Studio (latest stable)
- An Android phone with OpenGL ES 2.0 (every phone from about 2012 on) or an emulator
- USB debugging on the phone, if you use a cable

## Setup

1. In Android Studio choose **New Project > Empty Views Activity**.
   - Name: `MarsLastLight`
   - Package name: `com.example.marslastlight`
   - Language: **Java**
   - Minimum SDK: **API 24**
   Let Gradle finish syncing, so the wrapper and the `values` folder (theme and icons) are created.

2. Copy this zip's top-level Gradle files (`settings.gradle.kts`, `build.gradle.kts`,
   `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties`) and the `app/` folder
   into your project. Replace what is there, if asked.

3. Build > Make Project. It should compile with no errors.

4. Run on your phone or an emulator.

## Campaign

Every level has its own goal, map, time of day, colours and algorithm puzzle.

| Level | Title | Goal | Algorithm puzzle (required) | Map and time |
|---|---|---|---|---|
| 1 | The Stranded Rover | reach the rover | none (Dijkstra route scan) | scattered rocks, morning |
| 2 | Thin Air | collect 5 oxygen canisters | none required; oxygen cache = 1D DP (optional) | canyon stripes, noon |
| 3 | Sector Sweep | link beacons with cables, then visit 4 beacons (3:20) | cable network = Kruskal (required) | crater field, dusk |
| 4 | Storm Shelter | relay the signal, then hold the shelter 2 minutes | relay = Bellman-Ford (required); solar log = D&C (optional) | ridge wall with gaps, storms every minute |
| 5 | Last Light | collect 4 energy cells, pipes to the relay, reach 3 rovers (4:20) | pipe network = Edmonds-Karp (required); oxygen cache = DP (optional) | maze, night |

## Algorithm puzzles (terminals)

Purple, blue, teal, gold and orange terminals on the map open puzzles. Solve a puzzle for a reward.
Failing lets you step off and back on to retry. Each puzzle has a HINT that shows the algorithm's work.

| Puzzle | Algorithm | Task | Reward |
|---|---|---|---|
| Oxygen cache | 1D dynamic programming | pick canisters with the most oxygen, no two neighbours | +30 oxygen |
| Solar log | divide and conquer (maximum subarray) | pick the start and end day of the best run | +35 energy |
| Power cables | Kruskal's MST | pick the cheapest cables that connect beacons A, B, C, D without a loop | +20 energy |
| Relay signal | Bellman-Ford (negative edge) | route the signal from S to T with the smallest total delay | +25 energy |
| Pipe network | Edmonds-Karp max flow | choose the maximum flow from the Plant to the Relay Dome | +40 energy |

Answers the game checks:
- Oxygen cache values 4, 7, 2, 9, 5, 1, 8, 3: best = 24.
- Solar log values -3, 4, -2, 6, -5, 3, 2, -4, 5, -1: best run = 9 (days 2 to 9).
- Cable costs A-B 2, A-C 3, B-C 1, B-D 4, C-D 5: MST = 7.
- Relay delays S→A 4, S→B 5, A→B -2, B→C 3, A→C 6, C→T 2, B→T 9: shortest S→T = 7 via S-A-B-C-T.
- Pipe network (the course network): maximum flow = 23.

## Look and feel

- The game screen runs in landscape (the layout of the concept picture). Menus and puzzles stay in portrait.
- Gradient sky with a glowing sun, warm light and dust fog that thickens during storms.
- The astronaut is built from several parts: suit, backpack, helmet with visor, arms, legs, boots and a chest light.
- Oxygen and energy are shown as bars at the top of the screen.

## Controls
- Drag anywhere to move. A joystick appears under your finger.
- Tap **SCAN ROUTE** to draw the cheapest path to the rover.
- Reach the rover to win. Run out of oxygen and the mission fails.

## Files
```
app/src/main/AndroidManifest.xml
app/src/main/java/com/example/marslastlight/
    MainActivity.java        menu screen
    GameActivity.java        game screen and HUD
    MarsGLSurfaceView.java   GL surface, joystick and touch
    AlgoDP.java              1D dynamic programming (oxygen cache)
    AlgoDC.java              divide and conquer (solar log)
    AlgoBF.java              Bellman-Ford (relay signal)
    AlgoKruskal.java         Kruskal's MST (power cables)
    AlgoEK.java              Edmonds-Karp max flow (pipe network)
    CablePuzzleActivity.java, RelayPuzzleActivity.java, FlowPuzzleActivity.java
    PuzzleActivity.java      puzzle screen for the terminals
    MarsRenderer.java        terrain, lighting, fog, objects, rovers, timer, game logic
    LevelConfig.java         the five levels (rovers, storms, time limits, drain)
    Progress.java            saved progress (unlocked levels, story seen)
    Story.java               backstory text
    StoryActivity.java       backstory screen
    Camera.java              third-person follow camera
    DustStorm.java           dust particles
    Shaders.java             GLSL vertex and fragment shaders
    ShaderProgram.java       shader compile and link helper
    Mesh.java                static mesh on the GPU (terrain, cubes)
    LineBuffer.java          dynamic points and lines (route, dust)
    MathUtil.java            matrix helpers (perspective, look-at, multiply)
    World.java               map generation and Dijkstra route finder
app/src/main/res/layout/
    activity_main.xml        menu with level buttons
    activity_game.xml        game screen and HUD
    activity_story.xml       backstory screen
    activity_puzzle.xml      puzzle screen
tools/missions.py            reference algorithm code (runs on a computer)
docs/Mars_Last_Light_Design.pdf
```

## Quality settings
In `MarsRenderer.java`, set `HIGH_QUALITY = false` for low-end phones. This removes the dust
storm particles and reduces the particle count.

## Not yet included
Mission algorithms beyond Dijkstra (Bellman-Ford, Floyd-Warshall, Edmonds-Karp oxygen pipes,
N-Queens antennas, bipartite rescue matching, topological building order, Kosaraju broken links,
Huffman transmissions), a save system, sound, and detailed 3D models.
