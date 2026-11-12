package ie.tcd;

import java.io.IOException;
import java.nio.file.Paths;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.similarities.Similarity;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

public class Query {
    public static void search(Analyzer analyzer, Similarity similarity, String indexPath, String topicPath, String runName) throws IOException {
        // Get the index on disk
        Directory directory = FSDirectory.open(Paths.get(indexPath));
        DirectoryReader reader = DirectoryReader.open(directory);

        // Set up searcher
        IndexSearcher searcher = new IndexSearcher(reader);
        searcher.setSimilarity(similarity);

        



        // Close directory
        directory.close();

    }
}
