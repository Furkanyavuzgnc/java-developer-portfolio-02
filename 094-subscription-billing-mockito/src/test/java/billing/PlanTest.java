// 094-PlanTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the renewal dates. These tests need no mocks, because
// dates are simple values.

package billing;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlanTest {

    @ParameterizedTest
    @CsvSource({
            "MONTHLY, 2026-01-31, 1, 2026-02-28",
            "MONTHLY, 2026-01-31, 2, 2026-03-31",
            "MONTHLY, 2026-12-15, 1, 2027-01-15",
            "YEARLY,  2024-02-29, 1, 2025-02-28",
            "YEARLY,  2024-02-29, 4, 2028-02-29"
    })
    void keepsTheOriginalDay(Plan plan, LocalDate start, int periods, LocalDate expected) {
        assertEquals(expected, plan.renewalDate(start, periods));
    }
}
