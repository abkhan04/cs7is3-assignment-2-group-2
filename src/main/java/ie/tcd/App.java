package ie.tcd;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.analysis.en.EnglishAnalyzer;
import org.apache.lucene.search.similarities.AfterEffectL;
import org.apache.lucene.search.similarities.BM25Similarity;
import org.apache.lucene.search.similarities.BasicModelIne;
import org.apache.lucene.search.similarities.ClassicSimilarity;
import org.apache.lucene.search.similarities.DFRSimilarity;
import org.apache.lucene.search.similarities.LMDirichletSimilarity;
import org.apache.lucene.search.similarities.NormalizationH2;
import org.apache.lucene.search.similarities.Similarity;

public class App {
    // Directory where the search index will be saved
    private static String INDEX_DIRECTORY = "data/index";

    // File where the collection is stored
    private static String ZIP_PATH = "data/collection.zip";

    // File where the topics are stored
    private static String TOPIC_PATH = "data/topics.txt";

    public static void main(String[] args) throws IOException {
        // Analysers (one index each). Only "english" is enabled for now because indexing is slow.
        Map<String, Analyzer> analyzers = new LinkedHashMap<>();
        // analyzers.put("standard", new StandardAnalyzer());
        analyzers.put("english", new EnglishAnalyzer());
        // analyzers.put("stopwords_only", new CustomAnalyser(true, false));
        // analyzers.put("porter_stemming", new CustomAnalyser(true, true));

        // Retrieval models
        Map<String, Similarity> models = new LinkedHashMap<>();
        models.put("bm25", new BM25Similarity(1.2f, 0.75f));
        models.put("vsm", new ClassicSimilarity());
        models.put("lmdirichlet", new LMDirichletSimilarity(2000f));
        models.put("dfr", new DFRSimilarity(new BasicModelIne(), new AfterEffectL(), new NormalizationH2(1.0f)));

        for (Map.Entry<String, Analyzer> a : analyzers.entrySet()) {
            String indexPath = INDEX_DIRECTORY + "_" + a.getKey();

            // Build the index only if it does not exist yet
            if (new File(indexPath).isDirectory()) {
                System.out.println("Index " + indexPath + " already exists, skipping indexing");
            } else {
                System.out.println("Building index " + indexPath);
                Index.createIndex(a.getValue(), new BM25Similarity(), indexPath, ZIP_PATH);
            }

            // Search the index with every model
            for (Map.Entry<String, Similarity> m : models.entrySet()) {
                String runName = a.getKey() + "_" + m.getKey();
                System.out.println("Running " + runName);
                QueryIndex.search(a.getValue(), m.getValue(), indexPath, TOPIC_PATH, runName);
            }
        }
    }
}
