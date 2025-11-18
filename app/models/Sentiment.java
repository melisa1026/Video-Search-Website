package models;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


/**
 * The Sentiment class provides static methods to retrieve lists of words
 * associated with happy and sad sentiments.
 *
 * @author Saumya, Salma, Melisa, Mahim
 */
public class Sentiment {

    // List of words associated with happy sentiments
    private static List<String> happyWords = new ArrayList<String>(Arrays.asList("amazing",
            "great", "good", "happy", "glad", "lucky", "amazing",
            "wow", "luckily", "like", "fortunately", "love", "fun",
            "awesome", "funny", "silly", "quirky", "lol", "fantastic",
            "lovely", "epic", "cool", "thank", "thanks", "grateful",
            "cute", "sweet", "laugh", "laughs", "laughed", "yes", "enjoy",
            "excited", "excite", "exciting", "yay", "super", "proud",
            "favourite", "hightlight"
    ));

    // List of words associated with sad sentiments
    private static List<String> sadWords = new ArrayList<String>(Arrays.asList("horrible",
            "sad", "unfortunately", "sorry", "heartbreaking", "tragic", "pain",
            "painful", "emotional", "warning", "cry", "cried", "crying",
            "loss", "lost", "no", "hurt", "lonely", "alone", "help", "rip",
            "struggle", "struggled", "struggling", "fail", "failure", "hurts", "hurting",
            "afraid", "scared", "scare", "scary", "dislike", "ew", "eww", "gross"
    ));


    /**
     * Retrieves the list of happy words.
     *
     * @return a list of words associated with happy sentiments
     */
    public static List<String> getHappyWords() { return happyWords; }

    /**
     * Retrieves the list of sad words.
     *
     * @return a list of words associated with sad sentiments
     */
    public static List<String> getSadWords() { return sadWords; }
}
