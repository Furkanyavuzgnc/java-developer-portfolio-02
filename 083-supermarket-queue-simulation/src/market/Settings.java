// 083-Settings.java
// Author: Furkan Yavuz Genç
// Description: The input values of one simulated day.

package market;

public record Settings(int checkouts, double customersPerHour, double averageServiceMinutes,
                       double openingHours, QueuePolicy policy) {

    public Settings {

        if (checkouts < 1 || checkouts > 50) {
            throw new IllegalArgumentException("The number of checkouts must be between 1 and 50.");
        }
        if (!(customersPerHour > 0 && customersPerHour <= 2000)) {
            throw new IllegalArgumentException("The number of customers must be between 0 and 2000 per hour.");
        }
        if (!(averageServiceMinutes > 0 && averageServiceMinutes <= 60)) {
            throw new IllegalArgumentException("The service time must be between 0 and 60 minutes.");
        }
        if (!(openingHours > 0 && openingHours <= 1000)) {
            throw new IllegalArgumentException("The opening hours must be between 0 and 1000.");
        }
    }

    public Settings withCheckouts(int number) {
        return new Settings(number, customersPerHour, averageServiceMinutes, openingHours, policy);
    }

    public Settings withPolicy(QueuePolicy newPolicy) {
        return new Settings(checkouts, customersPerHour, averageServiceMinutes, openingHours, newPolicy);
    }

    // The work that arrives compared to the work that all checkouts can do.
    // From 1.0 upwards, the queue grows until the market closes.
    public double load() {
        return customersPerHour / 60 * averageServiceMinutes / checkouts;
    }
}
