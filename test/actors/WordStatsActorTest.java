package actors;

import akka.actor.ActorRef;
import akka.actor.ActorSystem;
import akka.actor.Status;
import akka.testkit.javadsl.TestKit;
import exceptions.YouTubeApiException;
import models.Video;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;
import scala.Tuple2;
import services.YouTubeService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.*;

public class WordStatsActorTest {

    static ActorSystem system;

    private static YouTubeService youTubeServiceMock;

    @BeforeClass
    public static void setup() {
        system = ActorSystem.create();
        youTubeServiceMock = mock(YouTubeService.class);
    }

    @AfterClass
    public static void teardown() {
        TestKit.shutdownActorSystem(system);
        system = null;
    }

    @Test
    public void testWordStatsActor_ValidSearchTerm() {
        // Mock the response from the YouTubeService
        String searchTerm = "test";
        List<Tuple2<String, Long>> mockStats = List.of(
                new Tuple2<>("word1", 10L),
                new Tuple2<>("word2", 5L)
        );
        when(youTubeServiceMock.wordFrequencyStats(searchTerm))
                .thenReturn(CompletableFuture.completedFuture(mockStats));

        // Initialize the test probe
        final TestKit testProbe = new TestKit(system);

        // Create the actor
        final ActorRef wordStatsActor = system.actorOf(
                WordStatsActor.props(youTubeServiceMock));

        // Send a WordStatsRequest message
        wordStatsActor.tell(new WordStatsActor.WordStatsRequest(searchTerm), testProbe.getRef());

        // Expect a WordStatsResponse message
        WordStatsActor.WordStatsResponse response = testProbe.expectMsgClass(WordStatsActor.WordStatsResponse.class);

        // Validate the response
        assertEquals(searchTerm, response.searchTerm);
        assertEquals(mockStats, response.stats);

        // Verify interactions with the mock
        verify(youTubeServiceMock, times(1)).wordFrequencyStats(searchTerm);
    }

//    @Test
//    public void testWordStatsActor_NoStatsFound() {
//        // Mock the response from the YouTubeService
//        String searchTerm = "empty";
//        when(youTubeServiceMock.wordFrequencyStats(searchTerm))
//                .thenReturn(CompletableFuture.completedFuture(new ArrayList<>()));
//
//        // Initialize the test probe
//        final TestKit testProbe = new TestKit(system);
//
//        // Create the actor
//        final ActorRef wordStatsActor = system.actorOf(
//                WordStatsActor.props(youTubeServiceMock));
//
//        // Send a WordStatsRequest message
//        wordStatsActor.tell(new WordStatsActor.WordStatsRequest(searchTerm), testProbe.getRef());
//
//        // Expect a failure response
//        Status.Failure failure = testProbe.expectMsgClass(Status.Failure.class);
//
//        // Validate the failure response
//        YouTubeApiException exception = (YouTubeApiException) failure.cause();
//        assertEquals("No word frequency stats available for term: empty", exception.getMessage());
//
//        // Verify interactions with the mock
//        verify(youTubeServiceMock, times(1)).wordFrequencyStats(searchTerm);
//    }

//    @Test
//    public void testWordStatsActor_ServiceFailure() {
//        // Mock a failure in the YouTubeService
//        String searchTerm = "error";
//        when(youTubeServiceMock.wordFrequencyStats(searchTerm))
//                .thenReturn(CompletableFuture.failedFuture(
//                        new RuntimeException("Service error")));
//
//        // Initialize the test probe
//        final TestKit testProbe = new TestKit(system);
//
//        // Create the actor
//        final ActorRef wordStatsActor = system.actorOf(
//                WordStatsActor.props(youTubeServiceMock));
//
//        // Send a WordStatsRequest message
//        wordStatsActor.tell(new WordStatsActor.WordStatsRequest(searchTerm), testProbe.getRef());
//
//        // Expect a failure response
//        Status.Failure failure = testProbe.expectMsgClass(Status.Failure.class);
//
//        // Validate the failure response
//        YouTubeApiException exception = (YouTubeApiException) failure.cause();
//        assertEquals("Failed to calculate word stats for term: error", exception.getMessage());
//
//        // Verify interactions with the mock
//        verify(youTubeServiceMock, times(1)).wordFrequencyStats(searchTerm);
//    }

    @Test
    public void testHandleWordStatsRequest_ValidInput() {
        // Mock YouTubeService response
        String searchTerm = "test";
        List<Tuple2<String, Long>> mockStats = List.of(
                new Tuple2<>("word1", 10L),
                new Tuple2<>("word2", 5L)
        );
        when(youTubeServiceMock.wordFrequencyStats(searchTerm))
                .thenReturn(CompletableFuture.completedFuture(mockStats));

        // Initialize the test probe
        final TestKit testProbe = new TestKit(system);

        // Create the WordStatsActor
        final ActorRef wordStatsActor = system.actorOf(
                WordStatsActor.props(youTubeServiceMock)
        );

        // Send a WordStatsRequest
        wordStatsActor.tell(new WordStatsActor.WordStatsRequest(searchTerm), testProbe.getRef());

        // Validate response
        WordStatsActor.WordStatsResponse response = testProbe.expectMsgClass(WordStatsActor.WordStatsResponse.class);
        assertEquals(searchTerm, response.searchTerm);
        assertEquals(mockStats, response.stats);
    }

    @Test
    public void testHandleUpdateStats_EmptyStats() {
        // Mock YouTubeService response
        String searchTerm = "emptyStats";
        when(youTubeServiceMock.wordFrequencyStats(searchTerm))
                .thenReturn(CompletableFuture.completedFuture(new ArrayList<>()));

        // Mock a list of videos
        List<Video> mockVideos = List.of(
                new Video("id3", "title3", "description3", "channel3", "url3", "thumbnail3")
        );

        // Initialize the test probe
        final TestKit testProbe = new TestKit(system);

        // Create the WordStatsActor
        final ActorRef wordStatsActor = system.actorOf(
                WordStatsActor.props(youTubeServiceMock)
        );

        // Send an UpdateStats message
        wordStatsActor.tell(new WordStatsActor.UpdateStats(searchTerm, mockVideos), testProbe.getRef());

        // Ensure no WordStatsResponse is sent
        testProbe.expectNoMessage();

        // Verify interactions with the mock
        verify(youTubeServiceMock, times(1)).wordFrequencyStats(searchTerm);
    }

    @Test
    public void testHandleUpdateStats_Exceptionally() {
        // Mock YouTubeService to throw an exception
        String searchTerm = "errorScenario";
        when(youTubeServiceMock.wordFrequencyStats(searchTerm))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Service error")));

        // Mock a list of videos
        List<Video> mockVideos = List.of(
                new Video("id4", "title4", "description4", "channel4", "url4", "thumbnail4")
        );

        // Initialize the test probe
        final TestKit testProbe = new TestKit(system);

        // Create the WordStatsActor
        final ActorRef wordStatsActor = system.actorOf(
                WordStatsActor.props(youTubeServiceMock)
        );

        // Send an UpdateStats message
        wordStatsActor.tell(new WordStatsActor.UpdateStats(searchTerm, mockVideos), testProbe.getRef());

        // Ensure no WordStatsResponse is sent
        testProbe.expectNoMessage();

        // Verify interactions with the mock
        verify(youTubeServiceMock, times(1)).wordFrequencyStats(searchTerm);
    }


}
