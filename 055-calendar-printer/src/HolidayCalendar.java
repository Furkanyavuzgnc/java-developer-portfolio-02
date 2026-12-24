// 055-HolidayCalendar.java
// Author: Furkan Yavuz Genç
// Description: Keeps the holidays of the user. Yearly holidays repeat every
// year, single holidays belong to one date.

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Map;
import java.util.TreeMap;

public class HolidayCalendar {

    // TreeMap keeps the holidays sorted by date.
    private final Map<MonthDay, String> yearly = new TreeMap<>();
    private final Map<LocalDate, String> single = new TreeMap<>();

    public void addYearly(MonthDay day, String name) {
        yearly.put(day, name);
    }

    public void addSingle(LocalDate date, String name) {
        single.put(date, name);
    }

    public boolean contains(LocalDate date) {
        return nameOf(date) != null;
    }

    // Return the name of the holiday, or null for a normal day.
    public String nameOf(LocalDate date) {

        String name = single.get(date);
        return name != null ? name : yearly.get(MonthDay.from(date));
    }

    public void print() {

        yearly.forEach((day, name) -> System.out.printf("  every year %02d-%02d  %s%n",
                day.getMonthValue(), day.getDayOfMonth(), name));
        single.forEach((date, name) -> System.out.println("  " + date + "        " + name));
    }
}
