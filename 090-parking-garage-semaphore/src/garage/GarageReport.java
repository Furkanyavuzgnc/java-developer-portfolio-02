// 090-GarageReport.java
// Author: Furkan Yavuz Genç
// Description: The result of one simulated day.

package garage;

public record GarageReport(int cars, int served, int gaveUp, int highestOccupancy,
                           double averageWaitMillis, long incomeCents, long milliseconds) {
}
