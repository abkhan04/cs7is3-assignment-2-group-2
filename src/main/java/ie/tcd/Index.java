package ie.tcd;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.search.similarities.Similarity;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.document.Field;
import java.util.regex.Matcher;

public class Index {
    public static void createIndex(Analyzer analyzer, Similarity similarity, String indexPath, String zipPath) throws IOException {
        // Create new index
        IndexWriterConfig config = new IndexWriterConfig(analyzer)
                .setOpenMode(IndexWriterConfig.OpenMode.CREATE)
                .setSimilarity(similarity);

        // Store index on disk
        Directory directory = FSDirectory.open(Paths.get(indexPath));
        IndexWriter writer = new IndexWriter(directory, config);

        // Read files directly from the zip file
        //
        // For each Source (fbis, fr94, ft, latimes), index those documents
        // This will help us focus on parsing one type of document
        try (ZipFile zip = new ZipFile(zipPath)) {
            for (Source source : Source.values()) {
                List<ZipEntry> files = new ArrayList<>();

                // zip.entries() gives us all the files in the zip file
                for (ZipEntry entry : Collections.list(zip.entries())) {
                    if (source.contains(entry)) {
                        files.add(entry);
                    }
                }

                for (ZipEntry file : files) {
                    indexFile(zip, file, source, writer);
                }
                // check progress print
                System.out.println("Finished processing source: " + source.name());
            }
        }
        writer.commit();

        System.out.println("Total indexed documents: " + writer.getDocStats().numDocs);

        // Commit changes and close everything
        writer.close();
        directory.close();
    }

    private static void indexFile(ZipFile zip, ZipEntry file, Source source, IndexWriter writer) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(zip.getInputStream(file)))) {
            StringBuilder record = null;
            String line;

            while ((line = reader.readLine()) != null) {
                switch (line.strip()) {
                    case "<DOC>" -> {
                        if (record != null) {
                            throw new IOException("Opening <DOC> without a closing </DOC>");
                        }

                        record = new StringBuilder();
                    }
                    case "</DOC>" -> {
                        if (record == null) {
                            throw new IOException("Closing </DOC> without an opening <DOC>");
                        }

                        indexDocument(record, source, writer);
                        record = null;
                    }
                    default -> {
                        if (record != null) {
                            record.append(line).append('\n');
                        }
                    }
                }
            }
        }
    }

    private static void indexDocument(CharSequence record, Source source, IndexWriter writer) throws IOException {
        // extract the document identifier
        String docNo = extractAllFields(record, fieldPattern("DOCNO"));

        // skip documents with no identifer
        if (docNo.isEmpty()) {
            return;
        }

        // extract title
        String title = extractField(record, source.titleField);

        // extract article content
        String content = extractField(record, fieldPattern("TEXT"));

        // this is needed as not every doc has a TEXT field, some have GRAPHIC (LA TIMES)
        if (content.isBlank()) {
            content = extractAllFields(record, fieldPattern("GRAPHIC"));
        }

        title = cleanText(title);
        content = cleanText(content);

        // Create the Lucene document
        Document document = new Document();

        // doc identifier
        document.add(new StringField("id", docNo, Field.Store.YES));

        // article title
        document.add(new TextField("title", title, Field.Store.YES));

        // article body
        document.add(new TextField("content", content, Field.Store.NO));

        // doc source
        document.add(new StringField("source", source.name(), Field.Store.YES));

        writer.addDocument(document);
    }

    private static Pattern fieldPattern(String tag) {
        return Pattern.compile("<" + tag + ">(.*?)</" + tag + ">", Pattern.DOTALL);
    }

    private static String extractField(CharSequence record, Pattern pattern) {
        // this combines multiple TEXT fields in a doc into a single TEXT field
        Matcher matcher = pattern.matcher(record);

        if (matcher.find()) {
            return matcher.group(1).strip();
        }

        return "";
    }

    private static String extractAllFields(CharSequence record, Pattern pattern) {
        // this is for multiple occurrences
        Matcher matcher = pattern.matcher(record);
        StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            result.append(matcher.group(1)).append(" ");
        }

        return result.toString().trim();
    }

    private enum Source {
        FT("ft", "HEADLINE"),
        FR94("fr94", "DOCTITLE"),
        FBIS("fbis", "TI"),
        LA_TIMES("latimes", "HEADLINE");

        private final String folder;
        private final Pattern titleField;

        Source(String folder, String titleTag) {
            this.folder = folder;
            this.titleField = fieldPattern(titleTag);
        }

        private boolean contains(ZipEntry file) {
            String name = file.getName();
            return !file.isDirectory() && name.startsWith("Assignment Two/" + folder + "/");
        }
    }

    private static String cleanText(String text) {
        // cleans text from doc collection
        return text
                .replaceAll("(?s)<!--.*?-->", " ") //remove comments not part of doc
                .replace("&blank;", " ") // remove special char
                .replace("&hyph;", "-") // remove special char
                .replaceAll("<[^>]+>", " ") // remove tags
                .replaceAll("\\s+", " ") // replace white spaces and newlines
                .trim();
    }
}
