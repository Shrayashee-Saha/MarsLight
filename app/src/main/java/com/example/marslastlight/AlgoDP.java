package com.example.marslastlight;

/**
 * 1D dynamic programming: the "oxygen rationing" puzzle.
 * Pick canisters with the most oxygen, but never two neighbours (a neighbour pair breaks the seal).
 *
 * dp[i] = best oxygen using the first i canisters
 * dp[0] = 0, dp[1] = a[0]
 * dp[i] = max(dp[i-1], dp[i-2] + a[i-1])   (skip canister i, or take it and skip i-1)
 */
public final class AlgoDP {

    private AlgoDP() {}

    public static int[] table(int[] a) {
        int n = a.length;
        int[] dp = new int[n + 1];
        if (n >= 1) dp[1] = a[0];
        for (int i = 2; i <= n; i++) {
            dp[i] = Math.max(dp[i - 1], dp[i - 2] + a[i - 1]);
        }
        return dp;
    }

    /** Traces the table back to the chosen canisters. */
    public static boolean[] choose(int[] a) {
        int[] dp = table(a);
        boolean[] pick = new boolean[a.length];
        int i = a.length;
        while (i >= 1) {
            if (dp[i] == dp[i - 1]) {
                i--;                    // canister i was not needed
            } else {
                pick[i - 1] = true;     // canister i is in the best set
                i -= 2;                 // so canister i-1 is not
            }
        }
        return pick;
    }
}
