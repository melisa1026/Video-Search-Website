package Model;

import models.Video;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class VideoTest {

    private Video video1;
    private Video video2;

    private List<String> tagsUrl = List.of("tag1", "tag2", "tag3");

    /**
     * Sets up the tests for the Videos class.
     *
     * @author Melisa
     */
    @Before
    public void setUp() {
        String title = "title";
        String videoUrl1 = "videoUrl";
        String videoUrl2 = "https://www.youtube.com/watch?v=2sBRnnnZyFw&ab_channel=twentyonepilots";
        String channelTitle = "channelTitle";
        String channelUrl = "channelUrl";
        String description = "description";
        String thumbnailUrl = "thumbnailUrl";

        video1 = new Video(title, videoUrl1, channelTitle, channelUrl, description, thumbnailUrl, tagsUrl);
        video2 = new Video(title, videoUrl2, channelTitle, channelUrl, description, thumbnailUrl);
    }


    /**
     * Tests the getId method of Video.
     *
     * @author Melisa
     */
    @Test
    public void testGetId() {
        // test getId with a valid and non valid video URL
        assertTrue(video1.getId().equals(""));
        assertTrue(!video2.getId().equals(""));
    }


    /**
     * Tests the getTitle method of Video.
     *
     * @author Melisa
     */
    @Test
    public void testGetTitle() { assertEquals(video1.getTitle(), "title"); }


    /**
     * Tests the getTitle method of Video.
     *
     * @author Melisa
     */
    @Test
    public void testGetDescription() { assertEquals(video1.getDescription(), "description"); }


    /**
     * Tests the getThumbnailUrl method of Video.
     *
     * @author Melisa
     */
    @Test
    public void testGetThumbnailUrl() { assertEquals(video1.getThumbnailUrl(), "thumbnailUrl"); }


    /**
     * Tests the getVideoUrl method of Video.
     *
     * @author Melisa
     */
    @Test
    public void testGetVideoUrl() { assertEquals(video1.getVideoUrl(), "videoUrl"); }


    /**
     * Tests the getChannelTitle method of Video.
     *
     * @author Melisa
     */
    @Test
    public void testGetChannelTitle() { assertEquals(video1.getChannelTitle(), "channelTitle"); }


    /**
     * Tests the getChannelUrl method of Video.
     *
     * @author Melisa
     */
    @Test
    public void testGetChannelUrl() { assertEquals(video1.getChannelUrl(), "channelUrl"); }


    /**
     * Tests the getTagsUrl method of Video.
     *
     * @author Melisa
     */
    @Test
    public void testGetTagsUrl() { assertEquals(video1.getTagsUrl(), tagsUrl); }


    /**
     * Tests the getTagLinks method of Video.
     *
     * @author Melisa
     */
    @Test
    public void testGetTagLinks() {
        assertEquals(video1.getTagLinks().size(), 0);

        // add tags
        video1.setTags(tagsUrl);
        assertEquals(video1.getTagLinks().size(), 3);
    }




}
