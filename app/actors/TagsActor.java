package actors;

import akka.actor.AbstractActor;
import akka.actor.Props;
import akka.pattern.Patterns;
import models.Video;
import services.YouTubeService;

import java.util.concurrent.CompletionStage;

public class TagsActor extends AbstractActor {

    private final YouTubeService youTubeService;
    private final String videoId;

    // Props factory method
    public static Props props(YouTubeService youTubeService, String videoId) {
        return Props.create(TagsActor.class, () -> new TagsActor(youTubeService, videoId));
    }

    // Constructor
    public TagsActor(YouTubeService youTubeService, String videoId) {
        this.youTubeService = youTubeService;
        this.videoId = videoId;
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(VideoQuery.class, this::handleTagsRequest)
                .build();
    }

    @Override
    public void preStart() {
        System.out.println("TagsActor started for video ID: " + videoId);
    }

    @Override
    public void postStop() {
        System.out.println("TagsActor stopped for video ID: " + videoId);
    }

    // Handle VideoQuery request
    private void handleTagsRequest(VideoQuery request) {
        System.out.println("Processing tags for video ID: " + request.videoId);

        CompletionStage<Video> tagsFuture = youTubeService.fetchVideoDetailsWithTags(request.videoId)
                .thenApply(video -> {
                    if (video == null) {
                        throw new exceptions.YouTubeApiException("No video details found for ID: " + request.videoId);
                    }
                    System.out.println("Successfully fetched video details for ID: " + request.videoId);
                    return video;
                })
                .exceptionally(throwable -> {
                    System.err.println("Error occurred while fetching video details for ID: " + request.videoId);
                    throw new exceptions.YouTubeApiException("Failed to fetch video details for ID: " + request.videoId, throwable);
                });

        // Use Patterns.pipe to send the response or propagate the failure
        Patterns.pipe(tagsFuture, getContext().dispatcher()).to(getSender());
    }

    // Request message
    public static class VideoQuery {
        public final String videoId;

        public VideoQuery(String videoId) {
            this.videoId = videoId;
        }
    }
}
