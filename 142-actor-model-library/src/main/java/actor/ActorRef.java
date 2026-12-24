// 142-ActorRef.java
// Author: Furkan Yavuz Genç
// Description: The address of an actor. This is all that other actors know.

package actor;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

public interface ActorRef<M> {

    // Never waits. The message is handled some time later.
    void tell(M message);

    // The complete name, for example /user/counter/worker-1
    String path();

    /*
     * For code outside of actors that needs an answer. The message contains an
     * address for the answer:
     *
     *   counter.ask(replyTo -> new GetCount(replyTo), Duration.ofSeconds(1))
     */
    default <R> CompletableFuture<R> ask(Function<ActorRef<R>, M> message, Duration timeout) {

        CompletableFuture<R> answer = new CompletableFuture<>();

        tell(message.apply(new ActorRef<>() {

            @Override
            public void tell(R result) {
                answer.complete(result);
            }

            @Override
            public String path() {
                return "/ask" + ActorRef.this.path();
            }
        }));

        return answer.orTimeout(timeout.toNanos(), TimeUnit.NANOSECONDS);
    }
}
