package ie.tcd;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

public class IndexTest {

    public static void main(String[] args) throws IOException {

        String[] indexPaths = {
                "data/index_standard",
                "data/index_english",
                "data/index_stopwords_only",
                "data/index_porter_stemming"
        };

        // expected count
        int expectedDocuments = 528159;

        // testing each index separately
        for (String indexPath : indexPaths) {

            System.out.println();
            System.out.println("Checking index: " + indexPath);
            System.out.println();

            Map<String, Integer> documentCounts = new LinkedHashMap<>();
            Map<String, Integer> missingTitles = new LinkedHashMap<>();

            int printedMissingTitles = 0;

            try (Directory directory = FSDirectory.open(Paths.get(indexPath));
                 DirectoryReader reader = DirectoryReader.open(directory)) {

                int totalDocuments = reader.numDocs();

                System.out.println("Total documents: " + totalDocuments);

                if (totalDocuments == expectedDocuments) {
                    System.out.println("Document count: PASS");
                } else {
                    System.out.println("Document count: FAIL");
                }

                // check all docs
                for (int i = 0; i < reader.maxDoc(); i++) {

                    Document doc = reader.storedFields().document(i);

                    String id = doc.get("id");
                    String title = doc.get("title");
                    String source = doc.get("source");

                    // count docs by source
                    documentCounts.merge(source, 1, Integer::sum);

                    // check missing doc ids
                    if (id == null || id.isBlank()) {
                        System.out.println(
                                "WARNING: Missing document ID at Lucene doc " + i
                        );
                    }

                    // count missing titles
                    if (title == null || title.isBlank()) {

                        missingTitles.merge(source, 1, Integer::sum);

                        if ("LA_TIMES".equals(source)
                                && printedMissingTitles < 5) {

                            System.out.println(
                                    "LA Times missing title: " + id
                            );

                            printedMissingTitles++;
                        }
                    }

                    if ("LA011490-0140".equals(id)) {
                        System.out.println(
                                "CHECK TITLE (LA011490-0140): " + title
                        );
                    }

                    if ("LA090990-0122".equals(id)) {
                        System.out.println(
                                "CHECK TITLE (LA090990-0122): " + title
                        );
                    }
                }

                // score summary
                System.out.println("\nSOURCE SUMMARY");

                for (String source : documentCounts.keySet()) {

                    System.out.println("\nSource: " + source);

                    System.out.println(
                            "Documents: " + documentCounts.get(source)
                    );

                    System.out.println(
                            "Missing titles: " +
                                    missingTitles.getOrDefault(source, 0)
                    );
                }

                System.out.println("\nFinished checking: " + indexPath);
            }
        }

        System.out.println("\nAll index checks completed.");
    }
}
