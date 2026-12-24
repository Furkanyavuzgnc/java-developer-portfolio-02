// 139-Session.java
// Author: Furkan Yavuz Genç
// Description: One unit of work. Remembers all loaded objects and writes
// only real changes.

package orm;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/*
 * Identity map: every row exists at most once as an object. Two queries that
 * find the same book return the same object, so there are no contradictions.
 *
 * Dirty checking: the values are remembered while loading. commit() compares
 * them with the current ones, so nobody has to call "save" after a change.
 */
public final class Session implements AutoCloseable {

    private record Key(Class<?> type, Long id) {
    }

    // Most databases limit the number of parameters of a statement.
    private static final int BATCH = 500;

    private final Connection connection;
    private final Consumer<String> sqlListener;

    private final Map<Key, Object> loaded = new LinkedHashMap<>();
    private final Map<Object, List<Object>> originalValues = new IdentityHashMap<>();
    private final Map<Object, Boolean> created = new IdentityHashMap<>();
    private final List<Object> toInsert = new ArrayList<>();
    private final Set<Key> removed = new LinkedHashSet<>();
    private boolean broken;

    public static Session open(String url) {
        return open(url, _ -> {
        });
    }

    // The listener receives every SQL statement, to see what happens.
    public static Session open(String url, Consumer<String> sqlListener) {
        try {
            Connection connection = DriverManager.getConnection(url);
            try (Statement statement = connection.createStatement()) {
                // SQLite does not check references without this line.
                statement.execute("pragma foreign_keys = on");
            }
            connection.setAutoCommit(false);
            return new Session(connection, sqlListener);
        } catch (SQLException e) {
            throw new OrmException("The database cannot be opened: " + e.getMessage(), e);
        }
    }

    private Session(Connection connection, Consumer<String> sqlListener) {
        this.connection = connection;
        this.sqlListener = sqlListener;
    }

    // ----- Public methods -----

    public void createTables(Class<?>... types) {
        for (Class<?> type : types) {
            execute(EntityMapping.of(type).createSql(), List.of());
        }
    }

    // The object is stored with the next commit or query.
    public void add(Object entity) {
        checkUsable();
        EntityMapping mapping = EntityMapping.of(entity.getClass());
        if (mapping.id().get(entity) != null) {
            throw new OrmException("This object already has an id. Changes of loaded objects are saved automatically.");
        }
        if (toInsert.stream().noneMatch(other -> other == entity)) {
            toInsert.add(entity);
        }
    }

    public void remove(Object entity) {
        checkUsable();
        if (toInsert.removeIf(other -> other == entity)) {
            return;
        }
        Key key = keyOf(entity);
        if (loaded.get(key) != entity) {
            throw new OrmException("This object does not belong to the session.");
        }
        removed.add(key);
    }

    // Returns null if there is no such row.
    public <T> T find(Class<T> type, long id) {
        checkUsable();
        Key key = new Key(type, id);
        if (removed.contains(key)) {
            return null;
        }
        if (!loaded.containsKey(key)) {
            load(EntityMapping.of(type), Set.of(id));
        }
        return type.cast(loaded.get(key));
    }

    public <T> Query<T> query(Class<T> type) {
        checkUsable();
        return new Query<>(this, EntityMapping.of(type), type);
    }

    public void commit() {
        flush();
        try {
            connection.commit();
            created.clear();
        } catch (SQLException e) {
            throw fail(e);
        }
    }

    // Without a commit, all changes are lost.
    @Override
    public void close() {
        try {
            if (!connection.isClosed()) {
                rollback();
                connection.close();
            }
        } catch (SQLException e) {
            throw new OrmException("The connection cannot be closed.", e);
        }
    }

    // ----- Writing -----

    // Queries need the current data, so this also happens before each query.
    void flush() {

        checkUsable();

        for (Object entity : List.copyOf(toInsert)) {
            insert(entity, new HashSet<>());
        }

        for (Map.Entry<Key, Object> entry : loaded.entrySet()) {
            if (!removed.contains(entry.getKey())) {
                update(entry.getKey(), entry.getValue());
            }
        }

        // In the reverse order of adding: books before their author
        for (Key key : List.copyOf(removed).reversed()) {
            EntityMapping mapping = EntityMapping.of(key.type());
            execute("delete from " + mapping.quotedTable() + " where " + EntityMapping.quote(mapping.id().column())
                    + " = ?", List.of(key.id()));
            originalValues.remove(loaded.remove(key));
        }

        removed.clear();
    }

    // An author must be stored before the book, because the book needs its id.
    private void insert(Object entity, Set<Object> path) {

        if (toInsert.stream().noneMatch(other -> other == entity)) {
            return;
        }

        EntityMapping mapping = EntityMapping.of(entity.getClass());

        // The identity matters here, not equals() of the entity.
        if (!path.add(new IdentityKey(entity))) {
            throw new OrmException("New objects refer to each other in a circle.");
        }

        for (FieldMapping field : mapping.fields()) {
            if (field.isReference() && field.get(entity) != null) {
                insert(field.get(entity), path);
            }
        }

        List<Object> values = new ArrayList<>();
        for (FieldMapping field : mapping.fields()) {
            if (field != mapping.id()) {
                values.add(valueOf(field, entity));
            }
        }

        sqlListener.accept(mapping.insertSql());

        try (PreparedStatement statement = connection.prepareStatement(mapping.insertSql(),
                Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, values);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                mapping.id().set(entity, keys.getLong(1));
            }
        } catch (SQLException e) {
            throw fail(e);
        }

        toInsert.removeIf(other -> other == entity);
        created.put(entity, true);
        loaded.put(keyOf(entity), entity);
        originalValues.put(entity, currentValues(mapping, entity));
    }

    private record IdentityKey(Object object) {

        @Override
        public boolean equals(Object other) {
            return other instanceof IdentityKey(var second) && second == object;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(object);
        }
    }

    // Only the changed columns are written.
    private void update(Key key, Object entity) {

        EntityMapping mapping = EntityMapping.of(key.type());
        List<Object> before = originalValues.get(entity);
        List<Object> now = currentValues(mapping, entity);

        if (before.equals(now)) {
            return;
        }
        if (!Objects.equals(mapping.id().get(entity), key.id())) {
            throw new OrmException("The id of an object must not be changed.");
        }

        List<String> columns = new ArrayList<>();
        List<Object> values = new ArrayList<>();

        for (int i = 0; i < now.size(); i++) {
            if (!Objects.equals(before.get(i), now.get(i))) {
                columns.add(EntityMapping.quote(mapping.fields().get(i).column()) + " = ?");
                values.add(now.get(i));
            }
        }

        values.add(key.id());
        execute("update " + mapping.quotedTable() + " set " + String.join(", ", columns) + " where "
                + EntityMapping.quote(mapping.id().column()) + " = ?", values);
        originalValues.put(entity, now);
    }

    private List<Object> currentValues(EntityMapping mapping, Object entity) {
        List<Object> values = new ArrayList<>();
        for (FieldMapping field : mapping.fields()) {
            values.add(valueOf(field, entity));
        }
        return values;
    }

    private Object valueOf(FieldMapping field, Object entity) {
        Object value = field.get(entity);
        Object result = field.databaseValue(value);
        if (value != null && result == null) {
            throw new OrmException(entity.getClass().getSimpleName() + "." + field.field().getName()
                    + " refers to an object that was not added to the session.");
        }
        return result;
    }

    // ----- Reading -----

    List<Object> select(EntityMapping mapping, String rest, List<Object> parameters) {

        List<Object> result = new ArrayList<>();
        // For each entity the ids of its references
        Map<Object, List<Long>> references = new IdentityHashMap<>();
        String sql = mapping.selectSql() + rest;
        sqlListener.accept(sql);

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, parameters);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    result.add(read(mapping, rows, references));
                }
            }
        } catch (SQLException e) {
            throw fail(e);
        }

        loadReferences(mapping, references);
        return result;
    }

    // If the object already exists in this session, it wins over the row.
    private Object read(EntityMapping mapping, ResultSet row, Map<Object, List<Long>> references) throws SQLException {

        Key key = new Key(mapping.type(), row.getLong(mapping.id().column()));
        Object existing = loaded.get(key);

        if (existing != null) {
            return existing;
        }

        Object entity = mapping.newInstance();
        List<Object> values = new ArrayList<>();
        List<Long> targets = new ArrayList<>();

        for (FieldMapping field : mapping.fields()) {

            Object value = row.getObject(field.column());

            if (field.isReference()) {
                Long target = value == null ? null : ((Number) value).longValue();
                targets.add(target);
                values.add(target);
                continue;
            }

            try {
                Object converted = value == null ? null : field.type().toJava().apply(value);
                field.set(entity, converted);
                values.add(field.databaseValue(converted));
            } catch (RuntimeException e) {
                throw new OrmException("The value '" + value + "' does not fit to " + field.field().getName() + ".", e);
            }
        }

        loaded.put(key, entity);
        originalValues.put(entity, values);
        references.put(entity, targets);
        return entity;
    }

    // The simple way would be one query for the author of each book. For 100
    // books that means 101 queries (the "N+1 problem"). Here the ids are
    // collected first, so all authors are loaded with one query.
    private void loadReferences(EntityMapping mapping, Map<Object, List<Long>> references) {

        List<FieldMapping> fields = mapping.fields().stream().filter(FieldMapping::isReference).toList();

        for (int i = 0; i < fields.size(); i++) {

            FieldMapping field = fields.get(i);
            int index = i;
            Class<?> type = field.field().getType();
            Set<Long> missing = references.values().stream().map(ids -> ids.get(index))
                    .filter(id -> id != null && !loaded.containsKey(new Key(type, id)))
                    .collect(Collectors.toSet());

            load(EntityMapping.of(type), missing);
            references.forEach((entity, ids) ->
                    field.set(entity, ids.get(index) == null ? null : loaded.get(new Key(type, ids.get(index)))));
        }
    }

    private void load(EntityMapping mapping, Collection<Long> ids) {
        List<Object> all = new ArrayList<>(ids);
        for (int from = 0; from < all.size(); from += BATCH) {
            List<Object> part = all.subList(from, Math.min(all.size(), from + BATCH));
            select(mapping, " where " + EntityMapping.quote(mapping.id().column()) + " in ("
                    + String.join(", ", part.stream().map(_ -> "?").toList()) + ")", part);
        }
    }

    long count(EntityMapping mapping, String rest, List<Object> parameters) {
        String sql = "select count(*) from " + mapping.quotedTable() + rest;
        sqlListener.accept(sql);
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, parameters);
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                return row.getLong(1);
            }
        } catch (SQLException e) {
            throw fail(e);
        }
    }

    // ----- Helpers -----

    private void execute(String sql, List<Object> parameters) {
        sqlListener.accept(sql);
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, parameters);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw fail(e);
        }
    }

    private static void bind(PreparedStatement statement, List<Object> parameters) throws SQLException {
        for (int i = 0; i < parameters.size(); i++) {
            statement.setObject(i + 1, parameters.get(i));
        }
    }

    private static Key keyOf(Object entity) {
        return new Key(entity.getClass(), (Long) EntityMapping.of(entity.getClass()).id().get(entity));
    }

    private void checkUsable() {
        if (broken) {
            throw new OrmException("This session cannot be used after an error. Please open a new one.");
        }
    }

    // After an error, the objects and the database do not fit together any
    // more. The only safe way is a new session.
    private OrmException fail(SQLException e) {
        try {
            rollback();
        } catch (SQLException second) {
            e.addSuppressed(second);
        }
        broken = true;
        return new OrmException("The database reports: " + e.getMessage(), e);
    }

    private void rollback() throws SQLException {
        connection.rollback();
        // These rows do not exist any more, so the objects are new again.
        created.keySet().forEach(entity -> EntityMapping.of(entity.getClass()).id().set(entity, null));
        created.clear();
    }
}
