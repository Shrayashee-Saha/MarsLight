package com.example.marslastlight.algorithms;

import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

/** Huffman Coding Compression Algorithm - Mission: Last Transmission */
public class HuffmanCoding {

    public static class HuffmanNode implements Comparable<HuffmanNode> {
        public final char ch;
        public final int freq;
        public HuffmanNode left, right;

        public HuffmanNode(char ch, int freq) {
            this.ch = ch;
            this.freq = freq;
        }

        public HuffmanNode(int freq, HuffmanNode left, HuffmanNode right) {
            this.ch = '\0';
            this.freq = freq;
            this.left = left;
            this.right = right;
        }

        @Override
        public int compareTo(HuffmanNode other) {
            return Integer.compare(this.freq, other.freq);
        }

        public boolean isLeaf() {
            return this.left == null && this.right == null;
        }
    }

    public static Map<Character, String> buildHuffmanCodes(String text) {
        if (text == null || text.isEmpty()) return new HashMap<>();
        Map<Character, Integer> freqMap = new HashMap<>();
        for (char c : text.toCharArray()) {
            freqMap.put(c, freqMap.getOrDefault(c, 0) + 1);
        }

        PriorityQueue<HuffmanNode> pq = new PriorityQueue<>();
        for (Map.Entry<Character, Integer> entry : freqMap.entrySet()) {
            pq.add(new HuffmanNode(entry.getKey(), entry.getValue()));
        }

        while (pq.size() > 1) {
            HuffmanNode left = pq.poll();
            HuffmanNode right = pq.poll();
            HuffmanNode parent = new HuffmanNode(left.freq + right.freq, left, right);
            pq.add(parent);
        }

        HuffmanNode root = pq.peek();
        Map<Character, String> huffmanCodes = new HashMap<>();
        generateCodes(root, "", huffmanCodes);
        return huffmanCodes;
    }

    private static void generateCodes(HuffmanNode node, String code, Map<Character, String> huffmanCodes) {
        if (node == null) return;
        if (node.isLeaf()) {
            huffmanCodes.put(node.ch, code.isEmpty() ? "0" : code);
            return;
        }
        generateCodes(node.left, code + "0", huffmanCodes);
        generateCodes(node.right, code + "1", huffmanCodes);
    }
}
