package ie.tcd;

import java.io.IOException;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.analysis.en.EnglishAnalyzer;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;

public class AnalyserTest {

    public static void main(String[] args) throws IOException {

        String text = "The runners were running and connected to different networks";

        testAnalyzer("Standard", new StandardAnalyzer(), text);
        testAnalyzer("English", new EnglishAnalyzer(), text);
        testAnalyzer("Stopwords Only", new CustomAnalyser(true, false), text);
        testAnalyzer("Porter Stemming", new CustomAnalyser(true, true), text);
    }

    private static void testAnalyzer(
            String name,
            Analyzer analyzer,
            String text) throws IOException {

        try (analyzer; TokenStream stream = analyzer.tokenStream("content", text)) {

            CharTermAttribute term = stream.addAttribute(CharTermAttribute.class);

            stream.reset();

            System.out.print(name + ": ");

            while (stream.incrementToken()) {
                System.out.print(term.toString() + " ");
            }

            stream.end();
            System.out.println();
        }
    }
}
