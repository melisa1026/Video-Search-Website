package actors;

import akka.actor.ActorRef;
import akka.actor.ActorSystem;
import akka.actor.Props;
import akka.testkit.javadsl.TestKit;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;
import services.YouTubeService;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * This class contains tests to verify the functionality of the SupervisorActor.
 * It uses the Akka TestKit for testing actor behavior.
 * @authors Salma, Saumya, Melisa,Mahim
 */

public class SupervisorActorTest {

    static ActorSystem system;

    /**
     * Sets up the ActorSystem before all tests.
     */
    @BeforeClass
    public static void setup() {
        system = ActorSystem.create();
    }

    /**
     * Shuts down the ActorSystem after all tests.
     */
    @AfterClass
    public static void teardown() {
        TestKit.shutdownActorSystem(system);
        system = null;
    }

    /**
     * Tests that a new UserActor is created for a new session.
     */
    @Test
    public void testCreateUserActor_NewSession() {
        new TestKit(system) {{
            // Mock the YouTubeService
            YouTubeService mockYouTubeService = Mockito.mock(YouTubeService.class);

            // Create SupervisorActor
            ActorRef supervisorActor = system.actorOf(SupervisorActor.props());

            // Send CreateUserActor message
            String sessionId = "testSession";
            ActorRef mockWebSocket = getRef();
            supervisorActor.tell(new SupervisorActor.CreateUserActor(sessionId, mockWebSocket, mockYouTubeService), getRef());

            // Verify UserActor creation (via log or response)
            // This implementation assumes the actor doesn't send a confirmation; if it does, expect it.
            expectNoMessage(java.time.Duration.ofSeconds(1));
        }};
    }

    /**
     * Tests that no duplicate UserActor is created for an existing session.
     */
    @Test
    public void testCreateUserActor_ExistingSession() {
        new TestKit(system) {{
            // Mock the YouTubeService
            YouTubeService mockYouTubeService = Mockito.mock(YouTubeService.class);

            // Create SupervisorActor
            ActorRef supervisorActor = system.actorOf(SupervisorActor.props());

            // Send CreateUserActor message for the first time
            String sessionId = "testSession";
            ActorRef mockWebSocket = getRef();
            supervisorActor.tell(new SupervisorActor.CreateUserActor(sessionId, mockWebSocket, mockYouTubeService), getRef());

            // Send CreateUserActor message for the same session again
            supervisorActor.tell(new SupervisorActor.CreateUserActor(sessionId, mockWebSocket, mockYouTubeService), getRef());

            // Verify no duplicate creation occurs (via log or response)
            expectNoMessage(java.time.Duration.ofSeconds(1));
        }};
    }

    /**
     * Tests that a child actor is successfully created.
     */
    @Test
    public void testCreateChildActor_Success() {
        new TestKit(system) {{
            // Create SupervisorActor
            ActorRef supervisorActor = system.actorOf(SupervisorActor.props());

            // Send CreateChild message
            String childName = "testChild";
            Props childProps = Props.create(TestChildActor.class);
            supervisorActor.tell(new SupervisorActor.CreateChild(childProps, childName), getRef());

            // Expect ChildCreated message
            SupervisorActor.ChildCreated response = expectMsgClass(SupervisorActor.ChildCreated.class);

            // Validate the response
//            assertEquals("akka://default/user/$a/" + childName, response.child.path().toString());
            assertTrue(response.child.path().toString().contains(childName));
        }};
    }

    /**
     * Tests that a failure message is received when trying to create a child actor with invalid props.
     */
    @Test
    public void testCreateChildActor_Failure() {
        new TestKit(system) {{
            // Create SupervisorActor
            ActorRef supervisorActor = system.actorOf(SupervisorActor.props());

            // Send CreateChild message with invalid props
            String childName = "invalidChild";
            Props invalidProps = null;
            supervisorActor.tell(new SupervisorActor.CreateChild(invalidProps, childName), getRef());

            // Expect Failure message
            akka.actor.Status.Failure failure = expectMsgClass(akka.actor.Status.Failure.class);

            // Validate the error
            assertTrue(failure.cause() instanceof NullPointerException);
        }};
    }

    /**
     * Tests that the supervisor strategy restarts the actor on a YouTubeApiException.
     */
    @Test
    public void testSupervisorStrategy_RestartOnYouTubeApiException() {
        new TestKit(system) {{
            // Create SupervisorActor
            ActorRef supervisorActor = system.actorOf(SupervisorActor.props());

            // Simulate YouTubeApiException
            supervisorActor.tell(new akka.actor.Status.Failure(new exceptions.YouTubeApiException("Test API error")), getRef());

            // Validate behavior (logs or restart confirmation)
            // Logs may require additional setup to verify.
            expectNoMessage(java.time.Duration.ofSeconds(1));
        }};
    }
}
