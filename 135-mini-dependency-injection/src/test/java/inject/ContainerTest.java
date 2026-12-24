// 135-ContainerTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the container with small classes.

package inject;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContainerTest {

    private static final List<String> events = new ArrayList<>();

    @BeforeEach
    void clear() {
        events.clear();
    }

    interface Animal {
    }

    static class Cat implements Animal {
    }

    @Primary
    static class Dog implements Animal {
    }

    record Zoo(List<Animal> all, Animal favorite, @Named("cat") Animal quiet) {
    }

    private static String error(Class<?>... types) {
        return assertThrows(ContainerException.class, () -> Container.of(types)).getMessage();
    }

    @Test
    void connectsComponentsByTypeNameAndPriority() {
        try (Container container = Container.of(Zoo.class, Cat.class, Dog.class)) {
            Zoo zoo = container.get(Zoo.class);
            assertInstanceOf(Dog.class, zoo.favorite);
            assertInstanceOf(Cat.class, zoo.quiet);
            assertEquals(List.of(zoo.quiet, zoo.favorite), zoo.all);
            assertSame(zoo, container.get(Zoo.class));
            assertSame(zoo.quiet, container.get(Animal.class, "cat"));
            assertEquals(2, container.getAll(Animal.class).size());
            assertEquals(List.of("cat", "dog", "dog", "cat"), container.describe().get("zoo"));
        }
    }

    static class Bird implements Animal {
    }

    record Owner(Animal animal) {
    }

    @Test
    void explainsMissingAndUnclearComponents() {
        assertEquals("The component 'owner' needs Animal. There is no such component.", error(Owner.class));
        assertEquals("The component 'owner' needs Animal. There are several ones: cat, bird. Use @Primary or @Named.",
                error(Owner.class, Cat.class, Bird.class));
        assertTrue(error(Cat.class, Cat.class).contains("two components with the name 'cat'"));
        assertTrue(error(Animal.class).contains("abstract"));
    }

    @Prototype
    static class Ticket {
    }

    record Counter(Provider<Ticket> tickets, Ticket own) {
    }

    @Test
    void prototypesAreAlwaysNew() {
        try (Container container = Container.of(Counter.class, Ticket.class)) {
            Counter counter = container.get(Counter.class);
            assertNotSame(counter.tickets.get(), counter.tickets.get());
            assertNotSame(counter.own, container.get(Ticket.class));
        }
    }

    record A(B b) {
    }

    record B(C c) {
    }

    record C(A a) {
    }

    record Start(A a) {
    }

    @Test
    void reportsCyclesBeforeAnythingIsCreated() {
        assertEquals("Cycle: a -> b -> c -> a. A Provider can solve this problem.",
                error(Start.class, A.class, B.class, C.class));
    }

    record Left(Right right) {
    }

    record Right(Provider<Left> left) {
    }

    static class Impatient {
        Impatient(Provider<Impatient> self) {
            self.get();
        }
    }

    @Test
    void providersCanBreakCycles() {
        try (Container container = Container.of(Left.class, Right.class)) {
            Left left = container.get(Left.class);
            assertSame(left, left.right.left.get());
        }
        assertTrue(error(Impatient.class).contains("still being created"));
    }

    static class Factory {
        private int count;

        @Provides
        StringBuilder text(@Named("word") String word) {
            count++;
            return new StringBuilder(word);
        }

        @Provides
        String word() {
            return "hello";
        }
    }

    @Test
    void methodsCanProvideComponents() {
        try (Container container = Container.of(Factory.class)) {
            assertEquals("hello", container.get(StringBuilder.class).toString());
            container.get(CharSequence.class, "text");
            assertEquals(1, container.get(Factory.class).count);
        }
    }

    static class Database {
        @OnStart
        private void start() {
            events.add("database started");
        }

        @OnClose
        void close() {
            events.add("database closed");
        }
    }

    static class Service {
        Service(Database database) {
        }

        @OnClose
        void close() {
            events.add("service closed");
            throw new IllegalStateException("oops");
        }
    }

    static class Broken {
        Broken(Database database) {
            throw new IllegalStateException("no disk");
        }
    }

    @Test
    void closesInReverseOrderEvenAfterErrors() {
        Container container = Container.of(Service.class, Database.class);
        assertTrue(assertThrows(ContainerException.class, container::close).getMessage().contains("oops"));
        container.close();
        assertEquals(List.of("database started", "service closed", "database closed"), events);
        assertThrows(ContainerException.class, () -> container.get(Database.class));
    }

    @Test
    void cleansUpIfTheStartFails() {
        ContainerException error = assertThrows(ContainerException.class,
                () -> Container.of(Database.class, Broken.class));
        assertEquals("no disk", error.getCause().getMessage());
        assertEquals(List.of("database closed"), events);
    }

    static class TwoConstructors {
        final String used;

        TwoConstructors() {
            used = "empty";
        }

        @Inject
        TwoConstructors(Database database) {
            used = "database";
        }
    }

    static class Unclear {
        Unclear() {
        }

        Unclear(Database database) {
        }
    }

    @Test
    void theMarkedConstructorIsUsed() {
        try (Container container = Container.of(TwoConstructors.class, Database.class)) {
            assertEquals("database", container.get(TwoConstructors.class).used);
        }
        assertTrue(error(Unclear.class, Database.class).contains("@Inject"));
    }

    @Test
    void scansPackages() {
        try (Container container = Container.scan("shop")) {
            Map<String, List<String>> components = container.describe();
            assertTrue(components.keySet().containsAll(List.of("orderService", "clock", "currency", "smsNotifier")));
        }
        assertThrows(ContainerException.class, () -> Container.scan("does.not.exist"));
    }
}
