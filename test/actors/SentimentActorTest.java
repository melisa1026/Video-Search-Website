package actors;

import akka.actor.ActorRef;
import akka.actor.ActorSystem;
import akka.testkit.javadsl.TestKit;
import models.Video;
import org.junit.BeforeClass;
import org.junit.AfterClass;
import org.junit.Test;
import org.mockito.Mockito;
import services.YouTubeService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

public class SentimentActorTest {

    static ActorSystem system;

    private YouTubeService youTubeServiceMock;

    @BeforeClass
    public static void setup() {
        system = ActorSystem.create();
    }

    @AfterClass
    public static void teardown() {
        TestKit.shutdownActorSystem(system);
        system = null;
    }

    @Test
    public void testSentimentActor_SendValidVideoList() throws ExecutionException, InterruptedException {

        // create a video list
        Video video1 = new Video("", "", "", "", "", "");
        Video video2 = new Video("", "", "", "", "", "");
        Video video3 = new Video("", "", "", "", "", "");
        List<Video> videos = List.of(video1, video2, video3);

        // mock the youtube service
        youTubeServiceMock = mock(YouTubeService.class);
        Mockito.lenient().when(youTubeServiceMock.getSentimentAsync(videos))
                .thenReturn( CompletableFuture.completedFuture(":-)"));


        // Initialize the test probe
        final TestKit testProbe = new TestKit(system);

        // Create the actor
        final ActorRef sentimentActor = system.actorOf(
                SentimentActor.props(youTubeServiceMock));

        // Send the message from testProbe's ref
        sentimentActor.tell(videos, testProbe.getRef());

        // Expect a Sentiment message
        SentimentActor.Sentiment sentimentAnswer = testProbe.expectMsgClass(SentimentActor.Sentiment.class);

        // Validate the response
        assertEquals(":-)", sentimentAnswer.sentiment.get());

    }


    @Test
    public void testSentimentActor_SendEmptyVideoList() throws ExecutionException, InterruptedException {

        // create empty
        List<Video> videos = new ArrayList<>();

        // mock the youtube service
        youTubeServiceMock = mock(YouTubeService.class);
        Mockito.lenient().when(youTubeServiceMock.getSentimentAsync(videos))
                .thenReturn( CompletableFuture.completedFuture(":-o"));

        // Initialize the test probe
        final TestKit testProbe = new TestKit(system);

        // Create the actor
        final ActorRef sentimentActor = system.actorOf(
                SentimentActor.props(youTubeServiceMock));

        // Send the message from testProbe's ref
        sentimentActor.tell(videos, testProbe.getRef());

        // Expect a Sentiment message
        SentimentActor.Sentiment sentimentAnswer = testProbe.expectMsgClass(SentimentActor.Sentiment.class);

        // Validate the response
        assertEquals(":-o", sentimentAnswer.sentiment.get());

    }

}