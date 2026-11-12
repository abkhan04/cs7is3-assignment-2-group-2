package ie.tcd;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.StoredFields;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.search.similarities.Similarity;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.apache.lucene.util.QueryBuilder;

public class QueryIndex {
    public static void search(Analyzer analyzer, Similarity similarity, String indexPath, String topicPath, String runName) throws IOException {
        // Get the index on disk
        Directory directory = FSDirectory.open(Paths.get(indexPath));
        DirectoryReader reader = DirectoryReader.open(directory);

        // Set up searcher
        IndexSearcher searcher = new IndexSearcher(reader);
        searcher.setSimilarity(similarity);

        StoredFields stored = searcher.storedFields();
        QueryBuilder builder = new QueryBuilder(analyzer);

        List<Topic> topics = Topic.getTopics(topicPath);

        try (PrintWriter out = new PrintWriter("data/results/" + runName + ".trec")) {
            for (Topic topic : topics) {
                // TODO: Build query, search more, and output results correctly
                Query query = builder.createBooleanQuery("content", "behavioral genetics");
                TopDocs hits = searcher.search(query, 10);

                int rank = 1;

                for (ScoreDoc sd : hits.scoreDocs)
                {
                    String docno = stored.document(sd.doc).get("id");
                    out.printf(Locale.ROOT, "%s Q0 %s %d %.6f %s%n", query, docno, rank++, sd.score, runName);
                }
            }
        }

        // Close directory
        directory.close();

    }
}
