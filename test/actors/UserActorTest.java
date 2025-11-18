package actors;

import akka.actor.ActorRef;
import akka.actor.ActorSystem;
import akka.testkit.javadsl.TestKit;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.JsonNode;
import models.Query;
import models.Video;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;
import play.libs.Json;

import services.YouTubeService;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.Assert.*;

import scala.Tuple2;

import java.util.ArrayList;
import static org.mockito.Mockito.*;

/**
 * This class contains tests to verify the functionality of the UserActor.
 * It uses the Akka TestKit for testing actor behavior.
 */
public class UserActorTest {

    static ActorSystem system;
    private static YouTubeService youTubeServiceMock;

    /**
     * Sets up the ActorSystem and mocks the YouTubeService before all tests.
     */
    @BeforeClass
    public static void setup() {
        system = ActorSystem.create();
        youTubeServiceMock = Mockito.mock(YouTubeService.class);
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
     * Tests handling of a search request by the UserActor.
     * Verifies that the actor correctly processes the request and returns the expected response.
     */
    @Test
    public void testHandleValidSearchRequest() {
        new TestKit(system) {{
            // Mock response
            String searchTerm = "testQuery";
            String sessionId = "testSession";
            List<Video> mockVideos = Collections.emptyList(); // Mock empty list for simplicity
            when(youTubeServiceMock.searchVideos(searchTerm, sessionId))
                    .thenReturn(CompletableFuture.completedFuture(mockVideos));

            // Create UserActor
            ActorRef userActor = system.actorOf(UserActor.props(getRef(), youTubeServiceMock, sessionId));

            // Send search request
            ObjectNode message = Json.newObject();
            message.put("query", searchTerm);
            userActor.tell(message.toString(), getRef());

            // Expect response
            String response = expectMsgClass(String.class);

            // Parse and validate response
            ObjectNode expectedResponse = Json.newObject();
            expectedResponse.put("type", "newQuery");
            expectedResponse.put("searchTerm", searchTerm);
            expectedResponse.put("sentiment", ":-o");
            ArrayNode videos = expectedResponse.putArray("videos");
            assertEquals(expectedResponse.toString(), response);
        }};
    }

    /**
     * Tests handling of an invalid search request by the UserActor.
     * Verifies that the actor correctly processes the request and returns an error response.
     */
    @Test
    public void testHandleInvalidSearchRequest() {
        new TestKit(system) {
            {
                // Mock failure
                String searchTerm = "invalidQuery";
                String sessionId = "testSession";
                when(youTubeServiceMock.searchVideos(searchTerm, sessionId))
                        .thenReturn(CompletableFuture.failedFuture(new Exception("Invalid search")));

                // Create UserActor
                ActorRef userActor = system.actorOf(UserActor.props(getRef(), youTubeServiceMock, sessionId));

                // Send invalid request
                ObjectNode message = Json.newObject();
                message.put("query", searchTerm);
                userActor.tell(message.toString(), getRef());

                // Expect error response
                String response = expectMsgClass(String.class);

                // Parse and validate the response
                ObjectNode expectedResponse = Json.newObject();
                expectedResponse.put("type", "error");
                expectedResponse.put("message", "Search failed: Invalid search");

                assertEquals(expectedResponse.toString(), response);
            }

        };
    }

    @Test
    public void testActorInitialization() {
        // Mock WebSocket output actor
        ActorRef wsMock = mock(ActorRef.class);

        // Mock YouTubeService
        YouTubeService youTubeServiceMock = mock(YouTubeService.class);

        // Valid session ID
        String sessionId = "session1";

        // Create the actor
        final TestKit probe = new TestKit(system);
        final ActorRef userActor = system.actorOf(UserActor.props(wsMock, youTubeServiceMock, sessionId));

        // Ensure the actor initializes successfully
        system.stop(userActor);
        probe.expectNoMessage();
    }

    @Test
    public void testMockInitialization() {
        // Mock WebSocket output actor
        ActorRef wsMock = mock(ActorRef.class);

        // Mock YouTubeService
        YouTubeService youTubeServiceMock = mock(YouTubeService.class);

        assertNotNull(wsMock);
        assertNotNull(youTubeServiceMock);
    }

//    @Test
//    public void testHandleSearchRequest() {
//        // Mock WebSocket output actor
//        ActorRef wsMock = mock(ActorRef.class);
//
//        // Create the UserActor
//        final TestKit probe = new TestKit(system);
//        final ActorRef userActor = system.actorOf(
//                UserActor.props(wsMock, youTubeServiceMock, "session1"));
//
//        // Send a valid search request
//        String searchTerm = "test query";
//        ObjectNode searchRequest = Json.newObject();
//        searchRequest.put("query", searchTerm);
//
//        userActor.tell(searchRequest.toString(), probe.getRef());
//
//        // Expect no direct response to the probe (WebSocket receives the response)
//        probe.expectNoMessage();
//
//        // Verify that a new SearchActor was created
//        verify(youTubeServiceMock, never()).wordFrequencyStats(anyString()); // SearchActor should handle the service call
//
//        // Stop the actor
//        system.stop(userActor);
//    }
//
//    @Test
//    public void testSendInitialResults() {
//        System.out.println(SearchActor.InitialResults.class);
//
//        new TestKit(system) {{
//            // Create a mock WebSocket ActorRef
//            final ActorRef wsProbe = getRef();
//
//
//            // Create a UserActor
//            final ActorRef userActor = system.actorOf(UserActor.props(wsProbe, null, "test-session"));
//
//            // Mock input: Query and Videos
//            List<Video> videos = new ArrayList<>();
//            videos.add(new Video("1", "Title 1", "Description 1", "http://url1", "http://channel1", "Channel 1"));
//            videos.add(new Video("2", "Title 2", "Description 2", "http://url2", "http://channel2", "Channel 2"));
//
//            Query query = new Query("test-query", videos, "positive");
//            SearchActor.InitialResults initialResults = new SearchActor.InitialResults("test-query", videos);
//
//            // Send the InitialResults message to the UserActor
//            userActor.tell(initialResults, getRef());
//
//            // Expect a message sent to the WebSocket
//            String jsonMessage = expectMsgClass(String.class);
//
//            // Validate the JSON structure
//            JsonNode response = Json.parse(jsonMessage);
//            assertEquals("newQuery", response.get("type").asText());
//            assertEquals("test-query", response.get("searchTerm").asText());
//            assertEquals("positive", response.get("sentiment").asText());
//
//            ArrayNode videosArray = (ArrayNode) response.get("videos");
//            assertEquals(2, videosArray.size());
//
//            JsonNode video1 = videosArray.get(0);
//            assertEquals("Title 1", video1.get("title").asText());
//            assertEquals("http://url1", video1.get("url").asText());
//            assertEquals("http://channel1", video1.get("channelUrl").asText());
//            assertEquals("Channel 1", video1.get("channelTitle").asText());
//            assertEquals("Description 1", video1.get("description").asText());
//            assertEquals("1", video1.get("id").asText());
//
//            JsonNode video2 = videosArray.get(1);
//            assertEquals("Title 2", video2.get("title").asText());
//            assertEquals("http://url2", video2.get("url").asText());
//            assertEquals("http://channel2", video2.get("channelUrl").asText());
//            assertEquals("Channel 2", video2.get("channelTitle").asText());
//            assertEquals("Description 2", video2.get("description").asText());
//            assertEquals("2", video2.get("id").asText());
//        }};
//    }


    /**
     * Tests handling of duplicate search terms by the UserActor.
     * Verifies that the actor correctly processes the first request and ignores the duplicate request.
     */
    @Test
    public void testDuplicateSearchTerm() {
        new TestKit(system) {{
            // Mock response
            String searchTerm = "duplicateQuery";
            String sessionId = "testSession";
            List<Video> mockVideos = Collections.emptyList();
            when(youTubeServiceMock.searchVideos(searchTerm, sessionId))
                    .thenReturn(CompletableFuture.completedFuture(mockVideos));

            // Create UserActor
            ActorRef userActor = system.actorOf(UserActor.props(getRef(), youTubeServiceMock, sessionId));

            // Send duplicate requests
            ObjectNode message = Json.newObject();
            message.put("query", searchTerm);
            //Simulate duplicate requests
            userActor.tell(message.toString(), getRef()); // First request
            userActor.tell(message.toString(), getRef()); // Duplicate request

            // Expect response for the first request
            String firstResponse = expectMsgClass(String.class);
            assertNotNull(firstResponse);

            // No response for the duplicate request
            expectNoMessage(java.time.Duration.ofSeconds(1));
        }};
    }
}

