// 105-QueryBuilderTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the created SQL text and the order of the parameters.

package sql;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static sql.Condition.and;
import static sql.Condition.columns;
import static sql.Condition.contains;
import static sql.Condition.eq;
import static sql.Condition.gt;
import static sql.Condition.in;
import static sql.Condition.isNull;
import static sql.Condition.none;
import static sql.Condition.not;
import static sql.Condition.or;

class QueryBuilderTest {

    private static void assertQuery(String sql, List<Object> parameters, Query query) {
        assertEquals(sql, query.sql());
        assertEquals(parameters, query.parameters());
    }

    @Test
    void simpleSelect() {
        assertQuery("SELECT * FROM book", List.of(), Sql.select().from("book").build());
    }

    @Test
    void completeSelectKeepsTheParameterOrder() {

        Query query = Sql.select("a.name", "SUM(b.price) AS total").from("author AS a")
                .limit(5)
                .having(gt("SUM(b.price)", 100))
                .where(eq("a.country", "TR"))
                .leftJoin("book AS b", and(columns("b.author_id", "a.id"), eq("b.language", "en")))
                .groupBy("a.name")
                .orderByDesc("total")
                .build();

        assertQuery("SELECT a.name, SUM(b.price) AS total FROM author AS a "
                + "LEFT JOIN book AS b ON (b.author_id = a.id AND b.language = ?) "
                + "WHERE a.country = ? GROUP BY a.name HAVING SUM(b.price) > ? ORDER BY total DESC LIMIT ?",
                List.of("en", "TR", 100, 5), query);
    }

    @Test
    void nestedConditionsHaveParentheses() {
        assertQuery("SELECT * FROM t WHERE (a = ? AND (b = ? OR c IS NULL))", List.of(1, 2),
                Sql.select().from("t").where(eq("a", 1)).where(or(eq("b", 2), isNull("c"))).build());
    }

    @Test
    void emptyConditionsDisappear() {
        assertQuery("SELECT * FROM t WHERE a = ?", List.of(1),
                Sql.select().from("t").where(and(none(), or(none(), eq("a", 1)), none())).build());
    }

    @Test
    void emptyListIsAlwaysFalse() {
        assertQuery("SELECT * FROM t WHERE NOT (1 = 0)", List.of(),
                Sql.select().from("t").where(not(in("a", List.of()))).build());
    }

    @Test
    void subqueriesBringTheirParameters() {

        Select cheap = Sql.select("author_id").from("book").where(eq("price", 5));

        assertQuery("SELECT * FROM author WHERE (x = ? AND id IN (SELECT author_id FROM book WHERE price = ?) AND y = ?)",
                List.of(1, 5, 2),
                Sql.select().from("author").where(and(eq("x", 1), in("id", cheap), eq("y", 2))).build());
    }

    @Test
    void wildcardsInTheTextAreEscaped() {
        assertEquals(List.of("%50!% !!!_%"),
                Sql.select().from("t").where(contains("a", "50% !_")).build().parameters());
    }

    @Test
    void pagesUseLimitAndOffset() {
        assertQuery("SELECT * FROM t LIMIT ?", List.of(10), Sql.select().from("t").page(1, 10).build());
        assertQuery("SELECT * FROM t LIMIT ? OFFSET ?", List.of(10, 20), Sql.select().from("t").page(3, 10).build());
    }

    @Test
    void insertSupportsNullAndSeveralRows() {
        assertQuery("INSERT INTO t (a, b) VALUES (?, ?), (?, ?)", Arrays.asList(1, null, 2, "x"),
                Sql.insertInto("t").columns("a", "b").values(1, null).values(2, "x").build());
        assertThrows(IllegalArgumentException.class, () -> Sql.insertInto("t").columns("a", "b").values(1));
    }

    @Test
    void updateAndDeleteAreProtectedAgainstMissingConditions() {

        assertQuery("UPDATE t SET a = ?, b = ? WHERE id = ?", Arrays.asList(1, null, 7),
                Sql.update("t").set("a", 1).set("b", null).where(eq("id", 7)).build());
        assertQuery("DELETE FROM t", List.of(), Sql.deleteFrom("t").allRows().build());

        assertThrows(IllegalStateException.class, () -> Sql.update("t").set("a", 1).build());
        assertThrows(IllegalStateException.class, () -> Sql.deleteFrom("t").where(none()).build());
    }

    @Test
    void comparingWithNullIsAMistake() {
        assertThrows(IllegalArgumentException.class, () -> eq("a", null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"a; DROP TABLE t", "a--", "a b", "", "1a", "a'", "\"a\"", "a.b.c", "(SELECT 1)", "a\n"})
    void dangerousNamesAreRejected(String name) {
        assertThrows(IllegalArgumentException.class, () -> Sql.select().from(name));
        assertThrows(IllegalArgumentException.class, () -> Sql.select(name));
        assertThrows(IllegalArgumentException.class, () -> Sql.select().orderBy(name));
        assertThrows(IllegalArgumentException.class, () -> eq(name, 1));
    }
}
