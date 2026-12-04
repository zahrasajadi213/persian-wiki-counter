package wiki;

import java.nio.file.Path;
import java.nio.file.Paths;

public final class PersianWikiCounter {
    private PersianWikiCounter() { }

    public static void main(String[] args) throws Exception {
        Path dumpPath = args.length == 0
                ? Paths.get("data", "fawiki-latest-pages-articles-multistream.xml.bz2")
                : Paths.get(args[0]);
        new DumpDownloader().downloadLatestIfMissing(dumpPath);
        AnalysisResult result = new DumpAnalyzer().analyze(dumpPath);
        System.out.println("Dump: " + dumpPath.toAbsolutePath());
        System.out.printf("Articles (namespace 0): %,d%n", result.articleCount());
        System.out.printf("Words in article wikitext: %,d%n", result.wordCount());
        System.out.printf("Five-letter words: %,d%n", result.fiveLetterWordCount());
    }
}
