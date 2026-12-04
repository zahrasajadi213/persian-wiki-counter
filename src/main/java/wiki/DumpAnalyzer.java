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
        long words = 0;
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
                            words += countWords(reader.getElementText());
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
        return new AnalysisResult(articles, words);
    }

    private static long countWords(String text) {
        Matcher matcher = WORD.matcher(text);
        long count = 0;
        while (matcher.find()) count++;
        return count;
    }
}
