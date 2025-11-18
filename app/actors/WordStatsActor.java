package actors;

import akka.actor.AbstractActor;
import akka.actor.Props;
import akka.pattern.Patterns;
import models.Video;
import scala.Tuple2;
import services.YouTubeService;

import java.util.List;
import java.util.concurrent.CompletionStage;

/**
 * Actor responsible for managing word frequency statistics for YouTube video data.
 * <p>
 * This actor handles requests to compute word frequency stats based on a search term
 * and updates stats dynamically when new videos are added for a term.
 * </p>
 *
 * @author Saumya
 */
public class WordStatsActor extends AbstractActor {
    private final YouTubeService youTubeService;

    /**
     * Factory method for creating Props for WordStatsActor.
     *
     * @param youTubeService The YouTubeService used for retrieving word frequency stats.
     * @return Props for creating an instance of WordStatsActor.
     */
    public static Props props(YouTubeService youTubeService) {
        return Props.create(WordStatsActor.class, youTubeService);
    }

    /**
     * Constructor for WordStatsActor.
     *
     * @param youTubeService The YouTubeService used for retrieving word frequency stats.
     */
    public WordStatsActor(YouTubeService youTubeService) {
        this.youTubeService = youTubeService;
    }

    /**
     * Defines the behavior of the actor by specifying how it handles various types of messages.
     *
     * @return A Receive object defining the actor's behavior.
     */
    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(WordStatsRequest.class, this::handleWordStatsRequest)
                .match(UpdateStats.class, this::handleUpdateStats)
                .build();
    }

    /**
     * Callback invoked when the actor starts.
     * Logs a message indicating the actor has started.
     */
    @Override
    public void preStart() {
        System.out.println("WordStatsActor started");
    }

    /**
     * Callback invoked when the actor stops.
     * Logs a message indicating the actor has stopped.
     */
    @Override
    public void postStop() {
        System.out.println("WordStatsActor stopped");
    }

    /**
     * Handles a request to calculate word frequency stats for a given search term.
     *
     * @param request The WordStatsRequest containing the search term.
     */
    private void handleWordStatsRequest(WordStatsRequest request) {
        System.out.println("Processing word stats for term: " + request.searchTerm);

        // Fetch and calculate word frequency stats asynchronously
        CompletionStage<List<Tuple2<String, Long>>> statsFuture = youTubeService.wordFrequencyStats(request.searchTerm)
                .thenApply(stats -> {
                    if (stats == null || stats.isEmpty()) {
                        throw new exceptions.YouTubeApiException("No word frequency stats available for term: " + request.searchTerm);
                    }

                    System.out.println("Word stats calculated for term: " + request.searchTerm);
                    return stats;
                })
                .exceptionally(throwable -> {
                    System.err.println("Error calculating word stats for term: " + request.searchTerm);
                    return List.of();
                });

        // Pipe the result to the sender
        Patterns.pipe(statsFuture.thenApply(stats -> new WordStatsResponse(request.searchTerm, stats)), getContext().dispatcher())
                .to(getSender());
    }

    /**
     * Handles an update request to recalculate word stats for a given search term
     * when new video results are available.
     *
     * @param update The UpdateStats message containing the search term and new video data.
     */
    private void handleUpdateStats(UpdateStats update) {
        System.out.println("Updating stats for term: " + update.searchTerm);

        // Recalculate word stats asynchronously
        youTubeService.wordFrequencyStats(update.searchTerm)
                .thenAccept(stats -> {
                    if (stats != null && !stats.isEmpty()) {
                        System.out.println("Updated stats for term: " + update.searchTerm);
                        // Notify the sender with the updated stats
                        getSender().tell(new WordStatsResponse(update.searchTerm, stats), getSelf());
                    } else {
                        System.out.println("No updated stats available for term: " + update.searchTerm);
                    }
                })
                .exceptionally(throwable -> {
                    System.err.println("Error updating stats for term: " + update.searchTerm);
                    return null;
                });
    }

    /**
     * Message class for requesting word frequency stats for a specific search term.
     */
    public static class WordStatsRequest {
        public final String searchTerm;

        /**
         * Constructs a WordStatsRequest.
         *
         * @param searchTerm The search term for which to calculate word stats.
         */
        public WordStatsRequest(String searchTerm) {
            this.searchTerm = searchTerm;
        }
    }

    /**
     * Message class for updating word stats when new video data is available.
     */
    public static class UpdateStats {
        public final String searchTerm;
        public final List<Video> videos;

        /**
         * Constructs an UpdateStats message.
         *
         * @param searchTerm The search term for which to update stats.
         * @param videos     The list of new videos for the search term.
         */
        public UpdateStats(String searchTerm, List<Video> videos) {
            this.searchTerm = searchTerm;
            this.videos = videos;
        }
    }

    /**
     * Message class for responding with calculated word stats.
     */
    public static class WordStatsResponse {
        public final String searchTerm;
        public final List<Tuple2<String, Long>> stats;

        /**
         * Constructs a WordStatsResponse.
         *
         * @param searchTerm The search term for which stats were calculated.
         * @param stats      The list of word frequency stats (word, frequency).
         */
        public WordStatsResponse(String searchTerm, List<Tuple2<String, Long>> stats) {
            this.searchTerm = searchTerm;
            this.stats = stats;
        }
    }
}
