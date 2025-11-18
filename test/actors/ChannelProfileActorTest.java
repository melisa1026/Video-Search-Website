package actors;

import akka.actor.ActorRef;
import akka.actor.ActorSystem;
import akka.testkit.javadsl.TestKit;
import com.fasterxml.jackson.databind.JsonNode;
import models.Channel;
import models.Video;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;
import scala.concurrent.duration.Duration;
import services.YouTubeService;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * This class contains tests to verify the functionality of the ChannelProfileActor.
 * It uses the Akka TestKit for testing actor behavior.
 * @authors Salma, Saumya, Melisa,Mahim
 */
public class ChannelProfileActorTest {

    static ActorSystem system;
    static YouTubeService youTubeService;

    /**
     * Sets up the ActorSystem and mocks the YouTubeService before all tests.
     */
    @BeforeClass
    public static void setup() {
        system = ActorSystem.create();
        youTubeService = Mockito.mock(YouTubeService.class);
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
     * Tests handling of a profile request by the ChannelProfileActor.
     * Verifies that the actor correctly processes the request and returns the expected profile response.
     */
    @Test
    public void testHandleProfileRequest() {
        new TestKit(system) {{
            // Mock YouTubeService responses
            JsonNode mockChannelDetails = Mockito.mock(JsonNode.class);
            List<Video> mockVideos = Mockito.mock(List.class);

            // Mock service responses
            when(youTubeService.fetchChannelDetails(anyString()))
                    .thenReturn(CompletableFuture.completedFuture(mockChannelDetails));
            when(youTubeService.fetchChannelVideos(anyString()))
                    .thenReturn(CompletableFuture.completedFuture(mockVideos));
            when(youTubeService.parseChannelDetails(mockChannelDetails, mockVideos))
                    .thenReturn(new Channel("testId", "testTitle", "testDescription", "testThumbnail", "testPublishedAt", 1000, 100, 10, "testCountry", mockVideos));

            // Create the actor
            ActorRef channelProfileActor = system.actorOf(ChannelProfileActor.props(youTubeService));

            // Send ProfileRequest message
            String channelId = "testChannelId";
            channelProfileActor.tell(new ChannelProfileActor.ProfileRequest(channelId), getRef());

            // Expect ProfileResponse message
            ChannelProfileActor.ProfileResponse response = expectMsgClass(
                    java.time.Duration.ofSeconds(5),
                    ChannelProfileActor.ProfileResponse.class
            );

            // Validate the response
            assertEquals("testId", response.channel.getId());
            assertEquals("testTitle", response.channel.getTitle());
            assertEquals(1000, response.channel.getSubscriberCount());
        }};
    }

    /**
     * Tests handling of a valid channel ID by the ChannelProfileActor.
     * Verifies that the actor correctly processes the request and returns the expected profile response.
     */
    @Test
    public void testValidChannelId() {
        new TestKit(system) {{
            // Mock valid responses
            JsonNode mockChannelDetails = Mockito.mock(JsonNode.class);
            List<Video> mockVideos = Mockito.mock(List.class);

            when(youTubeService.fetchChannelDetails("validChannelId"))
                    .thenReturn(CompletableFuture.completedFuture(mockChannelDetails));
            when(youTubeService.fetchChannelVideos("validChannelId"))
                    .thenReturn(CompletableFuture.completedFuture(mockVideos));
            when(youTubeService.parseChannelDetails(mockChannelDetails, mockVideos))
                    .thenReturn(new Channel("id", "title", "description", "thumbnailUrl", "publishedAt", 1000, 100, 10, "country", mockVideos));

            // Create actor and send ProfileRequest
            ActorRef channelProfileActor = system.actorOf(ChannelProfileActor.props(youTubeService));
            channelProfileActor.tell(new ChannelProfileActor.ProfileRequest("validChannelId"), getRef());

            // Assert ProfileResponse
            ChannelProfileActor.ProfileResponse response = expectMsgClass(ChannelProfileActor.ProfileResponse.class);
            assertEquals("id", response.channel.getId());
            assertEquals("title", response.channel.getTitle());
        }};
    }

    /**
     * Tests handling of an API error by the ChannelProfileActor.
     * Verifies that the actor correctly processes the error and returns a failure message.
     */
    @Test
    public void testApiErrorHandling() {
        new TestKit(system) {{
            // Mock API error
            when(youTubeService.fetchChannelDetails("channelWithError"))
                    .thenThrow(new RuntimeException("API failure"));

            // Create actor and send ProfileRequest
            ActorRef channelProfileActor = system.actorOf(ChannelProfileActor.props(youTubeService));
            channelProfileActor.tell(new ChannelProfileActor.ProfileRequest("channelWithError"), getRef());

            // Assert Failure message
            akka.actor.Status.Failure failure = expectMsgClass(akka.actor.Status.Failure.class);
            assertTrue(failure.cause().getMessage().contains("API failure"));
        }};
    }


    /**
     * Tests handling of a non-existent channel ID by the ChannelProfileActor.
     * Verifies that the actor correctly processes the request and returns a failure message.
     */
    @Test
    public void testNonExistentChannelId() {
        new TestKit(system) {{
            // Mock failure response for non-existent channel
            when(youTubeService.fetchChannelDetails("nonExistentChannelId"))
                    .thenReturn(CompletableFuture.failedFuture(new Exception("Channel not found")));

            // Create actor and send ProfileRequest
            ActorRef channelProfileActor = system.actorOf(ChannelProfileActor.props(youTubeService));
            channelProfileActor.tell(new ChannelProfileActor.ProfileRequest("nonExistentChannelId"), getRef());

            // Assert Failure message
            akka.actor.Status.Failure failure = expectMsgClass(akka.actor.Status.Failure.class);
            assertTrue(failure.cause().getMessage().contains("Channel not found"));
        }};
    }



}