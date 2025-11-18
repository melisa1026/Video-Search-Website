package actors;

import akka.actor.AbstractActor;
import akka.actor.Props;
import akka.pattern.Patterns;
import com.fasterxml.jackson.databind.JsonNode;
import models.Channel;
import models.Video;
import services.YouTubeService;

import java.util.List;
import java.util.concurrent.CompletionStage;
import scala.concurrent.duration.Duration;

/**
 * Actor responsible for handling channel profile requests.
 * It interacts with the YouTubeService to fetch channel details and videos.
 */
public class ChannelProfileActor extends AbstractActor {
    private final YouTubeService youTubeService;

    /**
     * Creates Props for an actor of this type.
     *
     * @param youTubeService the YouTube service to be used by the profile actor
     * @return a Props for creating this actor
     */
    public static Props props(YouTubeService youTubeService) {
        return Props.create(ChannelProfileActor.class, youTubeService);
    }

    /**
     * Constructor for ChannelProfileActor.
     *
     * @param youTubeService the YouTube service to be used by this actor
     */
    public ChannelProfileActor(YouTubeService youTubeService) {
        this.youTubeService = youTubeService;
    }

    /**
     * Lifecycle method called when the actor is started.
     */
    @Override
    public void preStart() {
        System.out.println("ChannelProfileActor started");
    }

    /**
     * Lifecycle method called when the actor is stopped.
     */
    @Override
    public void postStop() {
        System.out.println("ChannelProfileActor stopped");
    }

    /**
     * Defines the behavior of the actor.
     *
     * @return a Receive object defining the actor's behavior
     */
    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(ProfileRequest.class, this::handleProfileRequest)
                .build();
    }

    /**
     * Handles the ProfileRequest message.
     * Fetches channel details and videos, then sends a ProfileResponse or failure message.
     *
     * @param request the profile request message
     */
    private void handleProfileRequest(ProfileRequest request) {
        System.out.println("Processing channel profile request for: " + request.channelId);

        try {
            CompletionStage<JsonNode> channelDetailsFuture = youTubeService.fetchChannelDetails(request.channelId)
                    .exceptionally(e -> {
                        System.err.println("Error fetching channel details: " + e.getMessage());
                        throw new RuntimeException("Channel not found", e);
                    });

            CompletionStage<List<Video>> recentVideosFuture = youTubeService.fetchChannelVideos(request.channelId)
                    .exceptionally(e -> {
                        System.err.println("Error fetching channel videos: " + e.getMessage());
                        throw new RuntimeException("Error fetching channel videos", e);
                    });

            CompletionStage<ProfileResponse> responseFuture = channelDetailsFuture
                    .thenCombine(recentVideosFuture, (details, videos) -> {
                        try {
                            return new ProfileResponse(youTubeService.parseChannelDetails(details, videos));
                        } catch (Exception e) {
                            System.err.println("Error parsing channel details: " + e.getMessage());
                            throw new RuntimeException("Error parsing channel details", e);
                        }
                    });

            responseFuture
                    .exceptionally(e -> {
                        Throwable cause = e.getCause() != null ? e.getCause() : e;
                        System.err.println("Error during profile processing: " + cause.getMessage());
                        getSender().tell(new akka.actor.Status.Failure(cause), getSelf());
                        return null; // Null return is required for the pipeline
                    });

            Patterns.pipe(responseFuture, getContext().dispatcher()).to(getSender());

        } catch (Exception e) {
            // Handle unexpected synchronous errors
            System.err.println("Error in handleProfileRequest: " + e.getMessage());
            getSender().tell(new akka.actor.Status.Failure(e), getSelf());
        }
    }


    // Message classes

    /**
     * Message class representing a profile request.
     */
    public static class ProfileRequest {
        public final String channelId;

        /**
         * Constructor for ProfileRequest.
         *
         * @param channelId the ID of the channel to fetch the profile for
         */
        public ProfileRequest(String channelId) {
            this.channelId = channelId;
        }
    }

    /**
     * Message class representing a profile response.
     */
    public static class ProfileResponse {
        public final Channel channel;

        /**
         * Constructor for ProfileResponse.
         *
         * @param channel the channel details
         */
        public ProfileResponse(Channel channel) {
            this.channel = channel;
        }
    }
}