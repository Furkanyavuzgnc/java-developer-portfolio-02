// 133-Lease.java
// Author: Furkan Yavuz Genç
// Description: One loan of a connection. The user gets a proxy that behaves
// like a connection, but close() returns it to the pool.

package pool;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/*
 * The interface Connection has more than 50 methods. A dynamic proxy sends all
 * of them to one method, so only the interesting ones must be written.
 *
 * Every loan gets a new proxy. A proxy that was already closed can therefore
 * never touch the connection again, even if it belongs to someone else now.
 */
final class Lease implements InvocationHandler {

    private final ConnectionPool pool;
    private final PooledConnection connection;
    private final Connection proxy;
    private final AtomicBoolean closed = new AtomicBoolean();

    // Statements that are still open must not survive the loan.
    private final Set<Statement> statements = Collections.synchronizedSet(
            Collections.newSetFromMap(new IdentityHashMap<>()));

    // Shows who borrowed the connection, for the search of leaks.
    private final Throwable origin = new Throwable("The connection was borrowed here");
    private final String threadName = Thread.currentThread().getName();
    private final long startedAt = System.nanoTime();
    private boolean reported;

    Lease(ConnectionPool pool, PooledConnection connection) {
        this.pool = pool;
        this.connection = connection;
        this.proxy = (Connection) Proxy.newProxyInstance(Lease.class.getClassLoader(),
                new Class<?>[]{Connection.class}, this);
    }

    Connection proxy() {
        return proxy;
    }

    PooledConnection connection() {
        return connection;
    }

    @Override
    public Object invoke(Object self, Method method, Object[] arguments) throws Throwable {

        switch (method.getName()) {
            case "close" -> {
                close();
                return null;
            }
            case "isClosed" -> {
                return closed.get() || connection.real().isClosed();
            }
            case "isValid" -> {
                return !closed.get() && (boolean) call(connection.real(), method, arguments);
            }
            case "toString" -> {
                return "PooledConnection[" + (closed.get() ? "closed" : connection.real()) + "]";
            }
            // Two proxies are never equal, only a proxy and itself.
            case "equals" -> {
                return self == arguments[0];
            }
            case "hashCode" -> {
                return System.identityHashCode(self);
            }
            case "unwrap" -> {
                if (((Class<?>) arguments[0]).isInstance(self)) {
                    return self;
                }
            }
            case "isWrapperFor" -> {
                if (((Class<?>) arguments[0]).isInstance(self)) {
                    return true;
                }
            }
            default -> {
            }
        }

        if (closed.get()) {
            throw new SQLException("This connection was already returned to the pool.", "08003");
        }

        Object result = call(connection.real(), method, arguments);
        return result instanceof Statement statement ? wrap(statement, method.getReturnType()) : result;
    }

    // statement.getConnection() would reveal the real connection. Closing that
    // one would break the pool, so statements need a proxy too.
    private Object wrap(Statement statement, Class<?> type) {

        statements.add(statement);
        Class<?> shown = type == PreparedStatement.class || type == CallableStatement.class ? type : Statement.class;

        return Proxy.newProxyInstance(Lease.class.getClassLoader(), new Class<?>[]{shown},
                (self, method, arguments) -> switch (method.getName()) {
                    case "getConnection" -> {
                        if (statement.isClosed()) {
                            throw new SQLException("This statement is closed.", "08003");
                        }
                        yield proxy;
                    }
                    case "close" -> {
                        statements.remove(statement);
                        yield call(statement, method, arguments);
                    }
                    case "equals" -> self == arguments[0];
                    case "hashCode" -> System.identityHashCode(self);
                    default -> call(statement, method, arguments);
                });
    }

    // Reflection packs exceptions of the database into another one.
    private static Object call(Object target, Method method, Object[] arguments) throws Throwable {
        try {
            return method.invoke(target, arguments);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    // Closing twice is allowed and must not return the connection twice.
    private void close() {

        if (!closed.compareAndSet(false, true)) {
            return;
        }

        synchronized (statements) {
            for (Statement statement : statements) {
                try {
                    statement.close();
                } catch (SQLException e) {
                    // reset() finds out if the connection still works.
                }
            }
        }

        pool.giveBack(this);
    }

    // Returns a report the first time when the limit is exceeded. Only called
    // by the thread that watches the pool.
    LeakReport checkLeak(long limitNanos) {
        long age = System.nanoTime() - startedAt;
        if (reported || age < limitNanos) {
            return null;
        }
        reported = true;
        return new LeakReport(threadName, age / 1_000_000, origin);
    }
}
