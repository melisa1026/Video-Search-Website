package actors;

import akka.actor.AbstractActor;
import akka.actor.ActorRef;
import akka.actor.Props;
import models.Query;
import models.Video;
import services.YouTubeService;

import java.util.*;
import java.util.stream.Collectors;

/**
 * SearchActor is responsible for performing YouTube searches for a specific search term,
 * managing duplicate video detection, and streaming updates periodically to the UserActor.
 * <p>
 * Authors: Salma, Melisa, Saumya, Mahim
 */
public class SearchActor extends AbstractActor {

    private final YouTubeService youTubeService;
    private final String sessionId;
    private final Set<String> existingVideoIds = new HashSet<>(); // To track duplicates
    private boolean isActive = true; // Flag to stop streaming if needed
    private final String searchTerm;
    private final ActorRef userActor;
    private static String sentiment = ":-P";
    private final ActorRef sentimentActor;
    private final ActorRef wordStatsActor; // Reference to WordStatsActor
    private List<Video> videos = new ArrayList<>();

    /**
     * Factory method to create Props for SearchActor.
     *
     * @param youTubeService The YouTube service to be used by this actor.
     * @param sessionId      The session ID for the user.
     * @param searchTerm     The search term for YouTube search.
     * @param userActor      The reference to the UserActor for communication.
     * @param wordStatsActor The reference to the WordStatsActor for word statistics.
     * @return Props for creating this actor.
     */
    public static Props props(YouTubeService youTubeService, String sessionId, String searchTerm, ActorRef userActor, ActorRef wordStatsActor) {
        System.err.println(">> SearchActor created for session: " + sessionId);
        return Props.create(SearchActor.class, () -> new SearchActor(youTubeService, sessionId, searchTerm, userActor, wordStatsActor));
    }

    /**
     * Constructor for SearchActor.
     *
     * @param youTubeService The YouTube service to be used by this actor.
     * @param sessionId      The session ID for the user.
     * @param searchTerm     The search term for YouTube search.
     * @param userActor      The reference to the UserActor for communication.
     * @param wordStatsActor The reference to the WordStatsActor for word statistics.
     */
    public SearchActor(YouTubeService youTubeService, String sessionId, String searchTerm, ActorRef userActor, ActorRef wordStatsActor) {
        // Create a sentiment actor
        this.sentimentActor = getContext().actorOf(Props.create(SentimentActor.class, youTubeService), "sentimentActor-" + searchTerm);
        this.wordStatsActor = wordStatsActor; // Initialize WordStatsActor reference

        this.youTubeService = youTubeService;
        this.sessionId = sessionId;
        this.searchTerm = searchTerm;
        this.userActor = userActor;
        System.out.println("SearchActor initialized with session ID: " + sessionId);
    }

    /**
     * Defines the behavior of the actor.
     *
     * @return A Receive object defining the actor's behavior.
     */
    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(PerformSearch.class, this::performSearch)
                .match(StopStreaming.class, msg -> {
                    System.out.println("SearchActor received StopStreaming message for session: " + sessionId);
                    isActive = false;
                })
                .match(SentimentActor.Sentiment.class, this::setSentiment)
                .build();
    }

    /**
     * Executes a YouTube search and processes the results.
     *
     * @param request The PerformSearch message containing the search term.
     */
    private void performSearch(PerformSearch request) {
        System.out.println("SearchActor performing search for term: " + searchTerm + ", session: " + sessionId);

        // Fetch initial results from the YouTube API
        youTubeService.searchVideos(searchTerm, sessionId)
                .thenAccept(fetchedVideos -> {
                    System.out.println("SearchActor fetched " + fetchedVideos.size() + " initial videos for term: " + searchTerm);

                    // Filter duplicates
                    this.videos = fetchedVideos.stream()
                            .filter(video -> existingVideoIds.add(video.getId()))
                            .collect(Collectors.toList());

                    // Notify WordStatsActor for word statistics
                    System.out.println("Notifying WordStatsActor with initial results for term: " + searchTerm);
                    wordStatsActor.tell(new WordStatsActor.UpdateStats(searchTerm, this.videos), self());

                    // Ask the sentiment actor to calculate sentiment
                    sentimentActor.tell(fetchedVideos, self());

                })
                .exceptionally(throwable -> {
                    System.err.println("SearchActor encountered error fetching initial results: " + throwable.getMessage());
                    // Notify the UserActor of the error
                    userActor.tell(new akka.actor.Status.Failure(throwable), self());
                    return null;
                });
    }

    /**
     * Completes the initial search process and starts streaming updates.
     */
    private void finishSearch() {
        System.out.println("SearchActor sending " + videos.size() + " new initial videos to UserActor for term: " + searchTerm);

        // Send initial results to UserActor
        userActor.tell(new InitialResults(searchTerm, videos), self());

        // Start streaming updates
        startStreamingUpdates();
    }

    /**
     * Initiates periodic updates to fetch and send new videos.
     */
    private void startStreamingUpdates() {
        System.out.println("SearchActor starting periodic updates for term: " + searchTerm + ", session: " + sessionId);

        context().system().scheduler().scheduleAtFixedRate(
                scala.concurrent.duration.Duration.create(0, "seconds"),
                scala.concurrent.duration.Duration.create(10, "seconds"),
                this::fetchAndStreamUpdates,
                context().dispatcher()
        );
    }

    /**
     * Fetches and streams new updates to the UserActor.
     */
    private void fetchAndStreamUpdates() {
        if (!isActive) {
            System.out.println("SearchActor stopped streaming updates for term: " + searchTerm + ", session: " + sessionId);
            return;
        }

        System.out.println("SearchActor fetching new updates for term: " + searchTerm + ", session: " + sessionId);

        youTubeService.searchVideos(searchTerm, sessionId)
                .thenAccept(fetchedVideos -> {
                    System.out.println("Fetched " + fetchedVideos.size() + " videos for term: " + searchTerm);

                    // Compare video IDs and identify new videos
                    List<Video> newVideos = fetchedVideos.stream()
                            .filter(video -> existingVideoIds.add(video.getId()))
                            .collect(Collectors.toList());

                    System.out.println("Number of new videos: " + newVideos.size());

                    // Notify WordStatsActor with the updated results
                    if (!newVideos.isEmpty()) {
                        wordStatsActor.tell(new WordStatsActor.UpdateStats(searchTerm, newVideos), self());
                        userActor.tell(new NewResults(searchTerm, newVideos), self());
                    }
                })
                .exceptionally(throwable -> {
                    System.err.println("Error while fetching updates: " + throwable.getMessage());
                    return null;
                });
    }

    /**
     * Updates the sentiment and completes the initial search process.
     *
     * @param s The sentiment received from SentimentActor.
     */
    private void setSentiment(SentimentActor.Sentiment s) {
        s.sentiment.thenAccept(sent -> {
            sentiment = sent;
            finishSearch();
        });
    }

    // Messages
    public static class PerformSearch {
        public final String searchTerm;

        public PerformSearch(String searchTerm) {
            this.searchTerm = searchTerm;
        }
    }

    public static class InitialResults {
        public final Query query;

        public InitialResults(String searchTerm, List<Video> videos) {
            this.query = new Query(searchTerm, videos, sentiment);
        }
    }

    public static class NewResults {
        public final Query query;

        public NewResults(String searchTerm, List<Video> videos) {
            this.query = new Query(searchTerm, videos, sentiment);
        }
    }

    public static class StopStreaming {
    }
}
