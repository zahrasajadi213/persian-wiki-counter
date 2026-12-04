package wiki;

final class AnalysisResult {
    private final long articleCount;
    private final long wordCount;

    AnalysisResult(long articleCount, long wordCount) {
        this.articleCount = articleCount;
        this.wordCount = wordCount;
    }

    long articleCount() { return articleCount; }
    long wordCount() { return wordCount; }
}
