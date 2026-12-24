// 090-Car.java
// Author: Furkan Yavuz Genç
// Description: A car with the time it wants to stay and the time the driver
// is willing to wait.

package garage;

public record Car(int number, int parkingMillis, int patienceMillis) {

    @Override
    public String toString() {
        return "Car " + number;
    }
}
