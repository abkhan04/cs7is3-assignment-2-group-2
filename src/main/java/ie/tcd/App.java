package ie.tcd;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.analysis.en.EnglishAnalyzer;
import org.apache.lucene.search.similarities.BM25Similarity;
import org.apache.lucene.search.similarities.Similarity;

public class App {
    // Directory where the search index will be saved
//    private static String INDEX_DIRECTORY = "data/index";
    private static String INDEX_DIRECTORY = "data/index";

    // File where the collection is stored
    private static String ZIP_PATH = "data/collection.zip";

    // File where the topics are stored
    private static String TOPIC_PATH = "data/topics.txt";

    public static void main(String[] args) throws IOException {
        // Add more analyzers here
        Map<String, Analyzer> analyzers = new LinkedHashMap<>();

        // seperate analysers
        analyzers.put("standard", new StandardAnalyzer());
        analyzers.put("english", new EnglishAnalyzer());
        analyzers.put("stopwords_only", new CustomAnalyser(true, false));
        analyzers.put("porter_stemming", new CustomAnalyser(true, true));

        // Add more models here
        Map<String, Similarity> models = new LinkedHashMap<>();
        models.put("bm25", new BM25Similarity());

        // This loops through each analyzer-model pair and assigns a run name to each pair
        for (Map.Entry<String, Analyzer> a : analyzers.entrySet()) {
            for (Map.Entry<String, Similarity> m : models.entrySet()) {
                String runName = a.getKey() + "_" + m.getKey();

                // Create a separate index directory for each analyser
                String indexPath = INDEX_DIRECTORY + "_" + a.getKey();
                System.out.println("Running " + runName);

                Index.createIndex(a.getValue(), m.getValue(), indexPath, ZIP_PATH);

                // I disabled this TEMPORARILY so I can check the index creation, otherwise doesn't build - Hanna
                QueryIndex.search(a.getValue(), m.getValue(), INDEX_DIRECTORY, TOPIC_PATH, runName);
            }
        }
    }
}
