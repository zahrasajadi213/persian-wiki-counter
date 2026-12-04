package wiki;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

final class DumpDownloader {
    private static final String LATEST_DUMP_URL =
            "https://dumps.wikimedia.org/fawiki/latest/fawiki-latest-pages-articles-multistream.xml.bz2";
    private static final long REPORT_INTERVAL = 10L * 1024 * 1024;

    void downloadLatestIfMissing(Path destination) throws IOException {
        if (Files.exists(destination) && Files.size(destination) > 0) {
            System.out.println("Using existing dump file.");
            return;
        }
        Files.createDirectories(destination.toAbsolutePath().getParent());
        Path temporary = destination.resolveSibling(destination.getFileName() + ".part");
        HttpURLConnection connection = (HttpURLConnection) new URL(LATEST_DUMP_URL).openConnection();
        connection.setConnectTimeout(30_000);
        connection.setReadTimeout(60_000);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", "PersianWikiCounter/1.0 (Java; Wikimedia dump reader)");

        try {
            System.out.println("Connecting to Wikimedia dump server...");
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + status + " " + connection.getResponseMessage());
            }
            long expectedBytes = connection.getContentLengthLong();
            System.out.println("Download started.");
            long receivedBytes = copyWithProgress(connection.getInputStream(), temporary, expectedBytes);
            if (expectedBytes >= 0 && receivedBytes != expectedBytes) {
                throw new IOException("Connection ended early (received " + receivedBytes + " of "
                        + expectedBytes + " bytes). Run again to retry.");
            }
        } catch (IOException e) {
            Files.deleteIfExists(temporary);
            throw new IOException("Could not download the dump: " + e.getMessage()
                    + ". Check the internet connection and try again.", e);
        } finally {
            connection.disconnect();
        }

        try {
            Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
        }
        System.out.println("Dump downloaded.");
    }

    private long copyWithProgress(InputStream source, Path temporary, long expectedBytes) throws IOException {
        long receivedBytes = 0;
        long nextReport = REPORT_INTERVAL;
        byte[] buffer = new byte[64 * 1024];
        try (InputStream input = new BufferedInputStream(source);
             BufferedOutputStream output = new BufferedOutputStream(Files.newOutputStream(temporary,
                     StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING))) {
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
                receivedBytes += count;
                if (receivedBytes >= nextReport) {
                    printProgress(receivedBytes, expectedBytes);
                    nextReport += REPORT_INTERVAL;
                }
            }
        }
        printProgress(receivedBytes, expectedBytes);
        return receivedBytes;
    }

    private void printProgress(long receivedBytes, long expectedBytes) {
        double receivedMiB = receivedBytes / (1024.0 * 1024.0);
        if (expectedBytes > 0) {
            double totalMiB = expectedBytes / (1024.0 * 1024.0);
            System.out.printf("Downloaded %.1f / %.1f MiB%n", receivedMiB, totalMiB);
        } else {
            System.out.printf("Downloaded %.1f MiB%n", receivedMiB);
        }
    }
}
