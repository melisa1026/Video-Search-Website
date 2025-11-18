package models;

import java.util.ArrayList;
import java.util.List;

/**
 * This class is used to keep the data of all the existing searches that were made.
 *
 * @author Saumya, Salma, Melisa, Mahim
 */
public class UserSearches {

    private List<Query> queries;

    /**
     * Constructs a new UserSearches object with an empty list of queries.
     */
    public UserSearches() {
        queries = new ArrayList<>();
    }

    /**
     * Retrieves a query by its name.
     *
     * @param query the name of the query to retrieve
     * @return the Query object with the specified name, or null if not found
     */
    public Query getQuery(String query) {
        for (Query q : queries) {
            if (q.getName().equals(query)) {
                return q;
            }
        }
        return null;
    }

    /**
     * Adds a new query to the list if it does not already exist.
     *
     * @param query the Query object to add
     */
    public void addQuery(Query query) {
        if(getQuery(query.getName()) == null)
            queries.add(query);
    }
}
