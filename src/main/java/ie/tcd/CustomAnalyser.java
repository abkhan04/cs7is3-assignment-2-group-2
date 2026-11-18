
package ie.tcd;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.Tokenizer;
import org.apache.lucene.analysis.en.EnglishAnalyzer;
import org.apache.lucene.analysis.en.PorterStemFilter;
import org.apache.lucene.analysis.core.LowerCaseFilter;
import org.apache.lucene.analysis.core.StopFilter;
import org.apache.lucene.analysis.standard.StandardTokenizer;

public class CustomAnalyser extends Analyzer {

    private final boolean removeStopWords;
    private final boolean useStemming;

    public CustomAnalyser(boolean removeStopWords, boolean useStemming) {
        this.removeStopWords = removeStopWords;
        this.useStemming = useStemming;
    }

    @Override
    protected TokenStreamComponents createComponents(String fieldName) {

        Tokenizer tokenizer = new StandardTokenizer();

        TokenStream stream = new LowerCaseFilter(tokenizer);

        if (removeStopWords) {
            stream = new StopFilter(
                    stream,
                    EnglishAnalyzer.ENGLISH_STOP_WORDS_SET
            );
        }

        if (useStemming) {
            stream = new PorterStemFilter(stream);
        }

        return new TokenStreamComponents(tokenizer, stream);
    }
}
