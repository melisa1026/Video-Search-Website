package controllers;


import actors.SupervisorActor;
import actors.ChannelProfileActor;
import actors.UserActor;
import actors.WordStatsActor;
import actors.*;
import akka.actor.ActorRef;
import akka.actor.ActorSystem;
import akka.pattern.AskTimeoutException;
import akka.pattern.Patterns;
import akka.stream.Materializer;
import akka.stream.OverflowStrategy;
import models.*;

import com.typesafe.config.Config;
import play.api.libs.streams.ActorFlow;
import play.mvc.*;
import services.YouTubeService;
import views.html.index;
import views.html.channelprofile;
import play.libs.ws.WSClient;
import play.mvc.Controller;
import play.mvc.Result;


import javax.inject.Inject;
import javax.inject.Named;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import views.html.partial.related_videos;
import views.html.tag_page;


/**
 * Controller to handle YouTube channel-related requests and home page requests.
 * <p>
 * Authors: Salma, Melisa, Mahim, Saumya
 */
public class AppController extends Controller {

    private final String apiKey;
    private final WSClient ws;
    private final YouTubeService youTubeService;

    private final ActorSystem actorSystem;
    private final Materializer materializer;
    public ActorRef wordStatsActor;
    private final ActorRef supervisor;
    private final ActorRef channelProfileActor;

    /**
     * Constructor to initialize AppController with configuration, WSClient, and YouTubeService.
     *
     * @param config         Configuration object to retrieve API key.
     * @param ws             WSClient to make HTTP requests.
     * @param youTubeService Service to handle YouTube-related operations.
     * @param actorSystem    Actor system for managing actors.
     * @param materializer   Materializer for managing streams.
     * @param supervisor     Reference to the SupervisorActor.
     * @author everyone
     */
    @Inject
    public AppController(Config config, WSClient ws, YouTubeService youTubeService, ActorSystem actorSystem, Materializer materializer, @Named("supervisorActor") ActorRef supervisor) {
        this.apiKey = config.getString("youtube.api.key");
        this.ws = ws;
        this.youTubeService = youTubeService;
        this.actorSystem = actorSystem;
        this.materializer = materializer;

        this.wordStatsActor = actorSystem.actorOf(WordStatsActor.props(youTubeService), "wordStatsActor");
        this.supervisor = supervisor;
        this.channelProfileActor = actorSystem.actorOf(ChannelProfileActor.props(youTubeService), "ChannelProfileActor");
    }

    /**
     * WebSocket endpoint to manage real-time communication.
     *
     * @return WebSocket instance for communication with the client.
     * @author everyone
     */
    public WebSocket webSocket() {
        return WebSocket.Text.accept(request -> {
            String sessionId = request.session().get("sessionId").orElse(UUID.randomUUID().toString());
            System.out.println(">>> WebSocket connection established. Session ID: " + sessionId);
            return akka.stream.javadsl.Flow.fromGraph(
                    ActorFlow.actorRef(
                            out -> UserActor.props(out, youTubeService, sessionId),
                            256, // Buffer size
                            OverflowStrategy.fail(), // Overflow strategy
                            actorSystem,
                            materializer
                    )
            );
        });
    }

    /**
     * Renders the home page.
     *
     * @return Result containing the rendered home page content.
     * @author everyone
     */
    public Result index() {
        return ok(index.render());
    }

    /**
     * Searches for YouTube videos based on a search term and returns the results.
     *
     * @param searchTerm The term to search for.
     * @param request    The HTTP request.
     * @return CompletionStage of Result containing the search results.
     * @author everyone
     */
    public CompletionStage<Result> search(String searchTerm, Http.Request request) {
        return null; // Implementation omitted
    }

    /**
     * Fetches and renders the profile of a YouTube channel.
     *
     * @param channelId The ID of the YouTube channel.
     * @return CompletionStage of Result containing the rendered profile page.
     * @author Salma
     */
    public CompletionStage<Result> profile(String channelId) {
        return Patterns.ask(channelProfileActor, new ChannelProfileActor.ProfileRequest(channelId), Duration.ofSeconds(30))
                .thenApply(response -> {
                    if (response instanceof ChannelProfileActor.ProfileResponse) {
                        ChannelProfileActor.ProfileResponse profileResponse =
                                (ChannelProfileActor.ProfileResponse) response;
                        return ok(channelprofile.render(
                                profileResponse.channel,
                                profileResponse.channel.getRecentVideos()
                        ));
                    } else if (response instanceof akka.actor.Status.Failure) {
                        Throwable throwable = ((akka.actor.Status.Failure) response).cause();
                        return internalServerError("Error fetching channel profile: " + throwable.getMessage());
                    } else {
                        return internalServerError("Unexpected response type");
                    }
                });
    }

    /**
     * Fetches word statistics for a specific search term and renders the result.
     *
     * @param searchTerm The search term for which to fetch word statistics.
     * @return CompletionStage of Result containing the word statistics view content.
     * @author Saumya
     */
    public CompletionStage<Result> wordStats(String searchTerm) {
        System.out.println("Fetching word stats for term: " + searchTerm);

        return Patterns.ask(
                        wordStatsActor,
                        new WordStatsActor.WordStatsRequest(searchTerm),
                        Duration.ofSeconds(30)
                )
                .thenApply(response -> {
                    if (response instanceof WordStatsActor.WordStatsResponse) {
                        WordStatsActor.WordStatsResponse statsResponse = (WordStatsActor.WordStatsResponse) response;
                        return ok(views.html.wordstats.render(statsResponse.searchTerm, statsResponse.stats));
                    } else {
                        return internalServerError("Unexpected response type from WordStatsActor");
                    }
                })
                .exceptionally(throwable -> {
                    if (throwable instanceof AskTimeoutException) {
                        System.err.println("Timeout occurred while waiting for response from WordStatsActor");
                    } else {
                        System.err.println("Error fetching word stats: " + throwable.getMessage());
                    }
                    return internalServerError("Failed to fetch word statistics");
                });
    }

    /**
     * Fetches tags for a specific video and renders the tag page view.
     *
     * @param videoId The ID of the video for which to fetch tags.
     * @return CompletionStage of Result containing the rendered tag page view content.
     * @author Mahim
     */
    public CompletionStage<Result> tagsPage(String videoId) {
        System.out.println("Fetching tags for video ID: " + videoId);

        return Patterns.ask(
                        supervisor,
                        new SupervisorActor.CreateChild(
                                TagsActor.props(youTubeService, videoId),
                                "tagsActor-" + UUID.randomUUID()
                        ),
                        Duration.ofSeconds(10) // Timeout for actor creation
                )
                .thenCompose(response -> {
                    if (response instanceof SupervisorActor.ChildCreated) {
                        ActorRef tagsActor = ((SupervisorActor.ChildCreated) response).child;

                        return Patterns.ask(
                                tagsActor,
                                new TagsActor.VideoQuery(videoId),
                                Duration.ofSeconds(20)
                        );
                    } else {
                        return CompletableFuture.completedFuture(
                                internalServerError("Failed to create TagsActor")
                        );
                    }
                })
                .thenApply(response -> {
                    if (response instanceof Video) {
                        Video video = (Video) response;
                        return ok(tag_page.render(video));
                    } else {
                        return internalServerError("Unexpected response type from TagsActor");
                    }
                })
                .exceptionally(throwable -> {
                    if (throwable instanceof AskTimeoutException) {
                        System.err.println("Timeout occurred while waiting for TagsActor response for video ID: " + videoId);
                    } else {
                        System.err.println("Error in tagsPage method: " + throwable.getMessage());
                    }
                    return internalServerError("Failed to fetch video tags");
                });
    }

    /**
     * Fetches and renders related videos based on a tag.
     *
     * @param tag The tag to search for related videos.
     * @return CompletionStage of Result containing the related videos view content.
     * @author Salma, Mahim
     */
    public CompletionStage<Result> fetchRelatedVideos(String tag) {
        System.out.println("Fetching related videos for tag: " + tag);

        return Patterns.ask(
                        supervisor,
                        new SupervisorActor.CreateChild(
                                RelatedVideosActor.props(youTubeService),
                                "relatedVideosActor-" + UUID.randomUUID()
                        ),
                        Duration.ofSeconds(10)
                )
                .thenCompose(response -> {
                    if (response instanceof SupervisorActor.ChildCreated) {
                        ActorRef relatedVideosActor = ((SupervisorActor.ChildCreated) response).child;

                        return Patterns.ask(
                                relatedVideosActor,
                                new RelatedVideosActor.FetchRelatedVideosRequest(tag),
                                Duration.ofSeconds(20)
                        );
                    } else {
                        return CompletableFuture.completedFuture(
                                internalServerError("Failed to create RelatedVideosActor")
                        );
                    }
                })
                .thenApply(response -> {
                    if (response instanceof List) {
                        @SuppressWarnings("unchecked")
                        List<Video> videos = (List<Video>) response;
                        return ok(related_videos.render(videos));
                    } else {
                        return internalServerError("Unexpected response type from RelatedVideosActor");
                    }
                })
                .exceptionally(throwable -> {
                    if (throwable instanceof AskTimeoutException) {
                        System.err.println("Timeout occurred while waiting for RelatedVideosActor response for tag: " + tag);
                    } else {
                        System.err.println("Error in fetchRelatedVideos method: " + throwable.getMessage());
                    }
                    return internalServerError("Failed to fetch related videos");
                });
    }
}

