package com.example.marslastlight.algorithms;

/** Kadane's Algorithm & Stock Buy/Sell - Mission: Resource Market */
public class ResourceMarket {

    public static int maxSubarraySum(int[] prices) {
        if (prices == null || prices.length == 0) return 0;
        int maxSoFar = prices[0];
        int currMax = prices[0];
        for (int i = 1; i < prices.length; i++) {
            currMax = Math.max(prices[i], currMax + prices[i]);
            maxSoFar = Math.max(maxSoFar, currMax);
        }
        return maxSoFar;
    }

    public static int maxProfit(int[] prices) {
        if (prices == null || prices.length < 2) return 0;
        int minPrice = prices[0];
        int maxProfit = 0;
        for (int i = 1; i < prices.length; i++) {
            if (prices[i] < minPrice) {
                minPrice = prices[i];
            } else {
                maxProfit = Math.max(maxProfit, prices[i] - minPrice);
            }
        }
        return maxProfit;
    }
}
