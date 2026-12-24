// 125-Flock.java
// Author: Furkan Yavuz Genç
// Description: The simulation. Three simple rules for each bird create the
// behaviour of a whole flock.

package flock;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/*
 * Craig Reynolds, 1986:
 *
 *   Separation: do not come too close to others
 *   Alignment:  fly in the same direction as your neighbours
 *   Cohesion:   stay close to the middle of your neighbours
 *
 * There is no leader and no plan. The world is a ring: who leaves it on the
 * right side comes back on the left side.
 */
public final class Flock {

    // Below this part of the view radius, birds push each other away.
    private static final double PERSONAL_SPACE = 0.4;

    private static final double MAX_FORCE = 0.12;
    private static final double PREDATOR_RADIUS = 110;

    private final List<Boid> boids = new ArrayList<>();
    private final SpatialGrid grid = new SpatialGrid();
    private final Settings settings;
    private final Random random;
    private double width;
    private double height;

    // The place of the mouse, or NaN. All birds fly away from it.
    private double predatorX = Double.NaN;
    private double predatorY = Double.NaN;

    public Flock(double width, double height, Settings settings, Random random) {
        this.width = width;
        this.height = height;
        this.settings = settings;
        this.random = random;
    }

    public void setCount(int count) {

        while (boids.size() > count) {
            boids.removeLast();
        }

        while (boids.size() < count) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double speed = Settings.MIN_SPEED + random.nextDouble();
            boids.add(new Boid(random.nextDouble() * width, random.nextDouble() * height,
                    Math.cos(angle) * speed, Math.sin(angle) * speed));
        }
    }

    public void resize(double newWidth, double newHeight) {
        width = Math.max(100, newWidth);
        height = Math.max(100, newHeight);
        for (Boid boid : boids) {
            boid.x = wrap(boid.x, width);
            boid.y = wrap(boid.y, height);
        }
    }

    public void setPredator(double x, double y) {
        predatorX = x;
        predatorY = y;
    }

    public List<Boid> boids() {
        return boids;
    }

    public void step() {

        double radius = settings.viewRadius();
        grid.rebuild(boids, width, height, radius);

        // Every bird writes only its own next velocity, so this is safe.
        boids.parallelStream().forEach(boid -> decide(boid, radius));

        for (Boid boid : boids) {
            boid.velocityX = boid.nextX;
            boid.velocityY = boid.nextY;
            boid.x = wrap(boid.x + boid.velocityX, width);
            boid.y = wrap(boid.y + boid.velocityY, height);
        }
    }

    // Collects what a bird knows about its neighbours.
    private static final class Surroundings {
        private int count;
        private double pushX;
        private double pushY;
        private double velocityX;
        private double velocityY;
        private double centerX;
        private double centerY;
    }

    private void decide(Boid boid, double radius) {

        Surroundings near = new Surroundings();
        double personal = radius * PERSONAL_SPACE;

        grid.visitNear(boid, other -> {

            // The shortest way may lead over the border of the world.
            double dx = shortest(other.x - boid.x, width);
            double dy = shortest(other.y - boid.y, height);
            double square = dx * dx + dy * dy;

            if (other == boid || square >= radius * radius) {
                return;
            }

            near.count++;
            near.velocityX += other.velocityX;
            near.velocityY += other.velocityY;
            near.centerX += dx;
            near.centerY += dy;

            if (square < personal * personal && square > 0) {
                // The closer, the stronger.
                double strength = personal / Math.sqrt(square) - 1;
                near.pushX -= dx * strength;
                near.pushY -= dy * strength;
            }
        });

        double forceX = 0;
        double forceY = 0;

        if (near.count > 0) {
            forceX = 0.05 * settings.separation() * near.pushX
                    + 0.08 * settings.alignment() * (near.velocityX / near.count - boid.velocityX)
                    + 0.003 * settings.cohesion() * near.centerX / near.count;
            forceY = 0.05 * settings.separation() * near.pushY
                    + 0.08 * settings.alignment() * (near.velocityY / near.count - boid.velocityY)
                    + 0.003 * settings.cohesion() * near.centerY / near.count;
        }

        // A bird cannot change its direction immediately.
        double force = Math.hypot(forceX, forceY);
        double factor = force > MAX_FORCE ? MAX_FORCE / force : 1;
        double velocityX = boid.velocityX + forceX * factor;
        double velocityY = boid.velocityY + forceY * factor;

        // Fear is stronger than all other rules. NaN makes the condition false.
        double fearX = shortest(boid.x - predatorX, width);
        double fearY = shortest(boid.y - predatorY, height);
        double distance = Math.hypot(fearX, fearY);

        if (distance < PREDATOR_RADIUS && distance > 0) {
            velocityX += fearX / distance * 0.5;
            velocityY += fearY / distance * 0.5;
        }

        double speed = Math.hypot(velocityX, velocityY);
        double limited = speed == 0 ? 1 : Math.clamp(speed, Settings.MIN_SPEED, Settings.MAX_SPEED) / speed;
        boid.nextX = velocityX * limited;
        boid.nextY = velocityY * limited;
    }

    private static double shortest(double distance, double size) {
        if (distance > size / 2) {
            return distance - size;
        }
        return distance < -size / 2 ? distance + size : distance;
    }

    private static double wrap(double value, double size) {
        double result = value % size;
        return result < 0 ? result + size : result;
    }

    // 1: all birds fly in the same direction, 0: complete chaos
    public double order() {
        double x = 0;
        double y = 0;
        for (Boid boid : boids) {
            x += Math.cos(boid.direction());
            y += Math.sin(boid.direction());
        }
        return boids.isEmpty() ? 0 : Math.hypot(x, y) / boids.size();
    }
}
