package Model;

import models.Channel;
import models.Query;
import models.Video;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;


public class QueryTest {


    private Query query;
    private List<Video> videos;

    /**
     * Sets up the tests for the Channel class.
     *
     * @author Melisa
     */
    @Before
    public void setUp() {

        String name = "test name";
        Video video1 = new Video("", "", "", "", "", "", new ArrayList<>());
        Video video2 = new Video("", "", "", "", "", "", new ArrayList<>());
        videos = Arrays.asList(video1, video2);
        String sentiment = ":-)";

        query = new Query(name, videos, sentiment);
    }


    /**
     * Tests the getName method of Query.
     *
     * @author Melisa
     */
    @Test
    public void testGetName() {
        assertEquals("test name", query.getName());
    }


    /**
     * Tests the getVideos method of Query.
     *
     * @author Melisa
     */
    @Test
    public void testGetVideos() {
        assertEquals(videos, query.getVideos());
    }


    /**
     * Tests the getSentiment method of Query.
     *
     * @author Melisa
     */
    @Test
    public void testGetSentiment() {
        assertEquals(":-)", query.getSentiment());
    }

}
