// 083-Report.java
// Author: Furkan Yavuz Genç
// Description: The measured values of one simulated day.

package market;

public record Report(int customers, double averageWait, double wait95, double longestWait,
                     int longestQueue, double utilization, double closingDelay) {
}
