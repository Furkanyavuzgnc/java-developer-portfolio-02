// 089-MazeSolver.java
// Author: Furkan Yavuz Genç
// Description: Three search algorithms. They differ mainly in the data
// structure that holds the waiting cells.

package maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public enum MazeSolver {

    // A queue visits near cells first and always finds a shortest path.
    BREADTH_FIRST {
        @Override
        public Solution solve(Maze maze) {

            Deque<Cell> queue = new ArrayDeque<>();
            Map<Cell, Cell> previous = new HashMap<>();
            List<Cell> visited = new ArrayList<>();

            queue.add(maze.start());
            previous.put(maze.start(), null);

            while (!queue.isEmpty()) {

                Cell cell = queue.remove();
                visited.add(cell);

                if (cell.equals(maze.goal())) {
                    return new Solution(buildPath(previous, cell), visited);
                }

                for (Cell next : maze.reachable(cell)) {
                    if (!previous.containsKey(next)) {
                        previous.put(next, cell);
                        queue.add(next);
                    }
                }
            }

            throw new IllegalStateException("The goal cannot be reached.");
        }
    },

    // A stack follows one way to its end. The path can be longer than necessary.
    DEPTH_FIRST {
        @Override
        public Solution solve(Maze maze) {

            Deque<Cell> stack = new ArrayDeque<>();
            Map<Cell, Cell> previous = new HashMap<>();
            Set<Cell> done = new HashSet<>();
            List<Cell> visited = new ArrayList<>();

            stack.push(maze.start());
            previous.put(maze.start(), null);

            while (!stack.isEmpty()) {

                Cell cell = stack.pop();

                // A cell can be on the stack more than once.
                if (!done.add(cell)) {
                    continue;
                }

                visited.add(cell);

                if (cell.equals(maze.goal())) {
                    return new Solution(buildPath(previous, cell), visited);
                }

                for (Cell next : maze.reachable(cell).reversed()) {
                    if (!done.contains(next)) {
                        previous.put(next, cell);
                        stack.push(next);
                    }
                }
            }

            throw new IllegalStateException("The goal cannot be reached.");
        }
    },

    // Prefers cells with a small sum of "steps so far" and "estimated rest".
    // The estimate is never too large, so the path is always a shortest one.
    A_STAR {
        @Override
        public Solution solve(Maze maze) {

            record Candidate(Cell cell, int steps, int estimate) {
            }

            PriorityQueue<Candidate> queue = new PriorityQueue<>(
                    Comparator.comparingInt(Candidate::estimate)
                            .thenComparing(Comparator.comparingInt(Candidate::steps).reversed()));
            Map<Cell, Cell> previous = new HashMap<>();
            Map<Cell, Integer> steps = new HashMap<>();
            Set<Cell> done = new HashSet<>();
            List<Cell> visited = new ArrayList<>();

            queue.add(new Candidate(maze.start(), 0, maze.start().distanceTo(maze.goal())));
            previous.put(maze.start(), null);
            steps.put(maze.start(), 0);

            while (!queue.isEmpty()) {

                Cell cell = queue.remove().cell();

                if (!done.add(cell)) {
                    continue;
                }

                visited.add(cell);

                if (cell.equals(maze.goal())) {
                    return new Solution(buildPath(previous, cell), visited);
                }

                int nextSteps = steps.get(cell) + 1;

                for (Cell next : maze.reachable(cell)) {
                    if (nextSteps < steps.getOrDefault(next, Integer.MAX_VALUE)) {
                        steps.put(next, nextSteps);
                        previous.put(next, cell);
                        queue.add(new Candidate(next, nextSteps, nextSteps + next.distanceTo(maze.goal())));
                    }
                }
            }

            throw new IllegalStateException("The goal cannot be reached.");
        }
    };

    public abstract Solution solve(Maze maze);

    // Go back from the goal to the start.
    private static List<Cell> buildPath(Map<Cell, Cell> previous, Cell goal) {

        LinkedList<Cell> path = new LinkedList<>();

        for (Cell cell = goal; cell != null; cell = previous.get(cell)) {
            path.addFirst(cell);
        }

        return List.copyOf(path);
    }
}
