package actors;

import akka.actor.AbstractActor;
import akka.actor.Props;
import akka.pattern.Patterns;
import models.Video;
import services.YouTubeService;

import java.util.List;
import java.util.concurrent.CompletionStage;

public class RelatedVideosActor extends AbstractActor {

    private final YouTubeService youTubeService;

    // Props factory method
    public static Props props(YouTubeService youTubeService) {
        return Props.create(RelatedVideosActor.class, () -> new RelatedVideosActor(youTubeService));
    }

    // Constructor
    public RelatedVideosActor(YouTubeService youTubeService) {
        this.youTubeService = youTubeService;
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(FetchRelatedVideosRequest.class, this::handleFetchRelatedVideosRequest)
                .build();
    }

    @Override
    public void preStart() {
        System.out.println("RelatedVideosActor started");
    }

    @Override
    public void postStop() {
        System.out.println("RelatedVideosActor stopped");
    }

    private void handleFetchRelatedVideosRequest(FetchRelatedVideosRequest request) {
        System.out.println("Fetching related videos for tag: " + request.tag);

        CompletionStage<List<Video>> videosFuture = youTubeService.fetchRelatedVideos(request.tag)
                .thenApply(videos -> {
                    if (videos == null || videos.isEmpty()) {
                        throw new exceptions.YouTubeApiException("No related videos found for tag: " + request.tag);
                    }
                    System.out.println("Successfully fetched related videos for tag: " + request.tag);
                    return videos;
                })
                .exceptionally(throwable -> {
                    System.err.println("Error fetching related videos for tag: " + request.tag);
                    throw new exceptions.YouTubeApiException("Failed to fetch related videos for tag: " + request.tag, throwable);
                });

        // Use Patterns.pipe to send the response or failure to the sender
        Patterns.pipe(videosFuture, getContext().dispatcher()).to(getSender());
    }

    // Request message
    public static class FetchRelatedVideosRequest {
        public final String tag;

        public FetchRelatedVideosRequest(String tag) {
            this.tag = tag;
        }
    }
}
