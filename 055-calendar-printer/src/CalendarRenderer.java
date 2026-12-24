// 055-CalendarRenderer.java
// Author: Furkan Yavuz Genç
// Description: Draws month and year calendars as text. The first day of the
// week can be changed and holidays are marked with a star.

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CalendarRenderer {

    private static final int DAYS_IN_WEEK = 7;
    private static final int CELL_WIDTH = 4;
    private static final int MONTH_WIDTH = DAYS_IN_WEEK * CELL_WIDTH;
    private static final int MONTHS_PER_ROW = 3;

    // Every month uses six week rows, so that months align side by side.
    private static final int WEEK_ROWS = 6;

    private final DayOfWeek firstDay;
    private final HolidayCalendar holidays;

    public CalendarRenderer(DayOfWeek firstDay, HolidayCalendar holidays) {
        this.firstDay = firstDay;
        this.holidays = holidays;
    }

    // Return a month as a list of lines with the same width.
    public List<String> renderMonth(YearMonth month) {

        List<String> lines = new ArrayList<>();

        String title = month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                + " " + month.getYear();
        lines.add(center(title));
        lines.add(renderDayNames());

        // Count how many cells are empty before the first day of the month.
        int offset = (month.atDay(1).getDayOfWeek().getValue()
                - firstDay.getValue() + DAYS_IN_WEEK) % DAYS_IN_WEEK;

        for (int row = 0; row < WEEK_ROWS; row++) {

            StringBuilder line = new StringBuilder();

            for (int column = 0; column < DAYS_IN_WEEK; column++) {

                int day = row * DAYS_IN_WEEK + column - offset + 1;
                line.append(renderDay(month, day));
            }

            lines.add(line.toString());
        }

        return lines;
    }

    // Print the months of a year in a grid with three columns.
    public String renderYear(int year) {

        StringBuilder text = new StringBuilder();

        for (int first = 1; first <= 12; first += MONTHS_PER_ROW) {

            List<List<String>> months = new ArrayList<>();

            for (int month = first; month < first + MONTHS_PER_ROW; month++) {
                months.add(renderMonth(YearMonth.of(year, month)));
            }

            // Join line 1 of all months, then line 2 and so on.
            for (int line = 0; line < months.getFirst().size(); line++) {

                for (List<String> month : months) {
                    text.append(month.get(line)).append("   ");
                }

                text.append(System.lineSeparator());
            }
        }

        return text.toString();
    }

    private String renderDayNames() {

        StringBuilder line = new StringBuilder();

        for (int i = 0; i < DAYS_IN_WEEK; i++) {

            String name = firstDay.plus(i).getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            line.append(String.format(" %s", name.substring(0, 2))).append(' ');
        }

        return line.toString();
    }

    private String renderDay(YearMonth month, int day) {

        if (day < 1 || day > month.lengthOfMonth()) {
            return " ".repeat(CELL_WIDTH);
        }

        LocalDate date = month.atDay(day);
        return String.format("%3d%s", day, holidays.contains(date) ? "*" : " ");
    }

    private String center(String title) {

        int left = (MONTH_WIDTH - title.length()) / 2;
        return " ".repeat(left) + title + " ".repeat(MONTH_WIDTH - title.length() - left);
    }
}
