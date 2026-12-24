// 143-LiveUpdates.java
// Author: Furkan Yavuz Genç
// Description: Sends changes to all open browsers with server-sent events.

package auction.web;

import auction.service.AuctionView;
import jakarta.annotation.PreDestroy;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/*
 * Every browser has a queue and a virtual thread. A slow connection therefore
 * never delays a bid or the other browsers. If its queue is full, it is closed;
 * the browser connects again and gets the current state.
 */
@Component
public class LiveUpdates {

    private static final int MAX_CLIENTS = 1_000;
    private static final int QUEUE_SIZE = 200;
    private static final int HEARTBEAT_SECONDS = 15;

    private static final class Client {

        private final SseEmitter emitter = new SseEmitter(0L);
        private final BlockingQueue<AuctionView> queue = new LinkedBlockingQueue<>(QUEUE_SIZE);
        private volatile Thread thread;

        private void close() {
            Thread current = thread;
            if (current != null) {
                current.interrupt();
            }
        }
    }

    private final Set<Client> clients = ConcurrentHashMap.newKeySet();

    // The listener is added before the current state is read. In the other
    // order, a change between both steps would be lost.
    SseEmitter connect(Supplier<List<AuctionView>> currentState) {

        if (clients.size() >= MAX_CLIENTS) {
            throw new IllegalStateException("Too many connections. Please try again later.");
        }

        Client client = new Client();
        clients.add(client);
        client.emitter.onCompletion(client::close);

        try {
            List<AuctionView> state = currentState.get();
            client.thread = Thread.ofVirtual().name("live-updates").start(() -> send(client, state));
        } catch (RuntimeException e) {
            clients.remove(client);
            throw e;
        }

        return client.emitter;
    }

    // Only called after a successful commit. Nobody sees a bid that was
    // rolled back.
    @TransactionalEventListener
    void changed(AuctionView auction) {
        for (Client client : clients) {
            if (!client.queue.offer(auction)) {
                client.close();
            }
        }
    }

    private void send(Client client, List<AuctionView> state) {
        try {
            for (AuctionView auction : state) {
                send(client.emitter, auction);
            }
            while (true) {
                AuctionView auction = client.queue.poll(HEARTBEAT_SECONDS, TimeUnit.SECONDS);
                if (auction == null) {
                    // Only this way can a broken connection be noticed.
                    client.emitter.send(SseEmitter.event().comment("still here"));
                } else {
                    send(client.emitter, auction);
                }
            }
        } catch (IOException | IllegalStateException | InterruptedException e) {
            // The browser was closed, or it is too slow.
        } finally {
            clients.remove(client);
            client.emitter.complete();
        }
    }

    private static void send(SseEmitter emitter, AuctionView auction) throws IOException {
        emitter.send(SseEmitter.event().name("auction").data(auction, MediaType.APPLICATION_JSON));
    }

    int clientCount() {
        return clients.size();
    }

    @PreDestroy
    void close() {
        clients.forEach(Client::close);
    }
}
