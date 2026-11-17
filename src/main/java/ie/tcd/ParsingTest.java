package ie.tcd;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ParsingTest {

    public static void main(String[] args) {

        String record = """
            <DOCNO> LA011490-0140 </DOCNO>
            <HEADLINE>
            <P>
            SMALL-TIME BREWERIES IN SAN DIEGO TAP INTO TREND OF DESIGNER SUDS
            </P>
            </HEADLINE>
            """;

        Pattern pattern = Pattern.compile(
                "<HEADLINE>(.*?)</HEADLINE>",
                Pattern.DOTALL
        );

        Matcher matcher = pattern.matcher(record);

        if (matcher.find()) {
            String title = matcher.group(1)
                    .replaceAll("<[^>]+>", " ")
                    .replaceAll("\\s+", " ")
                    .trim();

            System.out.println("Extracted title: " + title);
        } else {
            System.out.println("No headline found");
        }
    }
}
