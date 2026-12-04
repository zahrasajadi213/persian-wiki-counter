package wiki;

final class AnalysisResult {
    private final long articleCount;
    private final long wordCount;
    private final int fiveLetterWordCount;

    AnalysisResult(long articleCount, long wordCount, int fiveLetterWordCount) {
        this.articleCount = articleCount;
        this.wordCount = wordCount;
        this.fiveLetterWordCount = fiveLetterWordCount;
    }

    long articleCount() { return articleCount; }
    long wordCount() { return wordCount; }
    int fiveLetterWordCount() { return fiveLetterWordCount; }
}
