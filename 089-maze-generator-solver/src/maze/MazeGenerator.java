// 089-MazeGenerator.java
// Author: Furkan Yavuz Genç
// Description: Two algorithms for creating random mazes, and extra openings
// that create several possible ways.

package maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public enum MazeGenerator {

    // Walk randomly until there is no free neighbour, then go back.
    // This creates long corridors.
    BACKTRACKER {
        @Override
        void carve(Maze maze, Random random) {

            Deque<Cell> path = new ArrayDeque<>();
            Set<Cell> visited = new HashSet<>();

            path.push(maze.start());
            visited.add(maze.start());

            while (!path.isEmpty()) {

                Cell cell = path.peek();
                List<Cell> free = new ArrayList<>(maze.neighbours(cell));
                free.removeAll(visited);

                if (free.isEmpty()) {
                    path.pop();
                } else {
                    Cell next = free.get(random.nextInt(free.size()));
                    maze.connect(cell, next);
                    visited.add(next);
                    path.push(next);
                }
            }
        }
    },

    // Remove random walls, but only between areas that are not connected yet.
    // This creates many short dead ends (Kruskal's algorithm).
    KRUSKAL {
        @Override
        void carve(Maze maze, Random random) {

            record Wall(Cell first, Cell second) {
            }

            List<Wall> walls = new ArrayList<>();

            for (int column = 0; column < maze.columns(); column++) {
                for (int row = 0; row < maze.rows(); row++) {
                    Cell cell = new Cell(column, row);
                    // Right and down is enough, otherwise every wall is there twice.
                    maze.neighbours(cell).stream()
                            .filter(next -> next.column() > cell.column() || next.row() > cell.row())
                            .forEach(next -> walls.add(new Wall(cell, next)));
                }
            }

            Collections.shuffle(walls, random);
            DisjointSets areas = new DisjointSets(maze.columns() * maze.rows());

            for (Wall wall : walls) {
                int first = wall.first().row() * maze.columns() + wall.first().column();
                int second = wall.second().row() * maze.columns() + wall.second().column();

                if (areas.union(first, second)) {
                    maze.connect(wall.first(), wall.second());
                }
            }
        }
    };

    abstract void carve(Maze maze, Random random);

    // Both algorithms create exactly one way between two cells. With extra
    // openings there are several ways, and the solvers can give different answers.
    public Maze generate(int columns, int rows, int extraOpenings, Random random) {

        Maze maze = new Maze(columns, rows);
        carve(maze, random);

        for (int i = 0; i < extraOpenings; i++) {
            Cell cell = new Cell(random.nextInt(columns), random.nextInt(rows));
            List<Cell> neighbours = maze.neighbours(cell);
            maze.connect(cell, neighbours.get(random.nextInt(neighbours.size())));
        }

        return maze;
    }
}
