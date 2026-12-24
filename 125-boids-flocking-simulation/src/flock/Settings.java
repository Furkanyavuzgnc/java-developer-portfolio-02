// 125-Settings.java
// Author: Furkan Yavuz Genç
// Description: The strength of the three rules. The user changes these
// values with sliders.

package flock;

public final class Settings {

    public static final double MIN_SPEED = 1.5;
    public static final double MAX_SPEED = 4;

    // Volatile: the window changes the values while the simulation reads them.
    private volatile double separation = 1;
    private volatile double alignment = 1;
    private volatile double cohesion = 1;
    private volatile double viewRadius = 45;

    public double separation() {
        return separation;
    }

    public void setSeparation(double value) {
        separation = value;
    }

    public double alignment() {
        return alignment;
    }

    public void setAlignment(double value) {
        alignment = value;
    }

    public double cohesion() {
        return cohesion;
    }

    public void setCohesion(double value) {
        cohesion = value;
    }

    public double viewRadius() {
        return viewRadius;
    }

    public void setViewRadius(double value) {
        viewRadius = value;
    }
}
