package Model;

import java.util.ArrayList;

import models.Query;
import models.UserSearches;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;


public class UserSearchesTest {

    private UserSearches userSearches;
    private UserSearches emptyQuerySearches;
    private Query query;

    /**
     * Sets up the tests for the UserSearch class.
     *
     * @author Melisa
     */
    @Before
    public void setUp() {
        userSearches = new UserSearches();
        query = new Query("query name 1", new ArrayList<>(), ":-)");
        Query query2 = new Query("query name 2", new ArrayList<>(), ":-)");
        userSearches.addQuery(query);
        userSearches.addQuery(query2);
    }


    /**
     * Tests the getQuery method of UserSearches.
     *
     * @author Melisa
     */
    @Test
    public void testGetQuery() {
        // successful fetch
        assertEquals(userSearches.getQuery("query name 1"), query);

        // unsuccessful fetch
        assertEquals(userSearches.getQuery("non-existant query"), null);
    }


    /**
     * Tests the addQuery method of UserSearches.
     *
     * @author Melisa
     */
    @Test
    public void testAddQuery() {
        // create a new query
        Query newQuery1 = new Query("new query 1", new ArrayList<>(), ":-)");
        userSearches.addQuery(newQuery1);

        // verify that the new query exists
        assertEquals(userSearches.getQuery("new query 1"), newQuery1);

        // try to add an exiting query
        userSearches.addQuery(newQuery1);

        // verify that the new query exists
        assertEquals(userSearches.getQuery("new query 1"), newQuery1);
    }

}
