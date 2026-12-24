// 055-DateCalculator.java
// Author: Furkan Yavuz Genç
// Description: Calculates the difference between dates and counts or adds
// workdays while skipping weekends and holidays.

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;

public class DateCalculator {

    private final HolidayCalendar holidays;

    public DateCalculator(HolidayCalendar holidays) {
        this.holidays = holidays;
    }

    public boolean isWorkday(LocalDate date) {

        DayOfWeek day = date.getDayOfWeek();
        return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY && !holidays.contains(date);
    }

    // Count the workdays between two dates. Both dates are included.
    public long countWorkdays(LocalDate start, LocalDate end) {

        checkOrder(start, end);
        return start.datesUntil(end.plusDays(1)).filter(this::isWorkday).count();
    }

    // Find the date after a number of workdays, for example a deadline.
    public LocalDate addWorkdays(LocalDate start, int workdays) {

        LocalDate date = start;
        int remaining = workdays;

        while (remaining > 0) {

            date = date.plusDays(1);

            if (isWorkday(date)) {
                remaining--;
            }
        }

        return date;
    }

    // Describe the difference both as a calendar period and as total days.
    public String describeDifference(LocalDate start, LocalDate end) {

        checkOrder(start, end);

        Period period = Period.between(start, end);
        long days = ChronoUnit.DAYS.between(start, end);

        return period.getYears() + " years, " + period.getMonths() + " months, "
                + period.getDays() + " days (" + days + " days, "
                + days / 7 + " weeks and " + days % 7 + " days)";
    }

    private void checkOrder(LocalDate start, LocalDate end) {

        if (start.isAfter(end)) {
            throw new IllegalArgumentException("The start date cannot be after the end date.");
        }

        // Counting day by day is only practical for a limited range.
        if (ChronoUnit.YEARS.between(start, end) > 1000) {
            throw new IllegalArgumentException("The dates can be at most 1000 years apart.");
        }
    }
}
