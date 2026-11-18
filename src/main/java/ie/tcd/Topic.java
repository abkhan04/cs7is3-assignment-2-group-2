package ie.tcd;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public record Topic(String id, String title, String description, String narrative) {
    
    public static List<Topic> getTopics(String topicPath) throws IOException {
        List<Topic> topics = new ArrayList<>();
        BufferedReader br = new BufferedReader(new FileReader(topicPath));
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
                currentId = line.replace("<num>", "").replace("Number:", "").trim();
                
            } else if (line.startsWith("<title>")) {
                currentTitle = line.replace("<title>", "").trim();
                
            } else if (line.startsWith("<desc>")) {
                currentTag = "desc";
                String descText = line.replace("<desc>", "").replace("Description:", "").trim();
                currentDesc.append(descText).append(" ");
                
            } else if (line.startsWith("<narr>")) {
                currentTag = "narr";
                String narrText = line.replace("<narr>", "").replace("Narrative:", "").trim();
                currentNarr.append(narrText).append(" ");
                
            } else if (line.startsWith("</top>")) {
                topics.add(new Topic(currentId, currentTitle, currentDesc.toString().trim(), currentNarr.toString().trim()));
                
            } else {
                if (currentTag.equals("desc")) {
                    currentDesc.append(line).append(" ");
                } else if (currentTag.equals("narr")) {
                    currentNarr.append(line).append(" ");
                }
            }
        }
        br.close();
        return topics;
    }

    public static String buildAdvancedQuery(Topic t) {
        StringBuilder query = new StringBuilder();

        // Duplicating the title to give core keywords more weight
        query.append(t.title()).append(" ").append(t.title()).append(" ");
        query.append(t.description()).append(" ");

        // Split narrative by sentences to evaluate constraints
        String[] sentences = t.narrative().split("\\.");
        
        for (String sentence : sentences) {
            String lower = sentence.toLowerCase();
            
            // Throw away any entire sentence that contains negative rules
            if (!lower.contains("not relevant") && !lower.contains("irrelevant") && !lower.contains("not be relevant")) {
                
                // Strip out standard TREC boilerplate words
                String cleanSentence = sentence.replaceAll("(?i)(a relevant document will|a relevant document must|a relevant document|find documents that|documents discussing|to be relevant)", "");
                query.append(cleanSentence).append(" ");
            }
        }

        // Strip punctuation so Lucene QueryBuilder does not crash
        return query.toString().replaceAll("[^a-zA-Z0-9\\s]", " ").replaceAll("\\s+", " ").trim();
    }

    // Sandbox Main Method
    public static void main(String[] args) {
        try {
            List<Topic> parsedTopics = Topic.getTopics("data/topics.txt"); 
            for (Topic t : parsedTopics) {
                System.out.println("ID: " + t.id());
                System.out.println("Advanced Query: " + buildAdvancedQuery(t));
                System.out.println("--------------------------------------------------");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
