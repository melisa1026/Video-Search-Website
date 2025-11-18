package models;

import java.util.List;

/**
 * Represents a Channel with its details.
 *
 * This class contains information about a YouTube channel, including its ID, title, description,
 * thumbnail URL, channel URL, subscriber count, video count, view count, country, and recent videos.
 *
 * @author Salma
 * As part of the Individual task: Channel Profile
 */
public class Channel {

    private String id;

    private String title;

    private String description;

    private String thumbnailUrl;

    private String channelUrl;

    private long subscriberCount;

    private long videoCount;

    private long viewCount;

    private String country;

    private final List<Video> recentVideos;


    /**
     * Constructs a new Channel with the specified details.
     *
     * @param id the ID of the channel
     * @param title the title of the channel
     * @param description the description of the channel
     * @param thumbnailUrl the URL of the channel's thumbnail
     * @param channelUrl the URL of the channel
     * @param subscriberCount the number of subscribers of the channel
     * @param videoCount the number of videos in the channel
     * @param viewCount the number of views of the channel
     * @param country the country of the channel
     * @param recentVideos the list of recent videos of the channel
     */
    public Channel(String id, String title, String description, String thumbnailUrl, String channelUrl, long subscriberCount, long videoCount, long viewCount, String country, List<Video> recentVideos){
        this.id = id;
        this.title = title;
        this.description = description;
        this.thumbnailUrl = thumbnailUrl;
        this.channelUrl = channelUrl;
        this.subscriberCount =  subscriberCount;
        this.videoCount = videoCount;
        this.viewCount = viewCount;
        this.country = country;
        this.recentVideos = recentVideos;
    }

    /**
     * Returns the ID of the channel.
     *
     * @return the ID of the channel
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the title of the channel.
     *
     * @return the title of the channel
     */
    public String getTitle(){
        return title;
    }

    /**
     * Returns the description of the channel.
     *
     * @return the description of the channel
     */
    public String getDescription() {
        return description;
    }

    /**
     * Returns the URL of the channel's thumbnail.
     *
     * @return the URL of the channel's thumbnail
     */
    public String getThumbnailUrl() {
        return thumbnailUrl;
    }

    /**
     * Returns the URL of the channel.
     *
     * @return the URL of the channel
     */
    public String getChannelUrl() {
        return channelUrl;
    }

    /**
     * Returns the number of subscribers of the channel.
     *
     * @return the number of subscribers of the channel
     */
    public long getSubscriberCount() {
        return subscriberCount;
    }

    /**
     * Returns the number of videos in the channel.
     *
     * @return the number of videos in the channel
     */
    public long getVideoCount() {
        return videoCount;
    }

    /**
     * Returns the number of views of the channel.
     *
     * @return the number of views of the channel
     */
    public long getViewCount() {
        return viewCount;
    }

    /**
     * Returns the country of the channel.
     *
     * @return the country of the channel
     */
    public String getCountry() {
        return country;
    }

    /**
     * Returns the list of recent videos of the channel.
     *
     * @return the list of recent videos of the channel
     */
    public List<Video> getRecentVideos() {
        return recentVideos;
    }

}