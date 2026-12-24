// 074-Expense.java
// Author: Furkan Yavuz Genç
// Description: An expense as it is stored in the database. Amounts are saved
// in cents.

package expenses.model;

import java.time.LocalDate;

public record Expense(int id, LocalDate date, String category, String note, long cents) {
}
