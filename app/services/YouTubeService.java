package services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.typesafe.config.Config;
import models.*;
import play.libs.ws.WSClient;
import play.libs.ws.WSRequest;
import scala.Tuple2;

import javax.inject.Inject;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Service class for interacting with the YouTube API.
 * This class provides methods to search for videos, fetch channel details, generate word frequency statistics, and handle caching.
 *
 * @author Saumya, Salma, Melisa, Mahim
 */
public class YouTubeService {

    private final String apiKey;
    private final WSClient ws;
    private final Map<String, CacheEntry<List<Video>>> searchCache = new ConcurrentHashMap<>();
    private final Map<String, CacheEntry<List<Tuple2<String, Long>>>> frequencyCache = new ConcurrentHashMap<>();
    private final Duration cacheDuration = Duration.ofMinutes(10); // Adjust cache duration as needed
    private UserSearches userSearches;
    private List<Query> sessionSearches = new ArrayList<>();

    /**
     * Retrieves the list of session searches.
     *
     * @return the list of session searches
     * @author Melisa
     */
    public List<Query> getSessionSearches() { return sessionSearches; }

    /**
     * Retrieves the frequency cache.
     *
     * @return the frequency cache
     * @author Saumya, Melisa, Mahim, Salma
     */
    public Map<String, CacheEntry<List<Tuple2<String, Long>>>> getFrequencyCache() {
        return frequencyCache;
    }

    /**
     * Inner class representing a cache entry.
     *
     * @param <T> the type of data stored in the cache entry
     * @author Saumya, Melisa, Mahim, Salma
     */
    static class CacheEntry<T> {
        private final T data;
        private final Instant expirationTime;

        /**
         * Constructs a new CacheEntry with the specified data and duration.
         *
         * @param data the data to store in the cache entry
         * @param duration the duration for which the cache entry is valid
         * @author Saumya, Melisa, Mahim, Salma
         */
        public CacheEntry(T data, Duration duration) {
            this.data = data;
            this.expirationTime = Instant.now().plus(duration);
        }

        /**
         * Checks if the cache entry is expired.
         *
         * @return true if the cache entry is expired, false otherwise
         * @author Saumya, Melisa, Mahim, Salma
         */
        public boolean isExpired() {
            return Instant.now().isAfter(expirationTime);
        }

        /**
         * Retrieves the data stored in the cache entry.
         *
         * @return the data stored in the cache entry
         * @author Saumya, Melisa, Mahim, Salma
         */
        public T getData() {
            return data;
        }
    }

    /**
     * Constructs a new YouTubeService with the specified configuration and WSClient.
     *
     * @param config the configuration object containing the YouTube API key
     * @param ws the WSClient for making HTTP requests
     * @author Saumya, Melisa, Mahim, Salma
     */
    @Inject
    public YouTubeService(Config config, WSClient ws) {
        this.apiKey = config.getString("youtube.api.key");
        this.ws = ws;
        userSearches = new UserSearches();

    }


    /**
     * Retrieves the search cache.
     *
     * @return the search cache
     */
    public Map<String, CacheEntry<List<Video>>> getSearchCache() {
        return searchCache;
    }

    /**
     * Retrieves the user searches.
     *
     * @return the user searches
     */
    public UserSearches getUserSearches() {
        return userSearches;
    }

    /**
     * Checks the cache for a given key and returns the cached data if available and not expired.
     *
     * @param key the key to check in the cache
     * @param cache the cache to check
     * @param <T> the type of data stored in the cache
     * @return a CompletableFuture containing the cached data, or null if not found or expired
     */
    <T> CompletableFuture<T> checkCache(String key, Map<String, CacheEntry<T>> cache) {
        CacheEntry<T> cacheEntry = cache.get(key);
        if (cacheEntry != null && !cacheEntry.isExpired()) {
            return CompletableFuture.completedFuture(cacheEntry.getData());
        }
        return null;
    }


    /**
     * Searches for videos based on a search term and returns a list of Video objects.
     *
     * @param searchTerm the term to search on YouTube
     * @param sessionId the session ID to include as a custom header
//     * @param queryList the list of queries
     * @return a CompletionStage of List of Video objects
     */
    public CompletionStage<List<Video>> searchVideos(String searchTerm, String sessionId) {

        // Proceed with API call if cache is empty or expired
        String url = "https://www.googleapis.com/youtube/v3/search";

        ZonedDateTime oneHourAgo = ZonedDateTime.now(ZoneOffset.UTC).minusHours(1);
        String publishedAfter = oneHourAgo.format(DateTimeFormatter.ISO_INSTANT);

        System.out.println("=========pub after=========: " + publishedAfter);

        WSRequest request = ws.url(url)
                .addQueryParameter("part", "snippet")
                .addQueryParameter("q", searchTerm)
                .addQueryParameter("type", "video")
                .addQueryParameter("order", "date") // Sort by most recent
                .addQueryParameter("publishedAfter-after", publishedAfter) // Sort by most recent
                .addQueryParameter("key", apiKey)
                .addQueryParameter("maxResults", "10")
                .addHeader("Session-ID", sessionId);


        return request.get().thenApply(response -> {
            if (response.getStatus() != 200) {
                System.err.println("Failed to fetch data from YouTube API: " + response.getStatusText());
                return Collections.emptyList();
            }
            List<Video> videos = parseSearchResponse(response.asJson());
            searchCache.put(searchTerm, new CacheEntry<>(videos, cacheDuration));

            // add the new query to user searches
//            Query newQuery = new Query(searchTerm, videos, getSentiment(videos));
//            userSearches.addQuery(newQuery);

            return videos;
        });
    }


    /**
     * Gets a list of all the user queries and their videos.
     *
     * @param queryList list of the user's recent string queries.
     * @return list of the queries and videos the user obtained.
     * @author Melisa
     */
    public List<Query> getAllQueries(List<String> queryList) {
        List<Query> sessionSearches = new ArrayList<>();
        for (String query : queryList) {
            if (userSearches.getQuery(query) != null) {
                sessionSearches.add(userSearches.getQuery(query));
            }
        }
        return sessionSearches;
    }

    /**
     * Parses a search response to extract video details.
     *
     * @param json JsonNode containing search response.
     * @return List of Video objects.
     */
    public List<Video> parseSearchResponse(JsonNode json) {
        ArrayNode items = (ArrayNode) json.get("items");
        return StreamSupport.stream(items.spliterator(), false)
                .map(item -> {
                    String title = item.at("/snippet/title").asText();
                    String videoId = item.at("/id/videoId").asText();
                    String videoUrl = "https://www.youtube.com/watch?v=" + videoId;
                    String channelTitle = item.at("/snippet/channelTitle").asText();
                    String channelId = item.at("/snippet/channelId").asText();
                    String channelUrl = "http://localhost:9000/channel/" + channelId;
                    String description = item.at("/snippet/description").asText();
                    String thumbnailUrl = item.at("/snippet/thumbnails/high/url").asText();
                    return new Video(title, videoUrl, channelTitle, channelUrl, description, thumbnailUrl);
                })
                .collect(Collectors.toList());
    }

    /**
     * Generates word frequency statistics for video titles and descriptions.
     *
     * @param searchTerm The term to search on YouTube.
     * @return A CompletionStage of List of Tuple2 containing word and its frequency.
     */
    public CompletionStage<List<Tuple2<String, Long>>> wordFrequencyStats(String searchTerm) {

        String url = "https://www.googleapis.com/youtube/v3/search";
        WSRequest request = ws.url(url)
                .addQueryParameter("part", "snippet")
                .addQueryParameter("q", searchTerm)
                .addQueryParameter("type", "video")
                .addQueryParameter("key", apiKey)
                .addQueryParameter("maxResults", "20");

        return request.get().thenApply(response -> {
            List<Tuple2<String, Long>> wordFrequency = calculateWordFrequency(response.asJson());
            return wordFrequency;
        });
    }



    /**
     * Calculates word frequency from a JSON response.
     *
     * @param json JsonNode containing search response
     * @return List of Tuple2 containing word and its frequency
     */
    public List<Tuple2<String, Long>> calculateWordFrequency(JsonNode json) {
        ArrayNode items = (ArrayNode) json.get("items");

        Map<String, Long> wordFrequency = StreamSupport.stream(items.spliterator(), false)
                .flatMap(item -> {
                    String title = item.at("/snippet/title").asText();
                    String description = item.at("/snippet/description").asText();
                    String combinedText = title + " " + description;
                    return Arrays.stream(combinedText.toLowerCase().split("\\W+"));
                })
                .filter(word -> !word.isEmpty())
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        return wordFrequency.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(entry -> new Tuple2<>(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
    }

    /**
     * Fetches tags for a list of videos.
     *
     * @param videos List of Video objects to fetch tags for.
     * @return CompletionStage of List of Video objects with tags populated.
     */
    public CompletionStage<List<Video>> fetchTagsForVideos(List<Video> videos) {
        // Collect video IDs from video URLs
        String videoIds = videos.stream()
                .map(Video::getVideoUrl)
                .map(url -> {
                    int index = url.indexOf("v=");
                    if (index != -1) {
                        return url.substring(index + 2);
                    }
                    return "";
                })
                .filter(id -> !id.isEmpty())
                .collect(Collectors.joining(","));

        return ws.url("https://www.googleapis.com/youtube/v3/videos")
                .addQueryParameter("part", "snippet")
                .addQueryParameter("id", videoIds)
                .addQueryParameter("key", apiKey)
                .get()
                .thenApply(response -> {
                    JsonNode items = response.asJson().get("items");
                    for (int i = 0; i < items.size(); i++) {
                        JsonNode item = items.get(i);
                        List<String> tags = StreamSupport.stream(item.at("/snippet/tags").spliterator(), false)
                                .map(JsonNode::asText)
                                .collect(Collectors.toList());
                        videos.get(i).setTags(tags); // Assuming Video has a setTags method
                    }
                    return videos;
                });
    }

    /**
     * Fetches details of a YouTube channel.
     *
     * @param channelId The ID of the YouTube channel.
     * @return CompletionStage of JsonNode containing channel details.
     */
    public CompletionStage<JsonNode> fetchChannelDetails(String channelId) {
        return ws.url("https://www.googleapis.com/youtube/v3/channels")
                .addQueryParameter("part", "snippet,statistics,brandingSettings")
                .addQueryParameter("id", channelId)
                .addQueryParameter("key", apiKey)
                .get()
                .thenApply(response -> response.asJson().get("items").get(0));
    }

    /**
     * Fetches recent videos of a YouTube channel.
     *
     * @param channelId The ID of the YouTube channel.
     * @return CompletionStage of List of Video objects.
     */
    public CompletionStage<List<Video>> fetchChannelVideos(String channelId) {
        return ws.url("https://www.googleapis.com/youtube/v3/search")
                .addQueryParameter("part", "snippet")
                .addQueryParameter("channelId", channelId)
                .addQueryParameter("order", "date")
                .addQueryParameter("maxResults", "10")
                .addQueryParameter("type", "video")
                .addQueryParameter("key", apiKey)
                .get()
                .thenApply(response -> parseSearchResponse(response.asJson()));
    }

    /**
     * Parses channel details and creates a Channel object.
     *
     * @param details JsonNode containing channel details.
     * @param videos  List of Video objects.
     * @return Channel object.
     * @author Salma
     */
    public Channel parseChannelDetails(JsonNode details, List<Video> videos) {
        return new Channel(
                details.at("/id").asText(),
                details.at("/snippet/title").asText(),
                details.at("/snippet/description").asText(),
                details.at("/snippet/thumbnails/high/url").asText(),
                "https://www.youtube.com/channel/" + details.at("/id").asText(),
                details.at("/statistics/subscriberCount").asLong(),
                details.at("/statistics/videoCount").asLong(),
                details.at("/statistics/viewCount").asLong(),
                details.at("/snippet/country").asText(),
                videos
        );
    }

    /**
     * Fetches related videos based on a tag.
     *
     * @param tag the tag to search for related videos
     * @return CompletionStage of List of Video objects
     * @author Saumya
     */
    public CompletionStage<List<Video>> fetchRelatedVideos(String tag) {
        String url = "https://www.googleapis.com/youtube/v3/search";
        WSRequest request = ws.url(url)
                .addQueryParameter("part", "snippet")
                .addQueryParameter("q", tag)  // Use the tag as the search query
                .addQueryParameter("type", "video")
                .addQueryParameter("maxResults", "10") // Limit to 10 videos
                .addQueryParameter("key", apiKey);

        return request.get().thenApply(response -> {
            if (response.getStatus() != 200) {
                System.err.println("Failed to fetch related videos: " + response.getStatusText());
                return Collections.emptyList();
            }

            JsonNode items = response.asJson().get("items");
            List<Video> videos = StreamSupport.stream(items.spliterator(), false)
                    .map(item -> {
                        String videoId = item.at("/id/videoId").asText();
                        String title = item.at("/snippet/title").asText();
                        String videoUrl = "https://www.youtube.com/watch?v=" + videoId;
                        String channelTitle = item.at("/snippet/channelTitle").asText();
                        String channelId = item.at("/snippet/channelId").asText();
                        String channelUrl = "https://www.youtube.com/channel/" + channelId;
                        String description = item.at("/snippet/description").asText();
                        String thumbnailUrl = item.at("/snippet/thumbnails/high/url").asText();

                        return new Video(title, videoUrl, channelTitle, channelUrl, description, thumbnailUrl);
                    })
                    .collect(Collectors.toList());

            return videos;
        });
    }

    /**
     * Fetches video details and tags based on video ID.
     *
     * @param videoId The ID of the YouTube video.
     * @return CompletionStage of Video object with details and tags populated.
     */
    public CompletionStage<Video> fetchVideoDetailsWithTags(String videoId) {
        return ws.url("https://www.googleapis.com/youtube/v3/videos")
                .addQueryParameter("part", "snippet")
                .addQueryParameter("id", videoId)
                .addQueryParameter("key", apiKey)
                .get()
                .thenApply(response -> {
                    JsonNode items = response.asJson().get("items");
                    if (items != null && items.size() > 0) {
                        JsonNode item = items.get(0);
                        String title = item.at("/snippet/title").asText();
                        String videoUrl = "https://www.youtube.com/watch?v=" + videoId;
                        String channelTitle = item.at("/snippet/channelTitle").asText();
                        String channelUrl = "https://www.youtube.com/channel/" + item.at("/snippet/channelId").asText();
                        String description = item.at("/snippet/description").asText();
                        String thumbnailUrl = item.at("/snippet/thumbnails/high/url").asText();

                        // Extract tags
                        List<String> tags = StreamSupport.stream(item.at("/snippet/tags").spliterator(), false)
                                .map(JsonNode::asText)
                                .collect(Collectors.toList());

                        // Create Video object with tags
                        return new Video(title, videoUrl, channelTitle, channelUrl, description, thumbnailUrl, tags);
                    } else {
                        return null; // No video found
                    }
                });
    }

    /**
     * Get the sentiment overall sentiment of a stream of videos.
     *
     * @param videos list of videos.
     * @return Sentiment of the overall videos.
     * @author Melisa
     */
    public String getSentiment(List<Video> videos) {
            // get the sentiment of each video
            Stream<String> sentiments = videos.stream().map(video -> getVideoSentiment(video));

            long[] numHappySad = countHappySad(sentiments);

            if (((float) numHappySad[0] / numHappySad[2]) * 100 >= 70)
                return ":-)";
            else if (((float) numHappySad[1] / numHappySad[2]) * 100 >= 70)
                return ":-(";
            else
                return ":-|";
    }

    /**
     * Get the sentiment overall sentiment of a stream of videos.
     *
     * @param videos list of videos.
     * @return Sentiment of the overall videos.
     * @author Melisa
     */
    public CompletableFuture<String> getSentimentAsync(List<Video> videos) {
        return CompletableFuture.supplyAsync(() -> {
            // get the sentiment of each video
            Stream<String> sentiments = videos.stream().map(video -> getVideoSentiment(video));

            long[] numHappySad = countHappySad(sentiments);

            if (((float) numHappySad[0] / numHappySad[2]) * 100 >= 70)
                return ":-)";
            else if (((float) numHappySad[1] / numHappySad[2]) * 100 >= 70)
                return ":-(";
            else
                return ":-|";
        });
    }

    /**
     * Get the sentiment for a single video description.
     *
     * @param video whose sentiment to find.
     * @return Sentiment of the video.
     * @author Melisa
     */
    public String getVideoSentiment(Video video)
    {
        // get the video description as a stream
        String description = video.getDescription();

        if(description == null || description.trim() == "")
            return "no description";

        // get the sentiment of each word
        Stream<String> sentiments = Arrays.stream(description.split(" "))
                .map(word -> getWordSentiment(word));

        long[] numHappySad = countHappySad(sentiments);

        if (numHappySad[0] > numHappySad[1])
            return ":-)";
        else if (numHappySad[0] < numHappySad[1])
            return ":-(";
        else
            return ":-|";

    }

    /**
     * Get the sentiment for a single word.
     *
     * @param word whose sentiment to find.
     * @return Sentiment of the word.
     * @author Melisa
     */
    public String getWordSentiment(String word)
    {
        if(word != null) {
            word = word.replaceAll("[^a-zA-Z]", "").toLowerCase();

            if (Sentiment.getHappyWords().contains(word))
                return ":-)";
            else if (Sentiment.getSadWords().contains(word))
                return ":-(";
        }
        return ":-|";
    }


    /**
     * Get the sentiment for a single video description.
     *
     * @param sentiments list of sentiments to count.
     * @return a list of numbers in the order: numHappy, numSad, totalNumber.
     * @author Melisa
     */
    public long[] countHappySad(Stream<String> sentiments)
    {
        long numHappy = 0;
        long numSad = 0;
        long totalNum = 0;

        // reduce the stream to show the number of each sentiment
        Map<String, Long> sentimentCount = sentiments.collect(Collectors
                .groupingBy(Function.identity(), Collectors.counting()));

        // count each sentiment (skip empty descriptions)
        for (Map.Entry<String, Long> entry : sentimentCount.entrySet()) {
            if(entry.getKey().equals("no description"))
                continue;
            if (entry.getKey().equals(":-)"))
                numHappy = entry.getValue();
            else if(entry.getKey().equals(":-("))
                numSad = entry.getValue();
            totalNum += entry.getValue();
        }

        return new long[]{numHappy, numSad, totalNum};
    }



}
