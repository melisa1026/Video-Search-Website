package Model;

import models.Sentiment;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SentimentTest {

    private Sentiment sentiment;

    /**
     * Sets up the tests for the Sentiment class.
     *
     * @author Melisa
     */
    @Before
    public void setUp() {
        sentiment = new Sentiment();
    }


    /**
     * Tests the getHappyWords method of Query.
     *
     * @author Melisa
     */
    @Test
    public void testGetHappyWords() {
        assertTrue(sentiment.getHappyWords().contains("happy"));
    }


    /**
     * Tests the getSadWords method of Query.
     *
     * @author Melisa
     */
    @Test
    public void getSadWords() {
        assertTrue(sentiment.getSadWords().contains("sad"));
    }

}
