package com.mycompany.holidaily.util;

import java.util.HashSet;
import java.util.Set;

public class WordLadderUtil {

    // Checks if a word ladder is possible.
    public static boolean isWordLadder(String start, String end) {
        return getLadderLength(start, end) != -1;
    }

    // Calculates the shortest word ladder using
    // bidirectional breadth-first search.
    public static int getLadderLength(String start, String end) {

        if (start == null || end == null) {
            return -1;
        }

        start = start.trim().toUpperCase();
        end = end.trim().toUpperCase();

        // Both words must contain exactly five letters.
        if (!start.matches("[A-Z]{5}") ||
                !end.matches("[A-Z]{5}")) {
            return -1;
        }

        // Both words must exist in the dictionary.
        if (!CacheList.contains(start) ||
                !CacheList.contains(end)) {
            return -1;
        }

        // A puzzle cannot have identical words.
        if (start.equals(end)) {
            return -1;
        }

        Set<String> front = new HashSet<>();
        Set<String> back = new HashSet<>();
        Set<String> visited = new HashSet<>();

        front.add(start);
        back.add(end);

        visited.add(start);
        visited.add(end);

        int length = 1;

        while (!front.isEmpty() && !back.isEmpty()) {

            // Search from the smaller side.
            if (front.size() > back.size()) {
                Set<String> temp = front;
                front = back;
                back = temp;
            }

            Set<String> nextFront = new HashSet<>();

            for (String word : front) {

                char[] chars = word.toCharArray();

                // Try changing each letter in the word.
                for (int i = 0; i < 5; i++) {

                    char savedChar = chars[i];

                    for (char j = 'A'; j <= 'Z'; j++) {

                        if (j == savedChar) {
                            continue;
                        }

                        chars[i] = j;
                        String candidate = new String(chars);

                        // The two searches have met.
                        if (back.contains(candidate)) {
                            return length + 1;
                        }

                        // Add valid, unvisited words.
                        if (CacheList.contains(candidate)
                                && !visited.contains(candidate)) {

                            visited.add(candidate);
                            nextFront.add(candidate);
                        }
                    }

                    chars[i] = savedChar;
                }
            }

            front = nextFront;
            length++;
        }

        // No possible word ladder was found.
        return -1;
    }

    // Number of letter changes instead of total words.
    public static int getMinimumSteps(String start, String end) {

        int length = getLadderLength(start, end);

        if (length == -1) {
            return -1;
        }

        return length - 1;
    }
}