package com.example.marslastlight;

/**
 * One campaign level. Each level sets its own goals; a level is won when ALL of its goals are met.
 * Goals a level does not set are simply not required.
 *
 *   rovers        reach every stranded rover
 *   beacons       visit every survey beacon
 *   o2Needed      collect this many oxygen canisters
 *   cellsNeeded   collect this many energy cells
 *   shelterSeconds  spend this many seconds inside the shelter zone (around the landing pad)
 *   timeLimit     the level is lost when time runs out (0 = no limit)
 */
public class LevelConfig {

    public final int number;
    public final String title;
    public final String briefing;
    public final long seed;

    public int[][] rovers = new int[0][];
    public int[][] beacons = new int[0][];
    public int o2Needed = 0;
    public int cellsNeeded = 0;
    public float shelterSeconds = 0f;

    public int rockPct = 14, craterPct = 6, canyonPct = 3;
    public int pickups = 14;
    public float startOxygen = 100f;
    public float drainMultiplier = 1.0f;
    public float timeLimit = 0f;
    public float stormPeriod = 120f;
    public float stormLength = 30f;
    public int puzzles = 0;             // puzzle terminals: 1 DP cache, 2 solar log (D&C), 4 cables (Kruskal), 8 relay (Bellman-Ford), 16 flow (Edmonds-Karp)
    public int requiredPuzzles = 0;     // puzzles that must be solved to win (same bits)
    public String algorithm = "";       // algorithm name shown on the Colony mission banner

    // the look and layout of the level
    public int layout = 0;              // 0 scatter, 1 canyon stripes, 2 crater field, 3 ridge wall, 4 maze
    public float dayStart = 0.30f;      // 0 = midnight, 0.25 = sunrise, 0.5 = noon, 0.75 = sunset
    public float fogBase = 0f;          // extra dust haze on every frame
    public int sandRgb = 0xC76B47;      // ground colour
    public int rockRgb = 0x6B4029;      // rock colour

    public LevelConfig(int number, String title, String briefing, long seed) {
        this.number = number;
        this.title = title;
        this.briefing = briefing;
        this.seed = seed;
    }

    public LevelConfig rovers(int[][] r) { rovers = r; return this; }
    public LevelConfig beacons(int[][] b) { beacons = b; return this; }
    public LevelConfig collect(int oxygenTanks, int energyCells) { o2Needed = oxygenTanks; cellsNeeded = energyCells; return this; }
    public LevelConfig shelter(float seconds) { shelterSeconds = seconds; return this; }
    public LevelConfig terrain(int rock, int crater, int canyon) { rockPct = rock; craterPct = crater; canyonPct = canyon; return this; }
    public LevelConfig pickups(int n) { pickups = n; return this; }
    public LevelConfig oxygen(float start, float drain) { startOxygen = start; drainMultiplier = drain; return this; }
    public LevelConfig timer(float seconds) { timeLimit = seconds; return this; }
    public LevelConfig storms(float period, float length) { stormPeriod = period; stormLength = length; return this; }
    public LevelConfig puzzleTerminals(int bits) { puzzles = bits; return this; }
    public LevelConfig require(int bits) { requiredPuzzles = bits; return this; }
    public LevelConfig algorithm(String name) { algorithm = name; return this; }
    public LevelConfig look(int layoutStyle, float dayStart, float fogBase, int sandRgb, int rockRgb) {
        this.layout = layoutStyle; this.dayStart = dayStart; this.fogBase = fogBase;
        this.sandRgb = sandRgb; this.rockRgb = rockRgb; return this;
    }

    public static final int COUNT = 5;

    public static final LevelConfig[] ALL = {
        new LevelConfig(1, "The Stranded Rover",
            "Find the beacon of Pathfinder-7 and reach the crew. Walk carefully: the storm season has begun.",
            42L)
            .rovers(new int[][]{{34, 10}})
            .terrain(14, 6, 3).pickups(18).oxygen(100f, 1.0f).storms(120f, 30f)
            .look(0, 0.30f, 0.00f, 0xC76B47, 0x6B4029),

        new LevelConfig(2, "Thin Air",
            "The air is thinning across the dunes. Collect five oxygen canisters to keep the Dome breathing. A sealed oxygen cache is on the map too: its computer only opens for a safe set of canisters, with no two neighbours taken.",
            7L)
            .collect(5, 0)
            .terrain(15, 8, 6).pickups(14).oxygen(80f, 1.3f).storms(100f, 30f).puzzleTerminals(1)
            .look(1, 0.50f, 0.00f, 0xA8442E, 0x4A2418),

        new LevelConfig(3, "Sector Sweep",
            "Four survey beacons were placed before the storm. First link them with the cheapest power cable network, then visit each beacon. You have three minutes and twenty seconds.",
            99L)
            .beacons(new int[][]{{34, 8}, {8, 8}, {34, 34}, {20, 22}})
            .terrain(16, 9, 6).pickups(12).oxygen(90f, 1.3f).storms(90f, 30f).timer(200f).puzzleTerminals(4).require(4)
            .look(2, 0.78f, 0.03f, 0x8C7B6E, 0x4B4440),

        new LevelConfig(4, "Storm Shelter",
            "The storms now come every minute. Send the signal from the Dome to the field station through the fastest relay route (one amplifier has a negative delay). Then survive two minutes inside the shelter zone. Outside, the storm eats your oxygen twice as fast. The solar log is optional.",
            1234L)
            .shelter(120f)
            .terrain(17, 10, 8).pickups(12).oxygen(90f, 1.5f).storms(60f, 35f).puzzleTerminals(10).require(8)
            .look(3, 0.28f, 0.05f, 0xD9762B, 0x7A3A1E),

        new LevelConfig(5, "Last Light",
            "Three crews are still out there. Collect four energy cells, push the maximum energy through the pipe network to the relay, then reach all three crews before the cold closes in. Mars will not wait.",
            2026L)
            .rovers(new int[][]{{34, 10}, {30, 34}, {8, 30}})
            .collect(0, 4)
            .terrain(18, 12, 10).pickups(10).oxygen(80f, 1.6f).timer(260f).storms(45f, 40f).puzzleTerminals(17).require(16)
            .look(4, 0.97f, 0.04f, 0x5E6B7F, 0x2E3642)
    };

    public static LevelConfig get(int number) {
        return ALL[Math.max(1, Math.min(COUNT, number)) - 1];
    }
}
