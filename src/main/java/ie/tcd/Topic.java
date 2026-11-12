package ie.tcd;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

record Topic(String id, String title, String description, String narrative) {
    static List<Topic> getTopics(String topicPath) throws IOException {
        List<Topic> topics = new ArrayList<Topic>();

        // TODO: parse topics

        return topics;
    }
}
