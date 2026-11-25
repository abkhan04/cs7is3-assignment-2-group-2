package ie.tcd;
import java.io.FileReader;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.apache.lucene.analysis.en.EnglishAnalyzer;
import org.apache.lucene.search.similarities.BM25Similarity;
import org.apache.lucene.search.similarities.DFRSimilarity;
import org.apache.lucene.search.similarities.BasicModelIne;
import org.apache.lucene.search.similarities.AfterEffectL;
import org.apache.lucene.search.similarities.NormalizationH2;
import org.apache.lucene.search.similarities.Similarity;

public class WeightedExperiment {
    private static File prepareEvaluationRun(String runName)
        throws IOException {

        File originalRun = new File(
                OUTPUT_DIR, runName + ".trec");

        File evaluationDirectory = new File(
                RESULTS_DIR, "evaluation_runs");

        evaluationDirectory.mkdirs();

        File evaluationRun = new File(
                evaluationDirectory, runName + ".trec");

        // Get every topic ID present in the qrels.
        Set<String> judgedTopics = new TreeSet<>();

        try (BufferedReader reader =
                new BufferedReader(new FileReader(QRELS_PATH))) {

            String line;

            while ((line = reader.readLine()) != null) {

                String[] parts = line.trim().split("\\s+");

                if (parts.length >= 4) {
                    judgedTopics.add(parts[0]);
                }
            }
        }

        List<String> evaluationLines = new ArrayList<>();

        Set<String> retrievedTopics = new HashSet<>();

        // Read the genuine retrieval results.
        try (BufferedReader reader =
                new BufferedReader(new FileReader(originalRun))) {

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] parts = line.trim().split("\\s+");

                String queryId = parts[0];

                // Ignore topics that aren't covered by the qrels.
                if (!judgedTopics.contains(queryId)) {
                    continue;
                }

                evaluationLines.add(line);
                retrievedTopics.add(queryId);
            }
        }

        // Represent topics with no retrieved documents.
        // This marker is evaluation-only, not a genuine document.
        for (String queryId : judgedTopics) {

            if (!retrievedTopics.contains(queryId)) {

                evaluationLines.add(
                        queryId + " Q0 __NO_RESULTS__ 1 0.000000 " + runName);
            }
        }

        // Sort by query ID and then rank.
        evaluationLines.sort((a, b) -> {

            String[] first = a.split("\\s+");
            String[] second = b.split("\\s+");

            int queryComparison = Integer.compare(
                    Integer.parseInt(first[0]),
                    Integer.parseInt(second[0]));

            if (queryComparison != 0) {
                return queryComparison;
            }

            return Integer.compare(
                    Integer.parseInt(first[3]),
                    Integer.parseInt(second[3]));
        });

        // Write the evaluation-only run.
        try (PrintWriter writer =
                new PrintWriter(evaluationRun)) {

            for (String line : evaluationLines) {
                writer.println(line);
            }
        }

        return evaluationRun;
    }
    private static final float[] WEIGHTS = {0f, 0.5f, 1f, 2f, 3f};

    private static final String INDEX_PATH = "data/index_english";
    private static final String TOPIC_PATH = "data/topics.txt";
    private static final String QRELS_PATH = "data/qrels.txt";
    private static final String TREC_EVAL = "./trec_eval/trec_eval";

    private static final String OUTPUT_DIR = "data/weighted_experiments";
    private static final String RESULTS_DIR = "data/weighting_results";

    private record Result(
            String model,
            float titleWeight,
            float descriptionWeight,
            float narrativeWeight,
            double map,
            double precision,
            double ndcg) {
    }

    public static void main(String[] args) throws Exception {

        new File(OUTPUT_DIR).mkdirs();
        new File(RESULTS_DIR).mkdirs();

        List<Result> results = new ArrayList<>();

        try (EnglishAnalyzer analyzer = new EnglishAnalyzer()) {

            Similarity[] similarities = {
                    new BM25Similarity(1.2f, 0.75f),
                    new DFRSimilarity(
                            new BasicModelIne(),
                            new AfterEffectL(),
                            new NormalizationH2(1.0f))
            };

            String[] modelNames = {"bm25", "dfr"};

            int experimentNumber = 0;

            for (int modelIndex = 0; modelIndex < similarities.length; modelIndex++) {

                Similarity similarity = similarities[modelIndex];
                String modelName = modelNames[modelIndex];

                System.out.println("\nRunning " + modelName.toUpperCase() + " experiments");

                for (float title : WEIGHTS) {
                    for (float description : WEIGHTS) {
                        for (float narrative : WEIGHTS) {

                            // Ignore combinations where every component is disabled.
                            if (title == 0 && description == 0 && narrative == 0) {
                                continue;
                            }

                            experimentNumber++;

                            String runName = String.format(
                                    Locale.ROOT,
                                    "english_%s_t%.1f_d%.1f_n%.1f",
                                    modelName, title, description, narrative);

                            System.out.println(
                                    "Experiment " + experimentNumber + ": " + runName);

                            QueryIndex.searchWeighted(
                                    analyzer,
                                    similarity,
                                    INDEX_PATH,
                                    TOPIC_PATH,
                                    runName,
                                    title,
                                    description,
                                    narrative);

                            double[] metrics = evaluate(runName);

                            results.add(new Result(
                                    modelName,
                                    title,
                                    description,
                                    narrative,
                                    metrics[0],
                                    metrics[1],
                                    metrics[2]));
                        }
                    }
                }
            }
        }

        saveResults(results);

        System.out.println("\nAll experiments completed.");
        System.out.println("Results saved in " + RESULTS_DIR);
    }

    private static double[] evaluate(String runName)
        throws IOException, InterruptedException {

        File evaluationRun = prepareEvaluationRun(runName);
        
        ProcessBuilder processBuilder = new ProcessBuilder(
                TREC_EVAL,
                "-m", "map",
                "-m", "P.10",
                "-m", "ndcg_cut.10",
                QRELS_PATH,
                evaluationRun.getAbsolutePath());

        processBuilder.redirectErrorStream(true);

        Process process = processBuilder.start();

        double map = 0;
        double precision = 0;
        double ndcg = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {

            String line;

            while ((line = reader.readLine()) != null) {

                String[] parts = line.trim().split("\\s+");

                if (parts.length < 3) {
                    continue;
                }

                // Only process the three metrics we need.
                switch (parts[0]) {

                    case "map" ->
                            map = Double.parseDouble(parts[parts.length - 1]);

                    case "P_10" ->
                            precision = Double.parseDouble(parts[parts.length - 1]);

                    case "ndcg_cut_10" ->
                            ndcg = Double.parseDouble(parts[parts.length - 1]);

                    default -> {
                        // Ignore headers and unrelated output.
                    }
                }
            }
        }

        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new IOException("trec_eval failed for " + runName);
        }

        return new double[]{map, precision, ndcg};
    }

    private static void saveResults(List<Result> results)
            throws IOException {

        results.sort(Comparator.comparingDouble(Result::map).reversed());

        File csvFile = new File(RESULTS_DIR, "weighting_results.csv");

        try (PrintWriter writer = new PrintWriter(new FileWriter(csvFile))) {

            writer.println(
                    "Rank,Model,Title Weight,Description Weight,Narrative Weight,MAP,P@10,NDCG@10");

            int rank = 1;

            for (Result result : results) {

                writer.printf(
                        Locale.ROOT,
                        "%d,%s,%.1f,%.1f,%.1f,%.6f,%.6f,%.6f%n",
                        rank++,
                        result.model(),
                        result.titleWeight(),
                        result.descriptionWeight(),
                        result.narrativeWeight(),
                        result.map(),
                        result.precision(),
                        result.ndcg());
            }
        }

        // Also create a shorter summary containing the best 20 experiments.
        File summaryFile = new File(RESULTS_DIR, "weighting_summary.csv");

        try (PrintWriter writer = new PrintWriter(new FileWriter(summaryFile))) {

            writer.println(
                    "Rank,Model,Title Weight,Description Weight,Narrative Weight,MAP,P@10,NDCG@10");

            int limit = Math.min(20, results.size());

            for (int i = 0; i < limit; i++) {

                Result result = results.get(i);

                writer.printf(
                        Locale.ROOT,
                        "%d,%s,%.1f,%.1f,%.1f,%.6f,%.6f,%.6f%n",
                        i + 1,
                        result.model(),
                        result.titleWeight(),
                        result.descriptionWeight(),
                        result.narrativeWeight(),
                        result.map(),
                        result.precision(),
                        result.ndcg());
            }
        }
    }
}