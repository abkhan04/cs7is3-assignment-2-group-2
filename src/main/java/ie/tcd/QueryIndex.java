package ie.tcd;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Set;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.StoredFields;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.search.similarities.Similarity;
import org.apache.lucene.search.BooleanClause;
import org.apache.lucene.search.BooleanQuery;
import org.apache.lucene.search.BoostQuery;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.apache.lucene.util.QueryBuilder;

public class QueryIndex {

    // Original search method retained for baseline experiments.
    public static void search(
            Analyzer analyzer,
            Similarity similarity,
            String indexPath,
            String topicPath,
            String runName) throws IOException {

        Directory directory = FSDirectory.open(Paths.get(indexPath));
        DirectoryReader reader = DirectoryReader.open(directory);

        IndexSearcher searcher = new IndexSearcher(reader);
        searcher.setSimilarity(similarity);

        StoredFields stored = searcher.storedFields();
        QueryBuilder builder = new QueryBuilder(analyzer);

        List<Topic> topics = Topic.getTopics(topicPath);

        new File("data/results").mkdirs();

        try (PrintWriter out = new PrintWriter("data/results/" + runName + ".trec")) {
            for (Topic topic : topics) {
                String searchString = Topic.buildAdvancedQuery(topic);

                Query query = builder.createBooleanQuery("content", searchString);

                if (query == null) continue;

                TopDocs hits = searcher.search(query, 1000);

                int rank = 1;
                Set<String> seenDocuments = new HashSet<>();

                for (ScoreDoc sd : hits.scoreDocs) {
                    String docId = stored.document(sd.doc).get("id");

                    if (!seenDocuments.add(docId)) continue;

                    out.printf(Locale.ROOT, "%s Q0 %s %d %.6f %s%n",
                            topic.id(), docId, rank++, sd.score, runName);
                }
            }
        }

        reader.close();
        directory.close();
    }

    // New method for independently weighting title, description and narrative.
    public static void searchWeighted(
            Analyzer analyzer,
            Similarity similarity,
            String indexPath,
            String topicPath,
            String runName,
            float titleWeight,
            float descriptionWeight,
            float narrativeWeight) throws IOException {

        Directory directory = FSDirectory.open(Paths.get(indexPath));
        DirectoryReader reader = DirectoryReader.open(directory);

        IndexSearcher searcher = new IndexSearcher(reader);
        searcher.setSimilarity(similarity);

        StoredFields stored = searcher.storedFields();
        QueryBuilder builder = new QueryBuilder(analyzer);

        List<Topic> topics = Topic.getTopics(topicPath);

        new File("data/weighted_experiments").mkdirs();

        try (PrintWriter out = new PrintWriter(
                "data/weighted_experiments/" + runName + ".trec")) {

            for (Topic topic : topics) {

                BooleanQuery.Builder combinedQuery = new BooleanQuery.Builder();

                // Build and boost the title query.
                if (titleWeight > 0) {
                    Query titleQuery = builder.createBooleanQuery(
                            "content", Topic.cleanTitle(topic));

                    if (titleQuery != null) {
                        combinedQuery.add(
                                new BoostQuery(titleQuery, titleWeight),
                                BooleanClause.Occur.SHOULD);
                    }
                }

                // Build and boost the description query.
                if (descriptionWeight > 0) {
                    Query descriptionQuery = builder.createBooleanQuery(
                            "content", Topic.cleanDescription(topic));

                    if (descriptionQuery != null) {
                        combinedQuery.add(
                                new BoostQuery(descriptionQuery, descriptionWeight),
                                BooleanClause.Occur.SHOULD);
                    }
                }

                // Build and boost the narrative query.
                if (narrativeWeight > 0) {
                    Query narrativeQuery = builder.createBooleanQuery(
                            "content", Topic.cleanNarrative(topic));

                    if (narrativeQuery != null) {
                        combinedQuery.add(
                                new BoostQuery(narrativeQuery, narrativeWeight),
                                BooleanClause.Occur.SHOULD);
                    }
                }

                BooleanQuery query = combinedQuery.build();

                if (query.clauses().isEmpty()) continue;
                
                TopDocs hits = searcher.search(query, 1000);

                int rank = 1;
                Set<String> seenDocuments = new HashSet<>();

                for (ScoreDoc sd : hits.scoreDocs) {
                    String docId = stored.document(sd.doc).get("id");

                    // Prevent duplicate document IDs in the TREC run.
                    if (!seenDocuments.add(docId)) continue;

                    out.printf(Locale.ROOT, "%s Q0 %s %d %.6f %s%n",
                            topic.id(), docId, rank++, sd.score, runName);
                }
            }
        }

        reader.close();
        directory.close();
    }
}