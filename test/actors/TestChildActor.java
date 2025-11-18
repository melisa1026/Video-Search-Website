package actors;

import akka.actor.AbstractActor;

/**
 * TestChildActor is a simple actor used for testing purposes.
 * It responds to any received message with an acknowledgment ("ack").
 */
public class TestChildActor extends AbstractActor {

    /**
     * Defines the behavior of the actor.
     * This actor responds to any message with an "ack" message.
     *
     * @return an object of type Receive that defines the actor's behavior
     */
    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .matchAny(message -> getSender().tell("ack", getSelf()))
                .build();
    }
}
