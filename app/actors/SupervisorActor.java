package actors;

import akka.actor.OneForOneStrategy;
import akka.actor.SupervisorStrategy;
import akka.actor.AbstractActor;
import akka.actor.ActorRef;
import akka.actor.Props;
import scala.concurrent.duration.Duration;
import services.YouTubeService;

import java.util.HashMap;
import java.util.Map;

import static akka.actor.SupervisorStrategy.*;

public class SupervisorActor extends AbstractActor {

    private final Map<String, ActorRef> userActors = new HashMap<>();

    public static Props props() {
        return Props.create(SupervisorActor.class, SupervisorActor::new);
    }

    @Override
    public void preStart() {
        System.out.println("SupervisorActor started.");
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
//                .match(CreateUserActor.class, message -> {
//                    System.out.println("Supervisor received request to create UserActor for session: " + message.sessionId);
//                    handleCreateUserActor(message);
//                })
                .match(CreateChild.class, this::onCreateChild)
                .build();
    }

//    private void handleCreateUserActor(CreateUserActor message) {
//        String sessionId = message.sessionId;
//        ActorRef ws = message.ws;
//
//        if (userActors.containsKey(sessionId)) {
//            System.out.println("UserActor already exists for session: " + sessionId);
//        } else {
//            ActorRef userActor = getContext().actorOf(
//                    UserActor.props(ws, message.youTubeService, sessionId),
//                    "user-actor-" + sessionId
//            );
//            userActors.put(sessionId, userActor);
//            System.out.println("Created and linked UserActor to WebSocket for session: " + sessionId);
//        }
//    }

    private void onCreateChild(CreateChild message) {
        try {
            ActorRef child = getContext().actorOf(message.props, message.name);
            System.out.println("Child actor created: " + child.path());
            getSender().tell(new ChildCreated(child), getSelf());
        } catch (Exception e) {
            System.err.println("Failed to create child actor: " + message.name);
            getSender().tell(new akka.actor.Status.Failure(e), getSelf());
        }
    }

    // Supervision strategy for child actors
    @Override
    public SupervisorStrategy supervisorStrategy() {
        return new OneForOneStrategy(
                10, // Max retries
                Duration.create("1 minute"), // Within 1 minute
                throwable -> {
                    if (throwable instanceof exceptions.YouTubeApiException) {
                        System.err.println("Restarting WordStatsActor due to YouTube API error: " + throwable.getMessage());
                        return restart();
                    } else if (throwable instanceof IllegalArgumentException) {
                        System.err.println("Stopping WordStatsActor due to invalid arguments: " + throwable.getMessage());
                        return stop();
                    } else {
                        System.err.println("Escalating unknown error in WordStatsActor: " + throwable.getMessage());
                        return escalate();
                    }
                }
        );
    }

    // Message classes
    public static class CreateUserActor {
        public final String sessionId;
        public final ActorRef ws;
        public final YouTubeService youTubeService;

        public CreateUserActor(String sessionId, ActorRef ws, YouTubeService youTubeService) {
            this.sessionId = sessionId;
            this.ws = ws;
            this.youTubeService = youTubeService;
        }
    }

    public static class CreateChild {
        public final Props props;
        public final String name;

        public CreateChild(Props props, String name) {
            this.props = props;
            this.name = name;
        }
    }

    public static class ChildCreated {
        public final ActorRef child;

        public ChildCreated(ActorRef child) {
            this.child = child;
        }
    }
}
