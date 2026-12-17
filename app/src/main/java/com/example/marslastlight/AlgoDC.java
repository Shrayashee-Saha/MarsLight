package com.example.marslastlight;

/**
 * Divide and conquer: the "solar window" puzzle.
 * Find the run of consecutive days with the largest total solar energy.
 *
 * Divide the days into two halves. The best window is the best of:
 *   1. the best window entirely in the left half,
 *   2. the best window entirely in the right half,
 *   3. the best window that crosses the middle (best suffix of the left + best prefix of the right).
 */
public final class AlgoDC {

    private AlgoDC() {}

    /** Returns {sum, startIndex, endIndex} of the best window (inclusive). */
    public static int[] maxSubarray(int[] a) {
        return solve(a, 0, a.length - 1);
    }

    private static int[] solve(int[] a, int lo, int hi) {
        if (lo == hi) return new int[]{a[lo], lo, lo};
        int mid = (lo + hi) >>> 1;
        int[] left = solve(a, lo, mid);
        int[] right = solve(a, mid + 1, hi);
        int[] cross = crossing(a, lo, mid, hi);
        return best(left, best(right, cross));
    }

    private static int[] crossing(int[] a, int lo, int mid, int hi) {
        int leftSum = Integer.MIN_VALUE, leftIdx = mid, s = 0;
        for (int i = mid; i >= lo; i--) {          // best suffix ending at mid
            s += a[i];
            if (s > leftSum) { leftSum = s; leftIdx = i; }
        }
        int rightSum = Integer.MIN_VALUE, rightIdx = mid + 1;
        s = 0;
        for (int j = mid + 1; j <= hi; j++) {      // best prefix starting at mid+1
            s += a[j];
            if (s > rightSum) { rightSum = s; rightIdx = j; }
        }
        return new int[]{leftSum + rightSum, leftIdx, rightIdx};
    }

    private static int[] best(int[] x, int[] y) {
        return x[0] >= y[0] ? x : y;
    }
}
