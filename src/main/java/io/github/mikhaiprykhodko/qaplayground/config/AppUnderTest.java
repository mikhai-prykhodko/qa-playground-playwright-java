package io.github.mikhaiprykhodko.qaplayground.config;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

/**
 * Where the app under test runs. Resolved once per test run:
 *
 * <ul>
 *   <li>{@code BASE_URL} set → use that (e.g. the deployed app on GitHub Pages); nothing is started.
 *   <li>otherwise → start the app's Docker image with Testcontainers: {@code APP_IMAGE}, or the release
 *       pinned in pom.xml ({@code app.image}). The container is removed when the test JVM exits.
 * </ul>
 */
public final class AppUnderTest {

    private static final int APP_PORT = 8080;
    private static final Pattern VERSION = Pattern.compile("\"version\"\\s*:\\s*\"([^\"]+)\"");

    private static @Nullable String baseUrl;

    private AppUnderTest() {}

    /** The app's base URL, always ending with "/" so relative paths ("ch/de/login") resolve under it. */
    public static synchronized String baseUrl() {
        if (baseUrl == null) {
            baseUrl = Config.find("BASE_URL").map(AppUnderTest::withSlash).orElseGet(AppUnderTest::startContainer);
            System.out.println("🧪 App under test: " + baseUrl + " · version " + version(baseUrl));
        }

        return baseUrl;
    }

    @SuppressWarnings("resource") // closed by Testcontainers' cleanup container when the JVM exits
    private static String startContainer() {
        String image = Config.get("APP_IMAGE", System.getProperty("app.image.pinned", ""));

        if (image.isEmpty()) {
            throw new IllegalStateException("Set BASE_URL or APP_IMAGE (or run through Maven, which pins app.image)");
        }

        GenericContainer<?> app = new GenericContainer<>(DockerImageName.parse(image))
                .withExposedPorts(APP_PORT)
                .waitingFor(Wait.forHttp("/healthz").forStatusCode(200))
                .withStartupTimeout(Duration.ofMinutes(2));

        app.start();

        return "http://" + app.getHost() + ":" + app.getMappedPort(APP_PORT) + "/";
    }

    /** The app's /version.json (built into the Docker image), "unknown" elsewhere. */
    private static String version(String base) {
        try (HttpClient http = HttpClient.newHttpClient()) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(base + "version.json"))
                    .timeout(Duration.ofSeconds(5))
                    .build();
            String body =
                    http.send(request, HttpResponse.BodyHandlers.ofString()).body();
            Matcher match = VERSION.matcher(body);

            return match.find() ? match.group(1) : "unknown (no /version.json)";
        } catch (java.io.IOException e) {
            return "unknown (" + e.getMessage() + ")";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            return "unknown";
        }
    }

    private static String withSlash(String url) {
        return url.endsWith("/") ? url : url + "/";
    }
}
