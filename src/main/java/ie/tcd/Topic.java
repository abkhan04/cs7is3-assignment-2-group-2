package ie.tcd;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public record Topic(String id, String title, String description, String narrative) {

    public static List<Topic> getTopics(String topicPath) throws IOException {
        List<Topic> topics = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(topicPath))) {
            String line;

            String currentId = "";
            String currentTitle = "";
            StringBuilder currentDesc = new StringBuilder();
            StringBuilder currentNarr = new StringBuilder();

            String currentTag = "";

            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                if (line.startsWith("<top>")) {
                    currentId = "";
                    currentTitle = "";
                    currentDesc.setLength(0);
                    currentNarr.setLength(0);
                    currentTag = "";

                } else if (line.startsWith("<num>")) {
                    currentId = line.replace("<num>", "")
                            .replace("Number:", "").trim();

                } else if (line.startsWith("<title>")) {
                    currentTitle = line.replace("<title>", "").trim();

                } else if (line.startsWith("<desc>")) {
                    currentTag = "desc";
                    String descText = line.replace("<desc>", "")
                            .replace("Description:", "").trim();
                    currentDesc.append(descText).append(" ");

                } else if (line.startsWith("<narr>")) {
                    currentTag = "narr";
                    String narrText = line.replace("<narr>", "")
                            .replace("Narrative:", "").trim();
                    currentNarr.append(narrText).append(" ");

                } else if (line.startsWith("</top>")) {
                    topics.add(new Topic(
                            currentId,
                            currentTitle,
                            currentDesc.toString().trim(),
                            currentNarr.toString().trim()
                    ));

                } else {
                    if (currentTag.equals("desc")) {
                        currentDesc.append(line).append(" ");
                    } else if (currentTag.equals("narr")) {
                        currentNarr.append(line).append(" ");
                    }
                }
            }
        }

        return topics;
    }

    // Clean the title independently.
    public static String cleanTitle(Topic topic) {
        return cleanText(topic.title());
    }

    // Clean the description independently.
    public static String cleanDescription(Topic topic) {
        return cleanText(topic.description());
    }

    // Preserve your existing narrative filtering rules.
    public static String cleanNarrative(Topic topic) {
        StringBuilder query = new StringBuilder();

        String[] sentences = topic.narrative().split("\\.");

        for (String sentence : sentences) {
            String lower = sentence.toLowerCase();

            if (!lower.contains("not relevant")
                    && !lower.contains("irrelevant")
                    && !lower.contains("not be relevant")) {

                String cleanSentence = sentence.replaceAll(
                        "(?i)(a relevant document will|a relevant document must|a relevant document|find documents that|documents discussing|to be relevant)",
                        ""
                );

                query.append(cleanSentence).append(" ");
            }
        }

        return cleanText(query.toString());
    }

    // Remove punctuation and unnecessary whitespace.
    private static String cleanText(String text) {
        return text.replaceAll("[^a-zA-Z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    // Retain the original query-building method for baseline comparisons.
    public static String buildAdvancedQuery(Topic topic) {
        return cleanTitle(topic) + " "
                + cleanTitle(topic) + " "
                + cleanDescription(topic) + " "
                + cleanNarrative(topic);
    }

    public static void main(String[] args) {
        try {
            List<Topic> parsedTopics = getTopics("data/topics.txt");

            for (Topic topic : parsedTopics) {
                System.out.println("ID: " + topic.id());
                System.out.println("Title: " + cleanTitle(topic));
                System.out.println("Description: " + cleanDescription(topic));
                System.out.println("Narrative: " + cleanNarrative(topic));
                System.out.println("----------------------------------------");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}