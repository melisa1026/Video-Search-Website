package models;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static scala.collection.immutable.List.*;

/**
 * The Video class represents a video with various attributes such as title, URL, channel information, description, thumbnail URL, sentiment, tags, and ID.
 * It provides methods to retrieve and manipulate these attributes.
 *
 * @author Saumya, Salma, Melisa, Mahim
 */

public class Video {
    private String title;
    private String videoUrl;      // URL to the video
    private String channelTitle;
    private String channelUrl;    // URL to the channel
    private String description;
    private String thumbnailUrl;  // URL to the video thumbnail
    
    private String sentiment;
    private List<String> tagsUrl;       // URL for video tags

    private String id;

    private List<String> tags;

    /**
     * Constructs a new Video object with the following attributes.
     *
     * @param title the title of the video
     * @param videoUrl the URL of the video
     * @param channelTitle the title of the channel
     * @param channelUrl the URL of the channel
     * @param description the description of the video
     * @param thumbnailUrl the URL of the video thumbnail
     * @param tagsUrl the URL for video tags
     */
    public Video(String title, String videoUrl, String channelTitle, String channelUrl, String description, String thumbnailUrl, List<String> tagsUrl) {

        this.title = title;
        this.videoUrl = videoUrl;
        this.channelTitle = channelTitle;
        this.channelUrl = channelUrl;
        this.description = description;
        this.thumbnailUrl = thumbnailUrl;
        this.tagsUrl = tagsUrl;
        this.tags = List.of(); // Initialize with an empty list
    }

    /**
     * Constructs a new Video object with the following attributes.
     *
     * @param title the title of the video
     * @param videoUrl the URL of the video
     * @param channelTitle the title of the channel
     * @param channelUrl the URL of the channel
     * @param description the description of the video
     * @param thumbnailUrl the URL of the video thumbnail
     */
    public Video(String title, String videoUrl, String channelTitle, String channelUrl, String description, String thumbnailUrl) {

        this.title = title;
        this.videoUrl = videoUrl;
        this.channelTitle = channelTitle;
        this.channelUrl = channelUrl;
        this.description = description;
        this.thumbnailUrl = thumbnailUrl;
        this.tags = List.of(); // Initialize with an empty list
    }

    /**
     * Retrieves the ID of the video from its URL.
     *
     * @return the video ID if found, otherwise an empty string
     */
    public String getId(){
        String youtubePattern = "^(?:https?://)?(?:www\\.)?(?:youtube\\.com/watch\\?v=|youtu.be/|youtube.com/embed/)([a-zA-Z0-9_-]{11})";
        Pattern compiledPattern = Pattern.compile(youtubePattern);
        Matcher matcher = compiledPattern.matcher(videoUrl);

        if (matcher.find()) {
            this.id = matcher.group(1);  // Return the video ID
            return id;
        } else {
            return "";  // Return null if no match is found
        }
    }

    /**
     * Retrieves the title of the video.
     *
     * @return the title of the video
     */
    public String getTitle() { return title; }

    /**
     * Retrieves the description of the video.
     *
     * @return the description of the video
     */
    public String getDescription() { return description; }

    /**
     * Retrieves the URL of the video thumbnail.
     *
     * @return the URL of the video thumbnail
     */
    public String getThumbnailUrl() { return thumbnailUrl; }

    /**
     * Retrieves the URL of the video.
     *
     * @return the URL of the video
     */
    public String getVideoUrl() { return videoUrl; }

    /**
     * Retrieves the title of the channel.
     *
     * @return the title of the channel
     */
    public String getChannelTitle() { return channelTitle; }

    /**
     * Retrieves the URL of the channel.
     *
     * @return the URL of the channel
     */
    public String getChannelUrl() { return channelUrl; }

    /**
     * Retrieves the URLs for video tags.
     *
     * @return the URLs for video tags
     */
    public List<String> getTagsUrl() { return tagsUrl; }

    /**
     * Retrieves the list of tag links by removing whitespace from each tag.
     *
     * @return the list of tag links
     */
    public List<String> getTagLinks() {
        return tags.stream().map(tag ->tag.replaceAll("\\s+", ""))
                .collect(Collectors.toList());
    }

    /**
     * Sets the list of tags for the video.
     *
     * @param tags the list of tags to set
     */
    public void setTags(List<String> tags) {
        this.tags = tags;
    }
}
