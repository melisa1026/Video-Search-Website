package models;

import java.util.List;


/**
 * Represents a Query with its details.
 *
 * This class contains information about a query and its corresponding videos.
 *
 * @author Saumya, Salma, Melisa, Mahim
 */
public class Query {

    private String name;
    private List<Video> videos;
    private String Sentiment = "?";


    /**
     * Constructs a new Query with the specified details.
     *
     * @param name name of the query
     * @param videos lists of videos corresponding to the query
     * @param sentiment general sentiment of the videos
     *
     * @author Melisa
     */
    public Query(String name, List<Video> videos, String sentiment) {
        this.name = name;
        this.videos = videos;
        this.Sentiment = sentiment;
    }


    /**
     * Returns the name of the query.
     *
     * @return the name of the query
     */
    public String getName() { return name; }

    /**
     * Returns the list of videos corresponding to the query.
     *
     * @return the list of videos corresponding to the query.
     */
    public List<Video> getVideos() { return videos; }

    /**
     * Returns the sentiment of videos.
     *
     * @return the sentiment of videos.
     */
    public String getSentiment() { return Sentiment; }


}
