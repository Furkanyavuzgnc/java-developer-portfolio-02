// 139-SessionTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the mapping with a temporary database.

package orm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionTest {

    enum Color {
        RED, BLUE
    }

    @Entity(table = "order")
    static class Everything {
        @Id
        Long id;
        int small;
        Long large;
        double decimal;
        boolean flag;
        String text;
        BigDecimal money;
        LocalDate date;
        Color color;
        @Column(name = "group")
        String team;
        transient Object ignored;
    }

    // An employee can have a boss, who is an employee too.
    @Entity
    static class Employee {
        @Id
        Long id;
        @Column(required = true, unique = true)
        String fullName;
        Employee boss;

        Employee() {
        }

        Employee(String fullName, Employee boss) {
            this.fullName = fullName;
            this.boss = boss;
        }
    }

    @TempDir
    private Path folder;

    private String url;
    private final List<String> statements = new ArrayList<>();

    @BeforeEach
    void createTables() {
        url = "jdbc:sqlite:" + folder.resolve("test.db");
        try (Session session = open()) {
            session.createTables(Everything.class, Employee.class);
            session.commit();
        }
        statements.clear();
    }

    private Session open() {
        return Session.open(url, statements::add);
    }

    private void addEmployees(Employee... employees) {
        try (Session session = open()) {
            for (Employee employee : employees) {
                session.add(employee);
            }
            session.commit();
        }
        statements.clear();
    }

    @Test
    void storesAllTypes() {

        Everything full = new Everything();
        full.small = Integer.MIN_VALUE;
        full.large = Long.MAX_VALUE;
        full.decimal = 0.1;
        full.flag = true;
        full.text = "ü'); drop table \"order\"; --";
        full.money = new BigDecimal("12345678901234567890.10");
        full.date = LocalDate.of(2024, 2, 29);
        full.color = Color.BLUE;
        full.team = "x";

        try (Session session = open()) {
            session.add(full);
            session.add(new Everything());
            session.commit();
        }

        try (Session session = open()) {
            Everything loaded = session.find(Everything.class, full.id);
            assertEquals(full.small, loaded.small);
            assertEquals(full.large, loaded.large);
            assertEquals(full.decimal, loaded.decimal);
            assertTrue(loaded.flag);
            assertEquals(full.text, loaded.text);
            assertEquals(full.money, loaded.money);
            assertEquals(full.date, loaded.date);
            assertEquals(full.color, loaded.color);
            Everything empty = session.query(Everything.class).where("color", null).first().orElseThrow();
            assertNull(empty.large);
            assertNull(empty.date);
            assertEquals(1, session.query(Everything.class).where("flag", true).where("text", full.text).count());
        }
    }

    @Test
    void everyRowIsOnlyOneObject() {
        Employee ann = new Employee("Ann", null);
        addEmployees(ann);
        try (Session session = open()) {
            Employee first = session.find(Employee.class, ann.id);
            assertSame(first, session.find(Employee.class, ann.id));
            assertSame(first, session.query(Employee.class).where("fullName", "Ann").first().orElseThrow());
            assertNull(session.find(Employee.class, 99));
        }
    }

    @Test
    void onlyChangedColumnsAreWritten() {
        Employee ann = new Employee("Ann", null);
        addEmployees(ann);
        try (Session session = open()) {
            Employee loaded = session.find(Employee.class, ann.id);
            statements.clear();
            session.commit();
            assertEquals(List.of(), statements);
            loaded.fullName = "Anna";
            session.commit();
            session.commit();
            assertEquals(List.of("update \"employee\" set \"full_name\" = ? where \"id\" = ?"), statements);
        }
    }

    @Test
    void newObjectsAreInsertedInTheCorrectOrder() {
        Employee ann = new Employee("Ann", null);
        Employee bob = new Employee("Bob", ann);
        Employee cem = new Employee("Cem", bob);
        addEmployees(cem, bob, ann);
        try (Session session = open()) {
            Employee loaded = session.query(Employee.class).where("boss", bob).first().orElseThrow();
            assertEquals("Ann", loaded.boss.boss.fullName);
        }
    }

    @Test
    void referencesAreLoadedWithFewQueries() {
        Employee boss = new Employee("Boss", null);
        List<Employee> all = new ArrayList<>(List.of(boss));
        for (int i = 0; i < 1200; i++) {
            Employee manager = new Employee("Manager " + i, boss);
            all.add(manager);
            all.add(new Employee("Worker " + i, manager));
        }
        addEmployees(all.toArray(Employee[]::new));
        try (Session session = open()) {
            List<Employee> workers = session.query(Employee.class)
                    .where("fullName", Query.Operator.CONTAINS, "worker").list();
            assertEquals(1200, workers.size());
            workers.forEach(worker -> assertEquals("Boss", worker.boss.boss.fullName));
            // 1 for the workers, 3 for 1200 managers, 1 for the boss
            assertEquals(5, statements.size());
        }
    }

    @Test
    void employeesCanReferToThemselvesAndInCircles() {
        Employee ann = new Employee("Ann", null);
        Employee bob = new Employee("Bob", ann);
        addEmployees(ann, bob);
        try (Session session = open()) {
            session.find(Employee.class, ann.id).boss = session.find(Employee.class, bob.id);
            session.commit();
        }
        try (Session session = open()) {
            Employee loaded = session.find(Employee.class, ann.id);
            assertSame(loaded, loaded.boss.boss);
        }
    }

    @Test
    void withoutCommitNothingIsStored() {
        Employee ann = new Employee("Ann", null);
        try (Session session = open()) {
            session.add(ann);
            assertEquals(1, session.query(Employee.class).count());
            assertNotNull(ann.id);
        }
        assertNull(ann.id);
        try (Session session = open()) {
            assertEquals(0, session.query(Employee.class).count());
            session.add(ann);
            session.commit();
        }
        assertNotNull(ann.id);
    }

    @Test
    void anErrorUndoesTheWholeSession() {
        Employee first = new Employee("Ann", null);
        try (Session session = open()) {
            session.add(first);
            session.add(new Employee("Ann", null));
            assertThrows(OrmException.class, session::commit);
            assertThrows(OrmException.class, session::commit);
        }
        assertNull(first.id);
        try (Session session = open()) {
            assertEquals(0, session.query(Employee.class).count());
        }
    }

    @Test
    void removesObjectsButProtectsReferences() {
        Employee ann = new Employee("Ann", null);
        Employee bob = new Employee("Bob", ann);
        addEmployees(ann, bob);
        try (Session session = open()) {
            session.remove(session.find(Employee.class, ann.id));
            assertThrows(OrmException.class, session::commit);
        }
        try (Session session = open()) {
            session.remove(session.find(Employee.class, ann.id));
            session.remove(session.find(Employee.class, bob.id));
            assertNull(session.find(Employee.class, bob.id));
            session.commit();
            assertEquals(0, session.query(Employee.class).count());
        }
    }

    @Test
    void forgottenObjectsAreReported() {
        try (Session session = open()) {
            session.add(new Employee("Bob", new Employee("Ann", null)));
            assertTrue(assertThrows(OrmException.class, session::commit).getMessage().contains("not added"));
        }
    }

    @Test
    void queriesAreSafe() {
        addEmployees(new Employee("100%", null), new Employee("1000", null));
        try (Session session = open()) {
            assertEquals(1, session.query(Employee.class).where("fullName", Query.Operator.CONTAINS, "0%").count());
            assertThrows(OrmException.class, () -> session.query(Employee.class).orderBy("id; drop table employee"));
            assertThrows(OrmException.class, () -> session.query(Everything.class).where("date", "yesterday"));
            assertThrows(OrmException.class, () -> session.query(Everything.class)
                    .where("money", Query.Operator.LESS, BigDecimal.TEN));
            assertEquals(0, session.query(Everything.class).where("small", 5).count());
        }
    }

    @Entity
    static class NoId {
        String text;
    }

    @Entity
    static class UnknownType {
        @Id
        Long id;
        List<String> list;
    }

    @Test
    void mistakesInTheMappingAreExplained() {
        assertTrue(assertThrows(OrmException.class, () -> EntityMapping.of(NoId.class)).getMessage().contains("@Id"));
        assertTrue(assertThrows(OrmException.class, () -> EntityMapping.of(UnknownType.class)).getMessage()
                .contains("UnknownType.list is not supported"));
        assertThrows(OrmException.class, () -> EntityMapping.of(String.class));
        assertEquals("book_loan2_x", EntityMapping.snakeCase("BookLoan2X"));
    }

    // Random work in many sessions, compared with a simple map.
    @Test
    void behavesLikeAMap() {

        TreeMap<Long, String> expected = new TreeMap<>();
        Random random = new Random(139);

        for (int round = 0; round < 60; round++) {
            try (Session session = open()) {

                TreeMap<Long, String> current = new TreeMap<>(expected);

                for (int i = 0; i < 15; i++) {
                    String text = "text " + random.nextInt(1000);
                    long id = current.isEmpty() ? 1 : new ArrayList<>(current.keySet())
                            .get(random.nextInt(current.size()));
                    Everything entity = session.find(Everything.class, id);
                    assertEquals(current.get(id), entity == null ? null : entity.text);

                    if (entity == null || random.nextInt(3) == 0) {
                        Everything added = new Everything();
                        added.text = text;
                        session.add(added);
                        assertEquals(current.size() + 1, session.query(Everything.class).count());
                        current.put(added.id, text);
                    } else if (random.nextBoolean()) {
                        entity.text = text;
                        current.put(id, text);
                    } else {
                        session.remove(entity);
                        current.remove(id);
                    }
                }

                assertEquals(List.copyOf(current.values()), session.query(Everything.class).orderBy("id").list()
                        .stream().map(entity -> entity.text).toList());

                if (random.nextBoolean()) {
                    session.commit();
                    expected = current;
                }
            }
        }
    }
}
