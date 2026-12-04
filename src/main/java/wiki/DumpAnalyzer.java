package wiki;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;

final class DumpAnalyzer {
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");

    AnalysisResult analyze(Path dumpPath) throws IOException, XMLStreamException {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty("javax.xml.stream.isSupportingExternalEntities", false);
        long articles = 0;
        WordCounter wordCounter = new WordCounter();
        long pagesSeen = 0;

        try (InputStream file = new BufferedInputStream(Files.newInputStream(dumpPath));
             InputStream xml = new BZip2CompressorInputStream(file, true)) {
            XMLStreamReader reader = factory.createXMLStreamReader(xml, "UTF-8");
            try {
                boolean insidePage = false;
                boolean articlePage = false;
                boolean hasSlots = false;
                boolean mainSlot = false;
                while (reader.hasNext()) {
                    int event = reader.next();
                    if (event == XMLStreamConstants.START_ELEMENT) {
                        String element = reader.getLocalName();
                        if ("page".equals(element)) {
                            insidePage = true;
                            articlePage = false;
                            hasSlots = false;
                            mainSlot = false;
                        } else if ("ns".equals(element) && insidePage) {
                            articlePage = "0".equals(reader.getElementText());
                            if (articlePage) {
                                articles++;
                                pagesSeen++;
                                if (pagesSeen % 100_000 == 0) {
                                    System.out.printf("Counted %,d articles so far...%n", articles);
                                }
                            }
                        } else if ("slots".equals(element) && articlePage) {
                            hasSlots = true;
                        } else if ("slot".equals(element) && articlePage) {
                            mainSlot = "main".equals(reader.getAttributeValue(null, "role"));
                        } else if ("text".equals(element) && articlePage && (!hasSlots || mainSlot)) {
                            wordCounter.count(reader.getElementText());
                        }
                    } else if (event == XMLStreamConstants.END_ELEMENT) {
                        String element = reader.getLocalName();
                        if ("slot".equals(element)) mainSlot = false;
                        if ("page".equals(element)) {
                            insidePage = false;
                            articlePage = false;
                        }
                    }
                }
            } finally {
                reader.close();
            }
        }
        return new AnalysisResult(articles, wordCounter.totalWords, wordCounter.fiveLetterWords);
    }

    private static boolean isFiveLetterWord(String word) {
        return word.codePointCount(0, word.length()) == 5
                && word.codePoints().allMatch(Character::isLetter);
    }

    private static final class WordCounter {
        private long totalWords;
        private int fiveLetterWords;

        private void count(String text) {
            Matcher matcher = WORD.matcher(text);
            while (matcher.find()) {
                totalWords++;
                if (isFiveLetterWord(matcher.group())) fiveLetterWords++;
            }
        }
    }
}
