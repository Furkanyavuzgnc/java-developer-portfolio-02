// 125-Boid.java
// Author: Furkan Yavuz Genç
// Description: One bird with its position and velocity.

package flock;

public final class Boid {

    double x;
    double y;
    double velocityX;
    double velocityY;

    // The next velocity. All birds decide first and move afterwards, so the
    // result does not depend on their order.
    double nextX;
    double nextY;

    Boid(double x, double y, double velocityX, double velocityY) {
        this.x = x;
        this.y = y;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double direction() {
        return Math.atan2(velocityY, velocityX);
    }

    public double speed() {
        return Math.hypot(velocityX, velocityY);
    }
}
