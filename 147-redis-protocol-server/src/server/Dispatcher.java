// 147-Dispatcher.java
// Author: Furkan Yavuz Genç
// Description: Executes commands. Transactions and messages between clients
// are handled here.

package server;

import command.CommandException;
import command.Commands;
import resp.Reply;
import store.Database;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

final class Dispatcher {

    private final Commands commands;
    private final Database database;

    // Who listens to which channel?
    private final Map<String, Set<Client>> subscribers = new HashMap<>();

    // Called for clients that receive a message without asking.
    private final Consumer<Client> writer;

    Dispatcher(Database database, Commands commands, Consumer<Client> writer) {
        this.database = database;
        this.commands = commands;
        this.writer = writer;
    }

    void execute(Client client, List<String> command) {

        String name = command.getFirst().toUpperCase(Locale.ROOT);
        List<String> arguments = command.subList(1, command.size());

        try {
            switch (name) {
                case "QUIT" -> {
                    client.reply(Reply.OK);
                    client.closeLater();
                }
                case "MULTI" -> {
                    if (client.transaction != null) {
                        throw new CommandException("ERR MULTI calls can not be nested");
                    }
                    client.transaction = new ArrayList<>();
                    client.transactionFailed = false;
                    client.reply(Reply.OK);
                }
                case "EXEC" -> executeTransaction(client);
                case "DISCARD" -> {
                    if (client.transaction == null) {
                        throw new CommandException("ERR DISCARD without MULTI");
                    }
                    client.transaction = null;
                    client.reply(Reply.OK);
                }
                case "SUBSCRIBE", "UNSUBSCRIBE", "PUBLISH" -> {
                    if (client.transaction != null) {
                        client.transactionFailed = true;
                        throw new CommandException("ERR " + name + " is not possible in a transaction");
                    }
                    messages(client, name, arguments);
                }
                // The official client asks for a description of all commands.
                case "COMMAND" -> client.reply(new Reply.Array(List.of()));
                default -> executeNormal(client, command);
            }
        } catch (CommandException e) {
            client.reply(new Reply.Error(e.getMessage()));
        }
    }

    private void executeNormal(Client client, List<String> command) {
        if (client.transaction == null) {
            client.reply(commands.execute(command));
            return;
        }
        try {
            commands.check(command);
        } catch (CommandException e) {
            client.transactionFailed = true;
            throw e;
        }
        client.transaction.add(command);
        client.reply(new Reply.Simple("QUEUED"));
    }

    // There is only one thread, so nobody can see a half-finished transaction.
    private void executeTransaction(Client client) {

        List<List<String>> transaction = client.transaction;
        client.transaction = null;

        if (transaction == null) {
            throw new CommandException("ERR EXEC without MULTI");
        }
        if (client.transactionFailed) {
            throw new CommandException("EXECABORT Transaction discarded because of previous errors.");
        }

        database.changed("MULTI");
        List<Reply> replies = new ArrayList<>();
        for (List<String> command : transaction) {
            replies.add(commands.execute(command));
        }
        database.changed("EXEC");
        client.reply(new Reply.Array(replies));
    }

    // ----- Messages between clients -----

    private void messages(Client client, String name, List<String> arguments) {
        switch (name) {
            case "SUBSCRIBE" -> {
                requireArguments(!arguments.isEmpty(), name);
                for (String channel : arguments) {
                    client.channels.add(channel);
                    subscribers.computeIfAbsent(channel, _ -> new LinkedHashSet<>()).add(client);
                    confirm(client, "subscribe", channel);
                }
            }
            case "UNSUBSCRIBE" -> {
                List<String> channels = arguments.isEmpty() ? List.copyOf(client.channels) : arguments;
                for (String channel : channels) {
                    unsubscribe(client, channel);
                    confirm(client, "unsubscribe", channel);
                }
                if (channels.isEmpty()) {
                    confirm(client, "unsubscribe", null);
                }
            }
            case "PUBLISH" -> {
                requireArguments(arguments.size() == 2, name);
                Set<Client> receivers = Set.copyOf(subscribers.getOrDefault(arguments.getFirst(), Set.of()));
                for (Client receiver : receivers) {
                    receiver.reply(Reply.of(List.of("message", arguments.getFirst(), arguments.getLast())));
                    if (receiver != client) {
                        writer.accept(receiver);
                    }
                }
                client.reply(new Reply.Int(receivers.size()));
            }
            default -> throw new IllegalArgumentException(name);
        }
    }

    private static void requireArguments(boolean correct, String name) {
        if (!correct) {
            throw new CommandException("ERR wrong number of arguments for '" + name.toLowerCase(Locale.ROOT)
                    + "' command");
        }
    }

    private static void confirm(Client client, String kind, String channel) {
        client.reply(new Reply.Array(List.of(new Reply.Bulk(kind), new Reply.Bulk(channel),
                new Reply.Int(client.channels.size()))));
    }

    private void unsubscribe(Client client, String channel) {
        client.channels.remove(channel);
        Set<Client> set = subscribers.get(channel);
        if (set != null) {
            set.remove(client);
            if (set.isEmpty()) {
                subscribers.remove(channel);
            }
        }
    }

    void disconnected(Client client) {
        List.copyOf(client.channels).forEach(channel -> unsubscribe(client, channel));
    }
}
