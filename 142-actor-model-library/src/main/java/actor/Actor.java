// 142-Actor.java
// Author: Furkan Yavuz Genç
// Description: An object with a mailbox. It handles one message after
// another.

package actor;

/*
 * Only one thread at a time works for an actor. Its fields need no locks, and
 * nobody else can reach them: other actors can only send messages.
 */
@FunctionalInterface
public interface Actor<M> {

    void receive(M message, ActorContext<M> context) throws Exception;

    // Called before the first message, also after a restart.
    default void started(ActorContext<M> context) throws Exception {
    }

    // Called after the last message, also before a restart.
    default void stopped() throws Exception {
    }
}
