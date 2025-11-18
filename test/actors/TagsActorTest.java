package actors;

import akka.actor.ActorRef;
import akka.actor.ActorSystem;
import akka.testkit.javadsl.TestKit;
import models.Video;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;
import services.YouTubeService;

import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.anyString;

public class TagsActorTest {

    private static ActorSystem system;
    private static YouTubeService youTubeServiceMock;

    @BeforeClass
    public static void setup() {
        system = ActorSystem.create("TagsActorTest");
        youTubeServiceMock = Mockito.mock(YouTubeService.class);
    }

    @AfterClass
    public static void teardown() {
        TestKit.shutdownActorSystem(system);
        system = null;
    }

    @Test
    public void testFetchTags_Success() {
        new TestKit(system) {{
            // Arrange
            Video mockVideo = new Video("Title", "URL", "Channel", "ChannelURL", "Description", "ThumbnailURL");
            Mockito.when(youTubeServiceMock.fetchVideoDetailsWithTags(anyString()))
                    .thenReturn(CompletableFuture.completedFuture(mockVideo));

            ActorRef tagsActor = system.actorOf(TagsActor.props(youTubeServiceMock, "TestVideoID"));

            // Act
            tagsActor.tell(new TagsActor.VideoQuery("TestVideoID"), getRef());

            // Assert
            expectMsg(java.time.Duration.ofSeconds(5), mockVideo);
        }};
    }

    @Test
    public void testFetchTags_NoDetailsFound() {
        new TestKit(system) {{
            // Arrange
            Mockito.when(youTubeServiceMock.fetchVideoDetailsWithTags(anyString()))
                    .thenReturn(CompletableFuture.completedFuture(null));

            ActorRef tagsActor = system.actorOf(TagsActor.props(youTubeServiceMock, "EmptyVideoID"));

            // Act
            tagsActor.tell(new TagsActor.VideoQuery("EmptyVideoID"), getRef());

            // Assert
            expectMsgClass(java.time.Duration.ofSeconds(5), akka.actor.Status.Failure.class);
        }};
    }

    @Test
    public void testFetchTags_Error() {
        new TestKit(system) {{
            // Arrange
            Mockito.when(youTubeServiceMock.fetchVideoDetailsWithTags(anyString()))
                    .thenReturn(CompletableFuture.failedFuture(new RuntimeException("API Error")));

            ActorRef tagsActor = system.actorOf(TagsActor.props(youTubeServiceMock, "ErrorVideoID"));

            // Act
            tagsActor.tell(new TagsActor.VideoQuery("ErrorVideoID"), getRef());

            // Assert
            expectMsgClass(java.time.Duration.ofSeconds(5), akka.actor.Status.Failure.class);
        }};
    }

    @Test
    public void testActorLifecycle() {
        new TestKit(system) {{
            // Arrange
            ActorRef tagsActor = system.actorOf(TagsActor.props(youTubeServiceMock, "LifecycleVideoID"));

            // Act & Assert
            watch(tagsActor); // Watch the actor
            system.stop(tagsActor); // Stop the actor
            expectTerminated(java.time.Duration.ofSeconds(5), tagsActor); // Expect termination
        }};
    }
}
