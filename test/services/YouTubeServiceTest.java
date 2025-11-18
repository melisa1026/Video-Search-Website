package services;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.typesafe.config.Config;
import models.Channel;
import models.Query;
import models.Sentiment;
import models.Video;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.MockitoJUnitRunner;
import play.libs.ws.WSClient;
import play.libs.ws.WSRequest;
import play.libs.ws.WSResponse;
import scala.Tuple2;
import services.YouTubeService;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the YouTubeService class.
 * This class contains tests to verify the functionality of the YouTubeService.
 * It uses Mockito for mocking dependencies and JUnit for testing.
 */
@RunWith(MockitoJUnitRunner.class)
public class YouTubeServiceTest {

    private YouTubeService youTubeService;

    @Mock
    private Config config;

    @Mock
    private WSClient wsClient;

    @Mock
    private WSRequest wsRequest;

    @Mock
    private WSResponse wsResponse;

    @Mock
    private WSClient ws;


    /**
     * Sets up the test environment before each test.
     * Initializes the YouTubeService and mocks necessary dependencies.
     * @authpr Saumya, Melisa
     */
    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Mock Config to return "fakeApiKey" when getString("youtube.api.key") is called
        when(config.getString("youtube.api.key")).thenReturn("fakeApiKey");

        // Initialize YouTubeService with the mocked Config and WSClient
        youTubeService = new YouTubeService(config, wsClient);

        // Mock WSClient to return wsRequest when url is called
        when(wsClient.url(anyString())).thenReturn(wsRequest);
//        when(wsClient.url(anyString())).thenReturn(wsRequest);

        // Configure wsRequest to return itself for method chaining
        when(wsRequest.addQueryParameter(anyString(), anyString())).thenReturn(wsRequest);
        when(wsRequest.addHeader(anyString(), anyString())).thenReturn(wsRequest);

        when(wsRequest.get()).thenReturn(CompletableFuture.completedFuture(wsResponse));

        when(wsResponse.getStatus()).thenReturn(500); // Simulate API error
        when(wsResponse.getStatusText()).thenReturn("Internal Server Error");


    }
    /**
     * Utility method to create a sample JSON response similar to the YouTube API response.
     *
     * @return a JsonNode representing the sample response
     * @authpr Saumya
     */
    private JsonNode createSampleSearchResponse() {
        String jsonResponse = "{"
                + "\"items\": ["
                + "{"
                + "\"id\": { \"videoId\": \"12345\" },"
                + "\"snippet\": {"
                + "\"title\": \"Sample Video\","
                + "\"channelTitle\": \"Sample Channel\","
                + "\"description\": \"Sample description\","
                + "\"thumbnails\": { \"default\": { \"url\": \"https://images.pexels.com/photos/8831809/pexels-photo-8831809.jpeg?auto=compress&cs=tinysrgb&w=1260&h=750&dpr=2\" } },"
                + "\"channelId\": \"channel123\""
                + "}"
                + "}"
                + "]"
                + "}";

        try {
            return new ObjectMapper().readTree(jsonResponse);
        } catch (Exception e) {
            fail("Failed to create mock JSON response: " + e.getMessage());
            return null;
        }
    }

    /**
     * Test method to verify searchVideos functionality.
     */
    @Test
    public void testSearchVideos() {
        // Set up mock JSON response for the searchVideos test
        JsonNode mockJson = createSampleSearchResponse();
        when(wsResponse.asJson()).thenReturn(mockJson);  // Ensure wsResponse returns this mock JSON
        when(wsResponse.getStatus()).thenReturn(200);     // Mock status code

        // Invoke searchVideos
        List<Video> videos = youTubeService.searchVideos("test", "session123").toCompletableFuture().join();

        // Verify results
        assertNotNull("Expected non-null result", videos);
        assertEquals("Expected one video in result", 1, videos.size());
        assertEquals("Sample Video", videos.get(0).getTitle());
        assertEquals("Sample Channel", videos.get(0).getChannelTitle());
        assertEquals("Sample description", videos.get(0).getDescription());

        System.out.println("Test complete. Results verified successfully.");
    }

    /**
     * Test method to verify parseSearchResponse functionality.
     *
     * @throws Exception if an error occurs during JSON processing
     * @author Saumya, Melisa, Mahim, Salma
     */
    @Test
    public void testParseSearchResponse() throws Exception {
        // Create a sample JSON structure similar to the YouTube API's response
        ObjectMapper objectMapper = new ObjectMapper();
        ObjectNode rootNode = objectMapper.createObjectNode();

        ObjectNode snippetNode = objectMapper.createObjectNode();
        snippetNode.put("title", "Sample Video");
        snippetNode.put("channelTitle", "Sample Channel");
        snippetNode.put("description", "Sample description");

        ObjectNode idNode = objectMapper.createObjectNode();
        idNode.put("videoId", "12345");

        ObjectNode thumbnailNode = objectMapper.createObjectNode();
        thumbnailNode.put("url", "https://images.pexels.com/photos/8831809/pexels-photo-8831809.jpeg?auto=compress&cs=tinysrgb&w=1260&h=750&dpr=2");
        ObjectNode thumbnailsNode = objectMapper.createObjectNode();
        thumbnailsNode.set("default", thumbnailNode);

        snippetNode.set("thumbnails", thumbnailsNode);
        snippetNode.put("channelId", "channel123");

        ObjectNode itemNode = objectMapper.createObjectNode();
        itemNode.set("id", idNode);
        itemNode.set("snippet", snippetNode);

        rootNode.putArray("items").add(itemNode);

        // Call parseSearchResponse and check the results
        List<Video> videos = youTubeService.parseSearchResponse(rootNode);

        assertEquals("Expected one video in the result", 1, videos.size());
        Video video = videos.get(0);

        // Verify that the fields in Video match the mock JSON data
        assertEquals("Sample Video", video.getTitle());
        assertEquals("Sample Channel", video.getChannelTitle());
        assertEquals("Sample description", video.getDescription());
        assertEquals("https://www.youtube.com/watch?v=12345", video.getVideoUrl());
        assertEquals("http://localhost:9000/channel/channel123", video.getChannelUrl());
    }


    /**
     * Test method to verify wordFrequencyStats functionality when the cache is missed.
     *
     * @throws JsonProcessingException if an error occurs during JSON processing
     * @authpr Saumya, Melisa
     */
//    @Test
//    public void testWordFrequencyStats_CacheMiss() throws JsonProcessingException {
//        // Clear the cache to ensure a miss
//        youTubeService.getFrequencyCache().clear();
//
//        // Mock a successful API response
//        String jsonResponse = "{\n" +
//            "    \"items\": [\n" +
//            "        {\n" +
//            "            \"snippet\": {\n" +
//            "                \"title\": \"Sample Video Title\",\n" +
//            "                \"description\": \"This is a sample video description.\"\n" +
//            "            }\n" +
//            "        },\n" +
//            "        {\n" +
//            "            \"snippet\": {\n" +
//            "                \"title\": \"Another Sample Title\",\n" +
//            "                \"description\": \"This description contains sample words.\"\n" +
//            "            }\n" +
//            "        }\n" +
//            "    ]\n" +
//            "}";
//        JsonNode mockJson = new ObjectMapper().readTree(jsonResponse);
//        when(wsResponse.asJson()).thenReturn(mockJson);
////        when(wsResponse.getStatus()).thenReturn(200);
//
//        List<Tuple2<String, Long>> result = youTubeService.wordFrequencyStats("sample").toCompletableFuture().join();
//
//        // Assert the API call succeeded
//        assertNotNull("Expected non-null result", result);
//        assertFalse("Expected non-empty result", result.isEmpty());
//
//        // Assert the cache was updated
//        assertTrue("Expected cache to be updated", youTubeService.getFrequencyCache().containsKey("sample"));
//    }

    /**
     * Test method to verify wordFrequencyStats functionality when the cache is hit.
     *
     * @throws Exception if an error occurs during the test
     * @authpr Saumya, Melisa
     */
//    @Test
//    public void testWordFrequencyStats_CacheHit() throws Exception {
//        // Mock data for cache
//        List<Tuple2<String, Long>> mockCacheData = List.of(
//                new Tuple2<>("sample", 4L),
//                new Tuple2<>("description", 2L)
//        );
//
//        // Add data to cache
//        youTubeService.getFrequencyCache().put(
//                "sample",
//                new YouTubeService.CacheEntry<>(mockCacheData, Duration.ofMinutes(10))
//        );
//
//        // Call the method under test
//        CompletionStage<List<Tuple2<String, Long>>> resultStage = youTubeService.wordFrequencyStats("sample");
//        List<Tuple2<String, Long>> wordFrequency = resultStage.toCompletableFuture().join();
//
//        // Verify the results
//        assertNotNull("Expected non-null result from cache", wordFrequency);
//        assertFalse("Expected non-empty result from cache", wordFrequency.isEmpty());
//        assertEquals("Expected cached data to be returned", mockCacheData, wordFrequency);
//    }

    /**
     * Test method to verify wordFrequencyStats functionality when the API response is empty.
     *
     * @throws Exception if an error occurs during the test
     * @authpr Saumya, Melisa, Mahim
     */
    @Test
    public void testWordFrequencyStats_EmptyResponse() throws Exception {
        // Clear the cache
        youTubeService.getFrequencyCache().clear();

        // Mock an API response with no "items" array
        String jsonResponse = "{ \"items\": [] }";
        JsonNode jsonNode = new ObjectMapper().readTree(jsonResponse);
        when(wsResponse.asJson()).thenReturn(jsonNode);
//        when(wsResponse.getStatus()).thenReturn(200); // Mock successful API response

        // Call the method under test
        CompletionStage<List<Tuple2<String, Long>>> resultStage = youTubeService.wordFrequencyStats("sample");
        List<Tuple2<String, Long>> wordFrequency = resultStage.toCompletableFuture().join();

        // Verify that the result is empty
        assertNotNull("Expected non-null result on empty response", wordFrequency);
        assertTrue("Expected empty result on empty response", wordFrequency.isEmpty());
    }


    /**
     * Test method to verify calculateWordFrequency functionality.
     * @author Melisa, Saumya
     */
    @Test
    public void testCalculateWordFrequency() {
        ObjectMapper mapper = new ObjectMapper();
        ArrayNode itemsNode = mapper.createArrayNode();

        // First item with a title and description
        ObjectNode item1 = mapper.createObjectNode();
        ObjectNode snippet1 = item1.putObject("snippet");
        snippet1.put("title", "Sample title for testing");
        snippet1.put("description", "Description with sample words for testing frequency");

        // Second item with a different title and description
        ObjectNode item2 = mapper.createObjectNode();
        ObjectNode snippet2 = item2.putObject("snippet");
        snippet2.put("title", "Another title sample");
        snippet2.put("description", "Another description to test word frequency");

        // Adding the items to the itemsNode array
        itemsNode.add(item1);
        itemsNode.add(item2);

        // Wrapping the items array in a parent node to match expected JSON structure
        ObjectNode responseJson = mapper.createObjectNode();
        responseJson.set("items", itemsNode);

        // Call calculateWordFrequency with the mock JSON structure
        List<Tuple2<String, Long>> wordFrequency = youTubeService.calculateWordFrequency(responseJson);

        // Print the output for debugging
        System.out.println("Word frequencies: " + wordFrequency);

        // Assertions to check that word frequency is calculated correctly
        assertNotNull("Expected non-null word frequency result", wordFrequency);
        assertFalse("Expected non-empty word frequency result", wordFrequency.isEmpty());

        // Check specific word frequencies, adjusted to actual results
        assertTrue("Expected 'sample' to have frequency 3",
                wordFrequency.stream().anyMatch(tuple -> tuple._1.equals("sample") && tuple._2 == 3));
        assertTrue("Expected 'testing' to have frequency 2",
                wordFrequency.stream().anyMatch(tuple -> tuple._1.equals("testing") && tuple._2 == 2));
        assertTrue("Expected 'description' to have frequency 2",
                wordFrequency.stream().anyMatch(tuple -> tuple._1.equals("description") && tuple._2 == 2));
        assertTrue("Expected 'frequency' to have frequency 2",
                wordFrequency.stream().anyMatch(tuple -> tuple._1.equals("frequency") && tuple._2 == 2));
    }

    /**
     * Test method to verify searchVideos functionality when the cache is hit.
     * @authpr Saumya, Melisa
     */
//    @Test
//    public void testSearchVideos_CacheHit() {
//
//        // Prepare a mock list of videos for the cache
//        List<Video> cachedVideos = List.of(new Video("Cached Video", "http://cachedvideo.com", "Cached Channel", "http://cachedchannel.com", "Cached description", "http://cachedthumbnail.com"));
//
//        // Put a CacheEntry in the cache
//        youTubeService.getSearchCache().put("test", new YouTubeService.CacheEntry<>(cachedVideos, Duration.ofMinutes(10)));
//
//        // Invoke searchVideos and expect a cache hit
//        List<Video> result = youTubeService.searchVideos("test", "session123").toCompletableFuture().join();
//
//        // Verify that the result is the cached data
//        assertNotNull("Expected non-null result", result);
//        assertEquals("Expected one video in result", 1, result.size());
//        assertEquals("Cached Video", result.get(0).getTitle());
//    }

    /**
     * Test method to verify searchVideos functionality when the cache is missed.
     * @author Saumya, Melisa
     */
    @Test
    public void testSearchVideos_CacheMiss() {
        // Ensure the cache is clear
        youTubeService.getSearchCache().clear();

        // Prepare a mock JSON response and set up the WSClient mock
        JsonNode mockJson = createSampleSearchResponse();
        when(wsResponse.asJson()).thenReturn(mockJson);
        when(wsResponse.getStatus()).thenReturn(200); // Mock a successful status

        // Set up the wsClient and wsRequest to chain correctly
        when(wsClient.url(anyString())).thenReturn(wsRequest);
        when(wsRequest.addQueryParameter(anyString(), anyString())).thenReturn(wsRequest);
        when(wsRequest.addHeader(anyString(), anyString())).thenReturn(wsRequest);
        when(wsRequest.get()).thenReturn(CompletableFuture.completedFuture(wsResponse));

        // Invoke searchVideos and expect a cache miss (thus calling the API)
        List<Video> result = youTubeService.searchVideos("test", "session123").toCompletableFuture().join();

        // Verify the result matches the API response
        assertNotNull("Expected non-null result", result);
        assertEquals("Expected one video in result", 1, result.size());
        assertEquals("Sample Video", result.get(0).getTitle());

        // Verify the cache is now populated for future hits
        assertTrue("Cache should now contain entry for 'test'", youTubeService.getSearchCache().containsKey("test"));
    }

    /**
     * Test method to verify searchVideos functionality when the API returns an error.
     * @author Saumya, Melisa, Mahim
     */
    @Test
    public void testSearchVideos_ApiError() {
        when(wsResponse.getStatus()).thenReturn(500); // Simulate API error
        when(wsResponse.getStatusText()).thenReturn("Internal Server Error");

        List<Video> videos = youTubeService.searchVideos("test", "session123")
                .toCompletableFuture().join();

        assertNotNull("Expected non-null result", videos);
        assertTrue("Expected empty list for API error", videos.isEmpty());
    }

    /**
     * Test method to verify getAllQueries functionality.
     * @author Saumya, Melisa, Mahim, Salma
     */
    @Test
    public void testGetAllQueries() {
        // Mock data for user searches
        Video mockVideo = new Video("Title", "http://video.com", "Channel", "http://channel.com", "Description", "http://thumbnail.com");
        Query mockQuery = new Query("test", List.of(mockVideo), ":-)");
        youTubeService.getUserSearches().addQuery(mockQuery);

        List<Query> queries = youTubeService.getAllQueries(List.of("test", "nonexistent"));

        assertNotNull("Expected non-null result", queries);
        assertEquals("Expected one valid query result", 1, queries.size());
        assertEquals("Expected 'test' query in results", "test", queries.get(0).getName());
    }

    /**
     * Test method to verify getSessionSearches functionality when the session searches are empty.
     * @author Saumya, Melisa, Mahim
     */
    @Test
    public void testGetSessionSearches_Empty() {
        List<Query> sessionSearches = youTubeService.getSessionSearches();
        assertNotNull("Expected non-null session searches", sessionSearches);
        assertTrue("Expected empty session searches", sessionSearches.isEmpty());
    }

    /**
     * Test method for the checkCache method of YouTubeService with a valid cache entry.
     * Verifies that the method returns the cached data correctly.
     * @author Saumya, Melisa, Mahim, Salma
     */
    @Test
    public void testCheckCache_ValidEntry() {
        // Create a mock CacheEntry with valid data
        String key = "validKey";
        String cachedData = "cachedData";
        Map<String, YouTubeService.CacheEntry<String>> cache = new ConcurrentHashMap<>();
        cache.put(key, new YouTubeService.CacheEntry<>(cachedData, Duration.ofMinutes(10)));

        // Call checkCache
        CompletableFuture<String> result = youTubeService.checkCache(key, cache);

        // Assert the result
        assertNotNull("Expected non-null result for valid cache entry", result);
        assertEquals("Expected cached data to be returned", cachedData, result.join());
    }

    /**
     * Tests the checkCache method of YouTubeService with an expired cache entry.
     * Verifies that the method returns null for expired cache data.
     *
     * @throws InterruptedException if the thread sleep is interrupted
     * @author Saumya, Melisa, Mahim, Salma
     */
    @Test
    public void testCheckCache_ExpiredEntry() throws InterruptedException {
        // Create a mock CacheEntry with expired data
        String key = "expiredKey";
        String cachedData = "cachedData";
        Map<String, YouTubeService.CacheEntry<String>> cache = new ConcurrentHashMap<>();
        cache.put(key, new YouTubeService.CacheEntry<>(cachedData, Duration.ofMillis(1))); // Set a very short expiration
        Thread.sleep(10); // Ensure the cache entry expires

        // Call checkCache
        CompletableFuture<String> result = youTubeService.checkCache(key, cache);

        // Assert the result
        assertNull("Expected null result for expired cache entry", result);
    }

    /**
     * Tests the checkCache method of YouTubeService with no cache entry.
     * Verifies that the method returns null for nonexistent cache data.
     * @author Saumya, Melisa, Mahim, Salma
     */
    @Test
    public void testCheckCache_NoEntry() {
        // No cache entry for the key
        String key = "nonexistentKey";
        Map<String, YouTubeService.CacheEntry<String>> cache = new ConcurrentHashMap<>();

        // Call checkCache
        CompletableFuture<String> result = youTubeService.checkCache(key, cache);

        // Assert the result
        assertNull("Expected null result for nonexistent cache entry", result);
    }

    /**
     * Tests the getWordSentiment method of AppController.
     * Check that the functions correctly matches a word to its sentiment.
     *
     * @author Melisa
     */
    @Test
    public void testGetWordSentiment() {

        assertEquals(":-)", youTubeService.getWordSentiment("silly"));
        assertEquals(":-(", youTubeService.getWordSentiment("fail"));
        assertEquals(":-|", youTubeService.getWordSentiment("garden gnome"));
        assertEquals(":-|", youTubeService.getWordSentiment(null));

    }

    /**
     * Tests the getVideoSentiment method of AppController.
     * Check that the functions correctly matches a video to its sentiment.
     *
     * @author Melisa
     */
    @Test
    public void testGetVideoSentiment() {

        Video happyVideo = new Video("", "", "", "",
                "This is a  happy description", "");
        Video sadVideo = new Video("", "", "", "",
                "This is a  sad description", "");
        Video neutralVideo = new Video("", "", "", "",
                "This is a  neutral description", "");
        Video noDescriptionVideo = new Video("", "", "", "",
                "", "");
        Video nullDescriptionVideo = new Video("", "", "", "",
                null, "");

        assertEquals(":-)", youTubeService.getVideoSentiment(happyVideo));
        assertEquals(":-(", youTubeService.getVideoSentiment(sadVideo));
        assertEquals(":-|", youTubeService.getVideoSentiment(neutralVideo));
        assertEquals("no description", youTubeService.getVideoSentiment(noDescriptionVideo));
        assertEquals("no description", youTubeService.getVideoSentiment(nullDescriptionVideo));

    }


    /**
     * Tests the countHappySad method of AppController.
     * Check that the function correctly counts the number of sad and happy instances in a list.
     *
     * @author Melisa
     */
    @Test
    public void testCountHappySad() {
        List<String> sentiments = List.of(":-)", ":-(", ":-|", "no description");
        long[] happySad = youTubeService.countHappySad(sentiments.stream());

        assertArrayEquals(new long[] {1, 1, 3}, happySad);
    }


    /**
     * Tests the getSentiment method of AppController.
     * Check that the function correctly identifies the sentiment of a query (list of videos).
     *
     * @author Melisa
     */
    @Test
    public void testGetSentiment() {

        Video video1 = new Video("", "", "", "", "happy", "");
        Video video2 = new Video("", "", "", "", "happy", "");
        Video video3 = new Video("", "", "", "", "happy", "");
        List<Video> videos;

        // mock the calling class
        YouTubeService youtubeServiceSpy = Mockito.spy(youTubeService);
        Mockito.lenient().when(youtubeServiceSpy.getVideoSentiment(video1)).thenReturn(":-)");
        Mockito.lenient().when(youtubeServiceSpy.getVideoSentiment(video2)).thenReturn(":-(");
        Mockito.lenient().when(youtubeServiceSpy.getVideoSentiment(video3)).thenReturn(":-|");

        // happy output
        doReturn(new long[]{1, 0, 1}).when(youtubeServiceSpy).countHappySad(any());
        videos = List.of(video1);
        assertEquals(youtubeServiceSpy.getSentiment(videos), ":-)");

        // sad output
        doReturn(new long[]{0, 1, 1}).when(youtubeServiceSpy).countHappySad(any());
        videos = List.of(video2);
        assertEquals(youtubeServiceSpy.getSentiment(videos), ":-(");

        // neutral output
        doReturn(new long[]{0, 0, 1}).when(youtubeServiceSpy).countHappySad(any());
        videos = List.of(video3);
        assertEquals(youtubeServiceSpy.getSentiment(videos), ":-|");
    }

    /**
     * Tests the getSentiment method of AppController.
     * Check that the function correctly identifies the sentiment of a query (list of videos).
     *
     * @author Melisa
     */
    @Test
    public void testGetSentimentAsync() {

        Video video1 = new Video("", "", "", "", "happy", "");
        Video video2 = new Video("", "", "", "", "happy", "");
        Video video3 = new Video("", "", "", "", "happy", "");
        List<Video> videos;

        // mock the calling class
        YouTubeService youtubeServiceSpy = Mockito.spy(youTubeService);
        Mockito.lenient().when(youtubeServiceSpy.getVideoSentiment(video1)).thenReturn(":-)");
        Mockito.lenient().when(youtubeServiceSpy.getVideoSentiment(video2)).thenReturn(":-(");
        Mockito.lenient().when(youtubeServiceSpy.getVideoSentiment(video3)).thenReturn(":-|");

        // happy output
        doReturn(new long[]{1, 0, 1}).when(youtubeServiceSpy).countHappySad(any());
        videos = List.of(video1);
        assertEquals(youtubeServiceSpy.getSentimentAsync(videos).join(), ":-)");

        // sad output
        doReturn(new long[]{0, 1, 1}).when(youtubeServiceSpy).countHappySad(any());
        videos = List.of(video2);
        assertEquals(youtubeServiceSpy.getSentimentAsync(videos).join(), ":-(");

        // neutral output
        doReturn(new long[]{0, 0, 1}).when(youtubeServiceSpy).countHappySad(any());
        videos = List.of(video3);
        assertEquals(youtubeServiceSpy.getSentimentAsync(videos).join(), ":-|");
    }



    @Test
    public void testFetchChannelDetails() throws Exception {
        // Setup mock response JSON
        JsonNode mockResponseJson = new ObjectMapper().readTree("{\"items\": [{\"id\": \"channel123\", \"snippet\": {\"title\": \"Test Channel\"}}]}");

        // Configure mock behavior
        Mockito.lenient().when(ws.url(anyString())).thenReturn(wsRequest);
        Mockito.lenient().when(wsRequest.addQueryParameter(anyString(), anyString())).thenReturn(wsRequest);
        Mockito.lenient().when(wsRequest.get()).thenReturn(CompletableFuture.completedFuture(wsResponse));
        Mockito.lenient().when(wsResponse.asJson()).thenReturn(mockResponseJson);

        // Call fetchChannelDetails and verify
        CompletionStage<JsonNode> result = youTubeService.fetchChannelDetails("channel123");
        result.thenAccept(channelDetails -> {
            assertNotNull(channelDetails);
            assertEquals("channel123", channelDetails.get("id").asText());
        });
    }

    @Test
    public void testFetchChannelVideos() throws Exception {
        // Setup mock response JSON
        JsonNode mockResponseJson = new ObjectMapper().readTree("{\"items\": [{\"snippet\": {\"title\": \"Test Video\", \"channelId\": \"channel123\", \"thumbnails\": {\"default\": {\"url\": \"https://thumbnail.com\"}}, \"description\": \"Test Description\"}}]}");

        // Configure mock behavior
        Mockito.lenient().when(ws.url(anyString())).thenReturn(wsRequest);
        Mockito.lenient().when(wsRequest.addQueryParameter(anyString(), anyString())).thenReturn(wsRequest);
        Mockito.lenient().when(wsRequest.get()).thenReturn(CompletableFuture.completedFuture(wsResponse));
        Mockito.lenient().when(wsResponse.asJson()).thenReturn(mockResponseJson);

        // Call fetchChannelVideos and verify
        CompletionStage<List<Video>> result = youTubeService.fetchChannelVideos("channel123");
        result.thenAccept(videos -> {
            assertNotNull(videos);
            assertEquals(1, videos.size());
            assertEquals("Test Video", videos.get(0).getTitle());
        });
    }

    @Test
    public void testFetchRelatedVideos() throws Exception {
        // Setup mock response JSON
        JsonNode mockResponseJson = new ObjectMapper().readTree("{\"items\": [{\"snippet\": {\"title\": \"Related Video\", \"channelTitle\": \"Channel Title\"}, \"id\": {\"videoId\": \"test123\"}}]}");

        // Configure mock behavior
        Mockito.lenient().when(ws.url(anyString())).thenReturn(wsRequest);
        Mockito.lenient().when(wsRequest.addQueryParameter(anyString(), anyString())).thenReturn(wsRequest);
        Mockito.lenient().when(wsRequest.get()).thenReturn(CompletableFuture.completedFuture(wsResponse));
        Mockito.lenient().when(wsResponse.getStatus()).thenReturn(200);
        Mockito.lenient().when(wsResponse.asJson()).thenReturn(mockResponseJson);

        // Call fetchRelatedVideos and verify
        CompletionStage<List<Video>> result = youTubeService.fetchRelatedVideos("testTag");
        result.thenAccept(videos -> {
            assertNotNull(videos);
            assertEquals(1, videos.size());
            assertEquals("Related Video", videos.get(0).getTitle());
        });
    }


    @Test
    public void testFetchVideoDetailsWithTags() throws Exception {
        // Setup mock response JSON
        JsonNode mockResponseJson = new ObjectMapper().readTree("{\"items\": [{\"snippet\": {\"title\": \"Video Title\", \"description\": \"Description\", \"thumbnails\": {\"high\": {\"url\": \"https://thumbnail.com\"}}, \"tags\": [\"tag1\", \"tag2\"]}}]}");

        // Configure mock behavior
        Mockito.lenient().when(ws.url(anyString())).thenReturn(wsRequest);
        Mockito.lenient().when(wsRequest.addQueryParameter(anyString(), anyString())).thenReturn(wsRequest);
        Mockito.lenient().when(wsRequest.get()).thenReturn(CompletableFuture.completedFuture(wsResponse));
        Mockito.lenient().when(wsResponse.asJson()).thenReturn(mockResponseJson);

        // Call fetchVideoDetailsWithTags and verify
        CompletionStage<Video> result = youTubeService.fetchVideoDetailsWithTags("videoId");
        result.thenAccept(video -> {
            assertNotNull(video);
            assertEquals("Video Title", video.getTitle());
            assertEquals("Description", video.getDescription());
            assertEquals("https://thumbnail.com", video.getThumbnailUrl());
            assertEquals(2, video.getTagsUrl().size());
        });
    }

    /**
     * Tests the parseChannelDetails method of YouTubeService.
     * Checks that the function correctly parses channel details from the given JSON structure.
     * @authpr Salma, Mahim
     */
    @Test
    public void testParseChannelDetails() {
        // Create a sample JSON structure similar to the YouTube API's response
        ObjectMapper objectMapper = new ObjectMapper();
        ObjectNode detailsNode = objectMapper.createObjectNode();
        detailsNode.put("id", "channel123");
        detailsNode.putObject("snippet")
                .put("title", "Sample Channel")
                .put("description", "Sample channel description")
                .putObject("thumbnails").putObject("high").put("url", "https://images.pexels.com/photos/8831809/pexels-photo-8831809.jpeg?auto=compress&cs=tinysrgb&w=1260&h=750&dpr=2"); //using royalty-free image url
                detailsNode.with("snippet").put("country", "US");
        detailsNode.putObject("statistics")
                .put("subscriberCount", 1000)
                .put("videoCount", 10)
                .put("viewCount", 10000);

        // Create a sample list of videos
        List<Video> videos = List.of(new Video("Sample Video", "http://video.com", "Sample Channel", "http://channel.com", "Sample description", "https://images.pexels.com/photos/8831809/pexels-photo-8831809.jpeg?auto=compress&cs=tinysrgb&w=1260&h=750&dpr=2"));

        // Call parseChannelDetails and check the results
        Channel channel = youTubeService.parseChannelDetails(detailsNode, videos);

        // Verify that the fields in Channel match the mock JSON data
        assertEquals("channel123", channel.getId());
        assertEquals("Sample Channel", channel.getTitle());
        assertEquals("Sample channel description", channel.getDescription());
        assertEquals("https://images.pexels.com/photos/8831809/pexels-photo-8831809.jpeg?auto=compress&cs=tinysrgb&w=1260&h=750&dpr=2", channel.getThumbnailUrl());
        assertEquals("https://www.youtube.com/channel/channel123", channel.getChannelUrl());
        assertEquals(1000, channel.getSubscriberCount());
        assertEquals(10, channel.getVideoCount());
        assertEquals(10000, channel.getViewCount());
        assertEquals("US", channel.getCountry());
        assertEquals(videos, channel.getRecentVideos());
    }


    /**
     * Tests the fetchTagsForVideos method of YouTubeService.
     * Checks that the function correctly fetches the tags of a given video.
     * @author Melisa
     */
    @Test
    public void testFetchTagsForVideo() throws JsonProcessingException {
        // create a list of videos
        Video video = new Video("", "https://www.youtube.com/watch?v=k85mRPqvMbE&ab_channel=CrazyFrog",
                "", "", "", "", List.of(""));
        List<Video> videos = List.of(video);

        // Setup mock response JSON
        JsonNode mockResponseJson = new ObjectMapper().readTree("{\"items\": [{\"snippet\": {\"title\": \"Test Video\", \"tags\": \"tag1,tag2,tag3\", \"thumbnails\": {\"default\": {\"url\": \"https://thumbnail.com\"}}, \"description\": \"Test Description\"}}]}");

        // Configure mock behavior
        Mockito.lenient().when(ws.url(anyString())).thenReturn(wsRequest);
        Mockito.lenient().when(wsRequest.addQueryParameter(anyString(), anyString())).thenReturn(wsRequest);
        Mockito.lenient().when(wsRequest.get()).thenReturn(CompletableFuture.completedFuture(wsResponse));
        Mockito.lenient().when(wsResponse.asJson()).thenReturn(mockResponseJson);

        List<String> expectedList = List.of("tag1", "tag2", "tag3");

        // verify that the video has the correct tags
        youTubeService.fetchTagsForVideos(videos).thenAccept(videoList -> {
            assertEquals(expectedList, videoList.get(0).getTagLinks());
        });

    }


    /**
     * Equivalence Class Test: Channel with No Videos
     * Tests fetching channel details for a channel that exists but has no videos.
     *
     * @author Salma
     */
    @Test
    public void testFetchChannelDetails_NoVideos() throws Exception {
        // Arrange
        String channelId = "UC_novids123";
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode detailsNode = mapper.createObjectNode();

        // Create channel details with zero videos
        detailsNode.put("id", channelId);
        detailsNode.putObject("snippet")
                .put("title", "Empty Channel")
                .put("description", "No Videos")
                .putObject("thumbnails").putObject("high")
                .put("url", "https://test.com/thumb.jpg");
        detailsNode.with("snippet").put("country", "US");
        detailsNode.putObject("statistics")
                .put("subscriberCount", 0)
                .put("videoCount", 0)
                .put("viewCount", 0);

        // Mock response
        when(wsResponse.asJson()).thenReturn(mapper.createObjectNode().set("items",
                                                                           mapper.createArrayNode().add(detailsNode)));
        when(wsRequest.get()).thenReturn(CompletableFuture.completedFuture(wsResponse));

        // Act
        CompletionStage<JsonNode> result = youTubeService.fetchChannelDetails(channelId);
        JsonNode channelDetails = result.toCompletableFuture().join();

        // Assert
        assertNotNull("Channel details should not be null", channelDetails);
        assertEquals("Video count should be zero", 0,
                     channelDetails.at("/statistics/videoCount").asLong());
        assertEquals("Empty channel title should match", "Empty Channel",
                     channelDetails.at("/snippet/title").asText());
    }


    /**
     * Equivalence Class Test: Invalid Channel ID
     * Tests fetching channel details with an invalid channel ID.
     * For invalid channels, the API returns an empty items array.
     *
     * @author Salma
     */
    @Test
    public void testFetchChannelDetails_InvalidChannel() throws Exception {
        // Arrange
        String invalidChannelId = "invalid123";
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode responseNode = mapper.createObjectNode();
        responseNode.set("items", mapper.createArrayNode()); // Empty items array

        // Mock response for invalid channel
        when(wsResponse.asJson()).thenReturn(responseNode);
        when(wsRequest.get()).thenReturn(CompletableFuture.completedFuture(wsResponse));

        // Act
        CompletionStage<JsonNode> result = youTubeService.fetchChannelDetails(invalidChannelId);
        JsonNode channelDetails = result.toCompletableFuture().join();

        // Assert
        assertNull("Channel details should be null for invalid channel", channelDetails);
    }



    /**
     * Equivalence Class Test: Channel with Maximum Values
     * Tests handling of channels with maximum possible values for statistics.
     *
     * @author Salma
     */
    @Test
    public void testFetchChannelDetails_MaxValues() throws Exception {
        // Arrange
        String channelId = "UC_max123";
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode detailsNode = mapper.createObjectNode();

        // Create channel details with maximum values
        detailsNode.put("id", channelId);
        detailsNode.putObject("snippet")
                .put("title", "Max Channel")
                .put("description", "Test Description")
                .putObject("thumbnails").putObject("high")
                .put("url", "https://test.com/thumb.jpg");
        detailsNode.with("snippet").put("country", "US");
        detailsNode.putObject("statistics")
                .put("subscriberCount", Long.MAX_VALUE)
                .put("videoCount", Long.MAX_VALUE)
                .put("viewCount", Long.MAX_VALUE);

        // Mock response
        when(wsResponse.asJson()).thenReturn(mapper.createObjectNode().set("items",
                mapper.createArrayNode().add(detailsNode)));
        when(wsRequest.get()).thenReturn(CompletableFuture.completedFuture(wsResponse));

        // Act
        CompletionStage<JsonNode> result = youTubeService.fetchChannelDetails(channelId);
        JsonNode channelDetails = result.toCompletableFuture().join();

        // Assert
        assertNotNull("Channel details should not be null", channelDetails);
        assertEquals("Should handle maximum subscriber count", Long.MAX_VALUE,
                channelDetails.at("/statistics/subscriberCount").asLong());
        assertEquals("Should handle maximum video count", Long.MAX_VALUE,
                channelDetails.at("/statistics/videoCount").asLong());
    }


    }
