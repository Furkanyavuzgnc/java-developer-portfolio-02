// 142-ActorContext.java
// Author: Furkan Yavuz Genç
// Description: What an actor can do besides handling messages. Only use it
// inside of the methods of the actor.

package actor;

import java.time.Duration;
import java.util.function.Supplier;

public interface ActorContext<M> {

    ActorRef<M> self();

    // Creates a child. The supplier is also used to create a new actor after a
    // failure, so it must return a new object each time.
    <C> ActorRef<C> spawn(String name, Supplier<? extends Actor<C>> factory, Supervision supervision);

    // Stops a child after its current message.
    void stop(ActorRef<?> child);

    void stopSelf();

    // Sends the message to this actor when the other one has stopped.
    void watch(ActorRef<?> other, M message);

    // Sends a message to this actor later, without blocking a thread.
    void tellLater(Duration delay, M message);
}
