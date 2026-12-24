// 124-Database.java
// Author: Furkan Yavuz Genç
// Description: Creates the tables. The rules are also part of the database,
// as a last line of defense.

package booking.db;

import org.h2.jdbcx.JdbcConnectionPool;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {

    private static final String[] TABLES = {"""
            CREATE TABLE customer (
                id INT PRIMARY KEY,
                name VARCHAR(50) NOT NULL,
                balance_cents INT NOT NULL CHECK (balance_cents >= 0)
            )""", """
            CREATE TABLE seat (
                show_id INT NOT NULL,
                number INT NOT NULL,
                price_cents INT NOT NULL CHECK (price_cents > 0),
                PRIMARY KEY (show_id, number)
            )""", """
            CREATE TABLE booking (
                id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                customer_id INT NOT NULL REFERENCES customer (id),
                total_cents INT NOT NULL
            )""", """
            CREATE TABLE booked_seat (
                booking_id INT NOT NULL REFERENCES booking (id) ON DELETE CASCADE,
                show_id INT NOT NULL,
                number INT NOT NULL,
                PRIMARY KEY (show_id, number),
                FOREIGN KEY (show_id, number) REFERENCES seat (show_id, number)
            )"""};

    private Database() {
    }

    // The data lives in the memory and is lost at the end of the program.
    public static DataSource create(String name, int shows, int seats, int customers, int balance) throws SQLException {

        JdbcConnectionPool pool = JdbcConnectionPool.create("jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1", "", "");
        pool.setMaxConnections(20);

        try (Connection connection = pool.getConnection(); Statement statement = connection.createStatement()) {

            for (String table : TABLES) {
                statement.execute(table);
            }

            try (PreparedStatement insert = connection.prepareStatement("INSERT INTO seat VALUES (?, ?, ?)")) {
                for (int show = 1; show <= shows; show++) {
                    for (int number = 1; number <= seats; number++) {
                        insert.setInt(1, show);
                        insert.setInt(2, number);
                        // The first ten seats are better.
                        insert.setInt(3, number <= 10 ? 2500 : 1500);
                        insert.addBatch();
                    }
                }
                insert.executeBatch();
            }

            try (PreparedStatement insert = connection.prepareStatement("INSERT INTO customer VALUES (?, ?, ?)")) {
                for (int id = 1; id <= customers; id++) {
                    insert.setInt(1, id);
                    insert.setString(2, "Customer " + id);
                    insert.setInt(3, balance);
                    insert.addBatch();
                }
                insert.executeBatch();
            }
        }

        return pool;
    }
}
