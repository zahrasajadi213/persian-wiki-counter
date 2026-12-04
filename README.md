# Persian Wikipedia dump counter

This Java 11+ project downloads Wikimedia's official Persian Wikipedia `pages-articles-multistream.xml.bz2` dump, decompresses it with Apache Commons Compress, and streams the XML with the JDK StAX parser. It does not use Spring Boot.

## Run

From the project root:

```powershell
mvn compile exec:java
```

The dump is saved to `data/fawiki-latest-pages-articles-multistream.xml.bz2`. To use a different destination path:

```powershell
mvn compile exec:java -Dexec.args="data/my-fawiki-dump.xml.bz2"
```

An existing non-empty file at the destination is reused. Delete it to download a fresh copy. The full dump is large and requires sufficient disk space and time to download and process.

## Counting rules

- Articles: pages in namespace 0, including redirects.
- Words: contiguous Unicode letters or digits in article wikitext. This includes wiki markup and template text contained in each article.
- Five-letter words: word tokens containing exactly five Unicode letters; tokens containing digits are excluded.

Apache Commons Compress is the only runtime library; Maven resolves it automatically.
