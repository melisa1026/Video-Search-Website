package actors;

import akka.actor.AbstractActor;
import akka.actor.Props;
import models.Video;
import services.YouTubeService;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * SentimentActor is an actor that handles the sentiment analysis
 *
 * @author Melisa
 */
public class SentimentActor extends AbstractActor {

    private final YouTubeService youTubeService;

    /**
     * Builds the props for the Sentiment Actor
     *
     * @param youTubeService Service to handle YouTube-related operations.
     * @author Melisa
     */
    public static Props props(YouTubeService youTubeService) {
        return Props.create(SentimentActor.class, youTubeService);
    }


    /**
     * Constructor for the Sentiment Actor
     *
     * @param youTubeService Service to handle YouTube-related operations.
     * @author Melisa
     */
    public SentimentActor(YouTubeService youTubeService) {
        this.youTubeService = youTubeService;
    }


    @Override
    public void preStart() {
        System.out.println("Sentiment Actor started");
    }

    @Override
    public void postStop() {
        System.out.println("Sentiment Actor stopped");
    }

    /**
     * Receives messages for the actor and calls relavent function
     *
     * @return Receive object
     *
     * @author Melisa
     */
    @Override
    public Receive createReceive() {
        // this actor can receive a message containing a list of videos, and get the sentiment
        return receiveBuilder()
                .match(List.class, this::getSentiment)
                .build();
    }


    /**
     * Gets the sentiment for a query.
     *
     * @param videos List of videos to find the sentiment for
     * @author Melisa
     */
    public void getSentiment(List<Video> videos) {

        if(videos.size() > 0){
            CompletableFuture<String> sentiment = youTubeService.getSentimentAsync(videos);

            System.out.println("Sentiment: " + sentiment);

            // return the result to the sender
            getSender().tell(new Sentiment(sentiment), getSelf());
        }
        else
            getSender().tell(new Sentiment(CompletableFuture.completedFuture(":-o")), getSelf());
    }

    /**
     * Class that defines a sentiment message
     *
     * @author Melisa
     */
    public class Sentiment {
        public CompletableFuture<String> sentiment;
        public Sentiment(CompletableFuture<String> sentiment) { this.sentiment = sentiment; }
    }
}