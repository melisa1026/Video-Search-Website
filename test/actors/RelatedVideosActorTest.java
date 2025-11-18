package actors;

import akka.actor.ActorRef;
import akka.actor.ActorSystem;
import akka.testkit.javadsl.TestKit;
import models.Video;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;
import scala.concurrent.duration.FiniteDuration;
import services.YouTubeService;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.anyString;

public class RelatedVideosActorTest {

    private static ActorSystem system;
    private static YouTubeService youTubeServiceMock;

    @BeforeClass
    public static void setup() {
        system = ActorSystem.create("RelatedVideosActorTest");
        youTubeServiceMock = Mockito.mock(YouTubeService.class);
    }

    @AfterClass
    public static void teardown() {
        TestKit.shutdownActorSystem(system);
        system = null;
    }

    @Test
    public void testFetchRelatedVideos_Success() {
        new TestKit(system) {{
            // Arrange
            List<Video> mockVideos = Arrays.asList(
                    new Video("Title1", "URL1", "Channel1", "ChannelURL1", "Description1", "ThumbnailURL1"),
                    new Video("Title2", "URL2", "Channel2", "ChannelURL2", "Description2", "ThumbnailURL2")
            );
            Mockito.when(youTubeServiceMock.fetchRelatedVideos(anyString()))
                    .thenReturn(CompletableFuture.completedFuture(mockVideos));

            ActorRef relatedVideosActor = system.actorOf(RelatedVideosActor.props(youTubeServiceMock));

            // Act
            relatedVideosActor.tell(new RelatedVideosActor.FetchRelatedVideosRequest("TestTag"), getRef());

            // Assert
            expectMsg(Duration.ofSeconds(5), mockVideos);
        }};
    }

    @Test
    public void testFetchRelatedVideos_NoVideosFound() {
        new TestKit(system) {{
            // Arrange
            Mockito.when(youTubeServiceMock.fetchRelatedVideos(anyString()))
                    .thenReturn(CompletableFuture.completedFuture(Collections.emptyList()));

            ActorRef relatedVideosActor = system.actorOf(RelatedVideosActor.props(youTubeServiceMock));

            // Act
            relatedVideosActor.tell(new RelatedVideosActor.FetchRelatedVideosRequest("EmptyTag"), getRef());

            // Assert
            expectMsgClass(Duration.ofSeconds(5), akka.actor.Status.Failure.class);
        }};
    }

    @Test
    public void testFetchRelatedVideos_Error() {
        new TestKit(system) {{
            // Arrange
            Mockito.when(youTubeServiceMock.fetchRelatedVideos(anyString()))
                    .thenReturn(CompletableFuture.failedFuture(new RuntimeException("API Error")));

            ActorRef relatedVideosActor = system.actorOf(RelatedVideosActor.props(youTubeServiceMock));

            // Act
            relatedVideosActor.tell(new RelatedVideosActor.FetchRelatedVideosRequest("ErrorTag"), getRef());

            // Assert
            expectMsgClass(Duration.ofSeconds(5), akka.actor.Status.Failure.class);
        }};
    }

    @Test
    public void testActorLifecycle() {
        new TestKit(system) {{
            // Arrange
            ActorRef relatedVideosActor = system.actorOf(RelatedVideosActor.props(youTubeServiceMock));

            // Act & Assert
            watch(relatedVideosActor);
            system.stop(relatedVideosActor);
            expectTerminated(FiniteDuration.apply(5, TimeUnit.SECONDS), relatedVideosActor);
        }};
    }
}
