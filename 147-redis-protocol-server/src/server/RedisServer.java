// 147-RedisServer.java
// Author: Furkan Yavuz Genç
// Description: The event loop: one thread serves all connections.

package server;

import command.Commands;
import resp.ProtocolException;
import resp.Reply;
import store.AppendLog;
import store.Database;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.StandardSocketOptions;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.file.Path;
import java.util.List;

/*
 * A Selector watches all connections and reports those that have data. A single
 * thread handles them one after another. This is fast, because every command
 * only needs some microseconds, and no locks are necessary.
 */
public final class RedisServer implements AutoCloseable {

    private static final int TICK_MILLIS = 100;
    private static final int SYNC_MILLIS = 1_000;

    private final Selector selector;
    private final ServerSocketChannel server;
    private final Database database = new Database(System::currentTimeMillis);
    private final AppendLog log;
    private final Dispatcher dispatcher;
    private final ByteBuffer buffer = ByteBuffer.allocateDirect(64 * 1024);
    private final int loadedCommands;

    private volatile boolean running = true;
    private Thread thread;

    public RedisServer(int port, Path file) throws IOException {

        Commands commands = new Commands(database);
        dispatcher = new Dispatcher(database, commands, this::write);
        server = ServerSocketChannel.open();

        try {
            // The port first: a second server must not touch the file.
            server.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), port));
            log = new AppendLog(file);
            loadedCommands = load(commands);
            selector = Selector.open();
        } catch (IOException | RuntimeException e) {
            server.close();
            throw e;
        }

        server.configureBlocking(false);
        server.register(selector, SelectionKey.OP_ACCEPT);
        database.setLog(log::add);
    }

    private int load(Commands commands) throws IOException {

        database.setLoading(true);
        int count = log.load(command -> {
            if (commands.execute(command) instanceof Reply.Error(var text)) {
                throw new IllegalStateException("The log contains a wrong command: " + text);
            }
        });
        database.setLoading(false);

        int[] necessary = new int[1];
        database.snapshot(_ -> necessary[0]++);
        if (count > 2 * necessary[0] + 1_000) {
            log.rewrite(database);
        }

        return count;
    }

    public int port() {
        return server.socket().getLocalPort();
    }

    public int loadedCommands() {
        return loadedCommands;
    }

    public void start() {
        thread = Thread.ofPlatform().name("redis").start(this::run);
    }

    private void run() {

        long lastSync = System.nanoTime();

        try {
            while (running) {
                selector.select(this::handle, TICK_MILLIS);
                database.removeExpired(1_000);
                log.flush();
                if (System.nanoTime() - lastSync > SYNC_MILLIS * 1_000_000L) {
                    log.sync();
                    lastSync = System.nanoTime();
                }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("The server stops because of an error: " + e);
        } finally {
            shutDown();
        }
    }

    private void handle(SelectionKey key) {
        if (key.isValid() && key.isAcceptable()) {
            accept();
            return;
        }
        Client client = (Client) key.attachment();
        if (key.isValid() && key.isReadable()) {
            read(client);
        }
        if (key.isValid() && key.isWritable()) {
            write(client);
        }
    }

    private void accept() {
        try {
            SocketChannel channel = server.accept();
            if (channel != null) {
                channel.configureBlocking(false);
                // Small answers should not wait for more data.
                channel.setOption(StandardSocketOptions.TCP_NODELAY, true);
                SelectionKey key = channel.register(selector, SelectionKey.OP_READ);
                key.attach(new Client(channel, key));
            }
        } catch (IOException e) {
            // This client is already gone.
        }
    }

    private void read(Client client) {

        try {
            if (!client.read(buffer)) {
                disconnect(client);
                return;
            }
            // A client can send many commands without waiting (pipelining).
            // All answers are sent together.
            List<String> command;
            while (!client.isClosing() && (command = client.reader.next()) != null) {
                if (!command.isEmpty()) {
                    dispatcher.execute(client, command);
                }
            }
        } catch (ProtocolException e) {
            client.reply(new Reply.Error("ERR Protocol error: " + e.getMessage()));
            client.closeLater();
        } catch (IOException e) {
            disconnect(client);
            return;
        }

        // First store the changes, then say "OK".
        log.flush();
        write(client);
    }

    private void write(Client client) {
        try {
            client.write();
            if (!client.isOpen()) {
                dispatcher.disconnected(client);
            }
        } catch (IOException e) {
            disconnect(client);
        }
    }

    private void disconnect(Client client) {
        dispatcher.disconnected(client);
        client.close();
    }

    private void shutDown() {
        try (server; selector; log) {
            for (SelectionKey key : selector.keys()) {
                if (key.attachment() instanceof Client client) {
                    client.close();
                }
            }
        } catch (IOException e) {
            System.err.println("Error while stopping: " + e.getMessage());
        }
    }

    @Override
    public void close() {
        running = false;
        selector.wakeup();
        try {
            thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
