package com.mycompany.holidaily.util;

import com.mycompany.holidaily.dao.WordDAO;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;
import java.util.Queue;
import java.util.LinkedList;
import java.util.Locale;

public class WordLadderUtil {
    // Checks if a word ladder is possible
    public static boolean isWordLadder(String start, String end) {
        return getLadderLength(start, end) != -1;
    }

    // Calculates the shortest word ladder using BFS
    public static int getLadderLength(String start, String end) {
        if (start == null || end == null) {
            return -1;
        }
        start = start.trim().toUpperCase(Locale.ROOT);
        end = end.trim().toUpperCase(Locale.ROOT);

        // Validate the format of words
        if (!start.matches("[A-Z]{5}")
                || !end.matches("[A-Z]{5}")) {
            return -1;
        }

        if (start.equals(end)) {
            return -1;
        }

        // Make sure both words exist
        if (!CacheList.contains(start)
                || !CacheList.contains(end)) {

            return -1;
        }

        // Retrieve blocked words once per search
        Set<String> blockedWords;
        try {
            WordDAO wordDAO = new WordDAO();
            blockedWords = wordDAO.getAllBlockedWords();

        } catch (SQLException e) {
            // Do not approve a puzzle if the blocked word list couldn't be gotten
            throw new IllegalStateException(
                    "Could not load blocked words", e);
        }
        // Neither endpoint can be a blocked word
        if (blockedWords.contains(start)
                || blockedWords.contains(end)) {
            return -1;
        }

        Queue<String> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();

        queue.add(start);
        visited.add(start);

        int length = 1;

        while (!queue.isEmpty()) {
            // Number of words at BFS level
            int levelSize = queue.size();
            for (int k = 0; k < levelSize; k++) {
                String word = queue.poll();
                if (word.equals(end)) {
                    return length;
                }

                char[] chars = word.toCharArray();
                
                // Try one letter at a time
                for (int i = 0; i < 5; i++) {
                    char original = chars[i];
                    for (char letter = 'A';
                            letter <= 'Z'; letter++) {
                        if (letter == original) {
                            continue;
                        }
                        chars[i] = letter;
                        String candidate =
                                new String(chars);

                        // Only use valid words
                        if (CacheList.contains(candidate)
                                && !blockedWords.contains(candidate)
                                && !visited.contains(candidate)) {

                            visited.add(candidate);
                            queue.add(candidate);
                        }
                    }
                    chars[i] = original;
                }
            }
            length++;
        }
        // No solution was found
        return -1;
    }

    // Returns the number of letter changes required.
    public static int getMinimumSteps(
            String start, String end) {

        int length = getLadderLength(start, end);

        if (length == -1) {
            return -1;
        }

        return length - 1;
    }
    
 // Calculates a score based on how efficiently the player completed the puzzle
 public static double calculateScore(
         int stepsTaken, int minimumSteps) {

     // Get rid of invalid step counts
     if (minimumSteps <= 0
             || stepsTaken < minimumSteps) {

         throw new IllegalArgumentException(
                 "Invalid number of steps");
     }

     double score =
             ((double) minimumSteps / stepsTaken) * 100;

     // Round the score 
     return Math.round(score * 100.0) / 100.0;
 }
 
 //Calculates puzzle difficulty based on the shortest solution.
public static int calculateDifficulty(int minimumSteps) {
  if (minimumSteps <= 0) {
      throw new IllegalArgumentException(
              "Minimum steps must be positive");
  }
  return Math.min(100, minimumSteps * 10);
}
}