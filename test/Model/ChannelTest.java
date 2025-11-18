package Model;

import models.Channel;
import models.Video;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class ChannelTest {

    private Channel channel;
    private List<Video> recentVideos;

    /**
     * Sets up the tests for the Channel class.
     *
     * @author Melisa
     */
    @Before
    public void setUp() {

        String id = "test id";
        String title = "test title";
        String description = "test description";
        String thumbnailUrl = "test thumbnail url";
        String channelUrl = "test channel url";
        long subscriberCount = 1;
        long videoCount = 1;
        long viewCount = 1;
        String country = "Canada";

        Video video1 = new Video("", "", "", "", "", "", new ArrayList<>());
        Video video2 = new Video("", "", "", "", "", "", new ArrayList<>());
        recentVideos = Arrays.asList(video1, video2);

        channel = new Channel(id, title, description, thumbnailUrl, channelUrl, subscriberCount,
            videoCount, viewCount, country, recentVideos);
    }


    /**
     * Tests the getId method of Channel.
     *
     * @author Melisa
     */
    @Test
    public void testGetId() {
        assertEquals("test id", channel.getId());
    }

    /**
     * Tests the getTitle method of Channel.
     *
     * @author Melisa
     */
    @Test
    public void testGetTitle() {
        assertEquals("test title", channel.getTitle());
    }

    /**
     * Tests the getDescription method of Channel.
     *
     * @author Melisa
     */
    @Test
    public void testGetDescription() {
        assertEquals("test description", channel.getDescription());
    }

    /**
     * Tests the getThumbnailURL method of Channel.
     *
     * @author Melisa
     */
    @Test
    public void testGetThumbnailUrl() {
        assertEquals("test thumbnail url", channel.getThumbnailUrl());
    }


    /**
     * Tests the getChannelUrl method of Channel.
     *
     * @author Melisa
     */
    @Test
    public void testGetChannelUrl() {
        assertEquals("test channel url", channel.getChannelUrl());
    }

    /**
     * Tests the getSubscriberCount method of Channel.
     *
     * @author Melisa
     */
    @Test
    public void testGetSubscriberCount() {
            assertEquals(1, channel.getSubscriberCount());
    }

    /**
     * Tests the getVideoCount method of Channel.
     *
     * @author Melisa
     */
    @Test
    public void testGetVideoCount() {
        assertEquals(1, channel.getVideoCount());
    }

    /**
     * Tests the getViewCount method of Channel.
     *
     * @author Melisa
     */
    @Test
    public void testGetViewCount() {
        assertEquals(1, channel.getViewCount());
    }

    /**
     * Tests the getCountry method of Channel.
     *
     * @author Melisa
     */
    @Test
    public void testGetCountry() {
        assertEquals("Canada", channel.getCountry());
    }

    /**
     * Tests the getRecentVideos method of Channel.
     *
     * @author Melisa
     */
    @Test
    public void testGetRecentVideos() {
        assertEquals(recentVideos, channel.getRecentVideos());
    }
}
