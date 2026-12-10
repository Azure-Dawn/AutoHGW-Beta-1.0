import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Updates distributionSha256Sum in gradle-wrapper.properties using the
 * checksum published by the Gradle distribution server.
 *
 * Run from the repository root:
 *   java scripts/UpdateGradleSha.java
 */
public final class UpdateGradleSha {
    private static final Path PROPERTIES =
            Path.of("gradle", "wrapper", "gradle-wrapper.properties");

    private UpdateGradleSha() {
    }

    public static void main(String[] args) throws Exception {
        if (!Files.isRegularFile(PROPERTIES)) {
            throw new IOException("Gradle wrapper properties not found: " + PROPERTIES);
        }

        String contents = Files.readString(PROPERTIES, StandardCharsets.UTF_8);
        Matcher urlMatcher = Pattern.compile("(?m)^distributionUrl=(.+)$").matcher(contents);
        if (!urlMatcher.find()) {
            throw new IOException("distributionUrl not found in " + PROPERTIES);
        }

        String distributionUrl = urlMatcher.group(1).replace("\\:", ":").trim();
        String checksumUrl = distributionUrl + ".sha256";

        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(checksumUrl)).GET().build();
        HttpResponse<String> response = client.send(
                request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Could not download checksum: HTTP " + response.statusCode());
        }

        String[] checksumParts = response.body().trim().split("\\s+");
        String checksum = checksumParts[0];
        if (!checksum.matches("[0-9a-fA-F]{64}")) {
            throw new IOException("The Gradle server returned an invalid SHA-256 checksum.");
        }

        String checksumLine = "distributionSha256Sum=" + checksum.toLowerCase();
        Matcher checksumMatcher =
                Pattern.compile("(?m)^distributionSha256Sum=.*$").matcher(contents);
        String updated;
        if (checksumMatcher.find()) {
            updated = checksumMatcher.replaceFirst(Matcher.quoteReplacement(checksumLine));
        } else {
            updated = contents.endsWith("\n")
                    ? contents + checksumLine + "\n"
                    : contents + "\n" + checksumLine + "\n";
        }

        Files.writeString(PROPERTIES, updated, StandardCharsets.UTF_8);
        System.out.println("Updated Gradle wrapper checksum to " + checksum);
    }
}
