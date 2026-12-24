// 076-SnakeGame.java
// Author: Furkan Yavuz Genç
// Description: The rules of the game without any graphics: movement, food,
// levels, walls and collisions.

package snake;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class SnakeGame {

    public static final int WIDTH = 30;
    public static final int HEIGHT = 20;

    private static final int FOOD_PER_LEVEL = 5;
    private static final int MAX_LEVEL = 8;

    private final Random random;

    // The first element is the head and the last one the tail.
    private final Deque<Cell> body = new ArrayDeque<>();

    // The same cells as a set, because a deque is slow for searching.
    private final Set<Cell> occupied = new HashSet<>();
    private final Set<Cell> walls = new HashSet<>();

    // Quick key presses are saved and used one after another.
    private final Deque<Direction> turns = new ArrayDeque<>();

    private Direction direction = Direction.RIGHT;
    private Cell food;
    private int eaten;
    private int score;
    private boolean over;

    public SnakeGame(Random random) {

        this.random = random;

        for (int x = 4; x <= 6; x++) {
            Cell cell = new Cell(x, HEIGHT / 2);
            body.addFirst(cell);
            occupied.add(cell);
        }

        placeFood();
    }

    // Remember a turn. Turning directly backwards would end the game at once.
    public void turn(Direction newDirection) {

        Direction last = turns.isEmpty() ? direction : turns.getLast();

        if (turns.size() < 2 && newDirection != last && !newDirection.isOpposite(last)) {
            turns.addLast(newDirection);
        }
    }

    // Move one step.
    public void move() {

        if (over) {
            return;
        }

        if (!turns.isEmpty()) {
            direction = turns.removeFirst();
        }

        Cell head = body.getFirst().next(direction);
        boolean eating = head.equals(food);

        // The tail moves away in this step, so its cell is free for the head.
        boolean tailLeaves = !eating && head.equals(body.getLast());

        if (!isInside(head) || walls.contains(head) || occupied.contains(head) && !tailLeaves) {
            over = true;
            return;
        }

        if (!eating) {
            occupied.remove(body.removeLast());
        }

        body.addFirst(head);
        occupied.add(head);

        if (eating) {
            eat();
        }
    }

    private void eat() {

        int oldLevel = level();
        eaten++;
        score += 10 * oldLevel;

        if (level() > oldLevel) {
            addWall();
        }

        placeFood();
    }

    // The level depends only on the eaten food.
    public int level() {
        return Math.min(MAX_LEVEL, 1 + eaten / FOOD_PER_LEVEL);
    }

    // The game becomes faster with every level.
    public int delay() {
        return 150 - 12 * (level() - 1);
    }

    // Add a short wall, but never close to the head of the snake.
    private void addWall() {

        for (int attempt = 0; attempt < 100; attempt++) {

            boolean horizontal = random.nextBoolean();
            int x = random.nextInt(2, WIDTH - 6);
            int y = random.nextInt(2, HEIGHT - 6);
            List<Cell> wall = new ArrayList<>();

            for (int i = 0; i < 4; i++) {
                wall.add(horizontal ? new Cell(x + i, y) : new Cell(x, y + i));
            }

            if (wall.stream().allMatch(cell -> isFree(cell) && distanceToHead(cell) > 5)) {
                walls.addAll(wall);
                return;
            }
        }
    }

    private int distanceToHead(Cell cell) {
        Cell head = body.getFirst();
        return Math.abs(cell.x() - head.x()) + Math.abs(cell.y() - head.y());
    }

    // Choose one of the free cells, so this also works on a very full board.
    private void placeFood() {

        List<Cell> free = new ArrayList<>();

        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                Cell cell = new Cell(x, y);
                if (isFree(cell)) {
                    free.add(cell);
                }
            }
        }

        if (free.isEmpty()) {
            over = true;
        } else {
            food = free.get(random.nextInt(free.size()));
        }
    }

    private boolean isFree(Cell cell) {
        return !occupied.contains(cell) && !walls.contains(cell);
    }

    private boolean isInside(Cell cell) {
        return cell.x() >= 0 && cell.x() < WIDTH && cell.y() >= 0 && cell.y() < HEIGHT;
    }

    public List<Cell> body() {
        return List.copyOf(body);
    }

    public Set<Cell> walls() {
        return Set.copyOf(walls);
    }

    public Cell food() {
        return food;
    }

    public Direction direction() {
        return direction;
    }

    public int score() {
        return score;
    }

    public boolean isOver() {
        return over;
    }
}
