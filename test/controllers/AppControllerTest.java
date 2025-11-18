package controllers;

import actors.SupervisorActor;
import actors.WordStatsActor;
import akka.actor.ActorRef;
import akka.actor.ActorSystem;
import akka.stream.Materializer;
import akka.testkit.javadsl.TestKit;
import com.typesafe.config.Config;
import models.UserSearches;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.mockito.Mockito;
import play.Application;
import play.inject.guice.GuiceApplicationBuilder;
import play.mvc.Result;
import play.test.WithApplication;
import scala.Tuple2;
import services.YouTubeService;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.*;
import static play.mvc.Http.Status.OK;
import static play.test.Helpers.*;

public class AppControllerTest extends WithApplication {

    private AppController appController;
    private UserSearches userSearches;
    private YouTubeService youtubeServiceMock;
    private static ActorSystem system;
    private Materializer materializerMock;
    private ActorRef supervisorMock;
    private ActorRef wordStatsActor;

    /**
     * Sets up the test environment before all tests.
     * Initializes the ActorSystem.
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
     * Sets up the test environment before each test.
     * Initializes the AppController and mocks necessary dependencies.
     */
    @Before
    public void setUp() {
        this.userSearches = new UserSearches();
        youtubeServiceMock = mock(YouTubeService.class);
        materializerMock = mock(Materializer.class);

        // Mock dependencies
        Mockito.lenient().when(youtubeServiceMock.searchVideos(anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(new ArrayList<>()));
        Mockito.lenient().when(youtubeServiceMock.wordFrequencyStats(anyString()))
                .thenReturn(CompletableFuture.completedFuture(new ArrayList<>()));

        // Create supervisor mock actor
        supervisorMock = new TestKit(system).getRef();

        // Initialize a unique wordStatsActor
        wordStatsActor = system.actorOf(WordStatsActor.props(youtubeServiceMock), "wordStatsActor-" + UUID.randomUUID().toString());

        // Initialize the AppController
        appController = new AppController(
                mock(Config.class),
                mock(play.libs.ws.WSClient.class),
                youtubeServiceMock,
                system,
                materializerMock,
                supervisorMock
        );
        appController.wordStatsActor = wordStatsActor;
    }

    /**
     * Provides the application instance for testing.
     */
    @Override
    protected Application provideApplication() {
        return new GuiceApplicationBuilder().build();
    }

    /**
     * Tests the wordStats method for a successful response.
     */
    @Test
    public void testWordStats_Success() {
        // Test data
        String searchTerm = "Akka";
        List<Tuple2<String, Long>> mockStats = List.of(
                new Tuple2<>("Akka", 10L),
                new Tuple2<>("Streams", 5L)
        );

        // Mock service call in WordStatsActor
        Mockito.lenient().when(youtubeServiceMock.wordFrequencyStats(searchTerm))
                .thenReturn(CompletableFuture.completedFuture(mockStats));

        // Create mock response
        WordStatsActor.WordStatsResponse mockResponse = new WordStatsActor.WordStatsResponse(searchTerm, mockStats);

        // Send mock response to actor
        appController.wordStatsActor.tell(mockResponse, ActorRef.noSender());

        // Invoke wordStats method
        CompletionStage<Result> resultStage = appController.wordStats(searchTerm);

        // Verify response
        Result result = resultStage.toCompletableFuture().join();
        assertEquals(OK, result.status());

        // Assert response body
        String body = contentAsString(result);
        System.out.println("Response body: " + body);
        assertTrue(body.contains("<strong>Akka:</strong> 10"));
        assertTrue(body.contains("<strong>Streams:</strong> 5"));
    }
}