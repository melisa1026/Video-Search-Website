package actors;

import akka.actor.*;
import exceptions.YouTubeApiException;
import scala.concurrent.duration.Duration;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import models.Query;
import models.Video;
import play.libs.Json;
import services.YouTubeService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static akka.actor.SupervisorStrategy.*;

/**
 * UserActor is responsible for handling user search requests and communicating with the WebSocket.
 * It supervises SearchActor instances to perform YouTube searches.
 * <p>
 * Authors: Salma, Melisa, Saumya, Mahim
 */
public class UserActor extends AbstractActor {

    private final ActorRef ws; // WebSocket output reference
    private final String sessionId;
    private final List<String> searchHistory = new ArrayList<>();
    private final YouTubeService youTubeService;

    /**
     * Factory method to create Props for UserActor.
     *
     * @param wsOut          the WebSocket output reference
     * @param youTubeService the YouTube service to be used by this actor
     * @param sessionId      the session ID for the user
     * @return a Props for creating this actor
     */
    public static Props props(ActorRef wsOut, YouTubeService youTubeService, String sessionId) {
        return Props.create(UserActor.class, () -> new UserActor(wsOut, youTubeService, sessionId));
    }

    /**
     * Constructor for UserActor.
     *
     * @param wsOut          the WebSocket output reference
     * @param youTubeService the YouTube service to be used by this actor
     * @param sessionId      the session ID for the user
     */
    public UserActor(ActorRef wsOut, YouTubeService youTubeService, String sessionId) {
        System.out.println("UserActor constructor called");
        this.ws = wsOut; // Log this dependency
        if (wsOut == null) {
            System.err.println("WebSocket ActorRef is null!");
            throw new IllegalArgumentException("WebSocket ActorRef cannot be null");
        }

        this.youTubeService = youTubeService; // Log this dependency
        if (youTubeService == null) {
            System.err.println("YouTubeService is null!");
            throw new IllegalArgumentException("YouTubeService cannot be null");
        }

        this.sessionId = sessionId; // Log this dependency
        if (sessionId == null || sessionId.isEmpty()) {
            System.err.println("Session ID is null or empty!");
            throw new IllegalArgumentException("Session ID cannot be null or empty");
        }

        System.out.println("UserActor created for session: " + sessionId + " with WebSocket: " + wsOut);
    }

    /**
     * Lifecycle hook called when the actor is started.
     */
    @Override
    public void preStart() {
        System.out.println("UserActor started for session: " + sessionId);
    }

    /**
     * Lifecycle hook called when the actor is stopped.
     */
    @Override
    public void postStop() {
        System.out.println("UserActor stopped for session: " + sessionId);
    }

    /**
     * Defines the custom supervision strategy for this actor.
     *
     * @return the SupervisorStrategy for this actor
     */
    @Override
    public SupervisorStrategy supervisorStrategy() {
        return new OneForOneStrategy(
                10, // Max retries
                Duration.create(1, TimeUnit.MINUTES), // Time window
                throwable -> {
                    System.err.println("SupervisorStrategy caught exception: " + throwable.getMessage());
                    if (throwable instanceof IllegalArgumentException) {
                        return stop(); // Stop actor for invalid arguments
                    } else if (throwable instanceof YouTubeApiException) {
                        return restart(); // Restart for API errors
                    } else {
                        return escalate(); // Escalate other errors
                    }
                }
        );
    }

    /**
     * Defines the behavior of the actor.
     *
     * @return a Receive object defining the actor's behavior
     */
    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(String.class, message -> {
                    System.out.println("Received message from WebSocket: " + message);
                    handleSearchRequest(message);
                })
                .match(SearchActor.InitialResults.class, this::sendInitialResults)
                .match(SearchActor.NewResults.class, this::sendNewResult)
                .match(akka.actor.Status.Failure.class, failure -> {
                    Throwable cause = failure.cause();
                    String errorMessage = (cause.getCause() != null) ? cause.getCause().getMessage() : cause.getMessage();
                    System.err.println("Error received: " + errorMessage);

                    ObjectNode errorResponse = Json.newObject();
                    errorResponse.put("type", "error");
                    errorResponse.put("message", "Search failed: " + errorMessage);
                    ws.tell(errorResponse.toString(), getSelf());
                })
                .build();
    }

    /**
     * Handles new search requests from the WebSocket.
     *
     * @param message the search request message
     */
    private void handleSearchRequest(String message) {
        try {
            // Parse the incoming JSON message
            ObjectNode json = (ObjectNode) Json.parse(message);
            String searchTerm = json.get("query").asText();

            if (!searchHistory.add(searchTerm)) {
                System.out.println("Duplicate search term: " + searchTerm);
            } else {
                System.out.println("New search term: " + searchTerm);

                // Replace invalid characters with an underscore
                String sanitizedSearchTerm = searchTerm.replaceAll("[^a-zA-Z0-9-_.*$+@=~]", "_");
                ActorRef wordStatsActor = getContext().actorOf(WordStatsActor.props(youTubeService), "wordStatsActor-" + searchTerm);

                // Check if the SearchActor already exists
                String actorName = "searchActor-" + sanitizedSearchTerm;
                if (getContext().findChild(actorName).isPresent()) {
                    System.out.println("SearchActor for term '" + searchTerm + "' already exists. Skipping creation.");
                    return;
                }

                // Create a SearchActor for this search term
                ActorRef searchActor = getContext().actorOf(
                        SearchActor.props(youTubeService, sessionId, searchTerm, getSelf(), wordStatsActor),
                        "searchActor-" + sanitizedSearchTerm
                );

                // Immediately request the latest 10 results from the SearchActor
                searchActor.tell(new SearchActor.PerformSearch(searchTerm), getSelf());
            }
        } catch (Exception e) {
            System.err.println("Failed to parse incoming message: " + message);
            e.printStackTrace();
        }
    }

    /**
     * Sends initial search results to the WebSocket.
     *
     * @param results the initial search results
     */
    private void sendInitialResults(SearchActor.InitialResults results) {
        Query query = results.query;

        // Create the JSON response
        ObjectNode response = Json.newObject();
        response.put("type", "newQuery");
        response.put("searchTerm", query.getName());

        // Add the sentiment to the response
        response.put("sentiment", query.getSentiment());

        // Add the list of videos to the response
        ArrayNode videosArray = response.putArray("videos");
        for (Video video : query.getVideos()) {
            ObjectNode videoJson = Json.newObject();
            videoJson.put("title", video.getTitle());
            videoJson.put("url", video.getVideoUrl());
            videoJson.put("channelUrl", video.getChannelUrl());
            videoJson.put("channelTitle", video.getChannelTitle());
            videoJson.put("description", video.getDescription());
            videoJson.put("id", video.getId());
            videosArray.add(videoJson);
        }

        // Send the response to the WebSocket
        ws.tell(response.toString(), getSelf());
    }

    /**
     * Sends new search results to the WebSocket.
     *
     * @param results the new search results
     */
    private void sendNewResult(SearchActor.NewResults results) {
        Query query = results.query;

        // Create the JSON response
        ObjectNode response = Json.newObject();
        response.put("type", "updatedQuery");
        response.put("searchTerm", query.getName());

        // Add the sentiment to the response
        response.put("sentiment", query.getSentiment());

        // Add the list of videos to the response
        ArrayNode videosArray = response.putArray("videos");
        for (Video video : query.getVideos()) {
            ObjectNode videoJson = Json.newObject();
            videoJson.put("title", video.getTitle());
            videoJson.put("url", video.getVideoUrl());
            videoJson.put("channelUrl", video.getChannelUrl());
            videoJson.put("channelTitle", video.getChannelTitle());
            videoJson.put("description", video.getDescription());
            videoJson.put("id", video.getId());
            videosArray.add(videoJson);
        }

        // Send the response to the WebSocket
        ws.tell(response.toString(), getSelf());
    }
}
