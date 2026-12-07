package app.l2nx.gs.mobius.essence.client;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

/** The official client the display tests read, named by system property {@code essenceClientDir}. */
public final class EssenceClient {

    private static ClientDisplay display;

    private EssenceClient() {}

    public static Path englishDir() {
        final String systemDir = Objects.requireNonNull(
                System.getProperty("essenceClientDir"),
                "Gradle property essenceClientDir must name the client system directory");
        return Path.of(systemDir).resolve("eu");
    }

    public static synchronized ClientDisplay display() {
        if (display == null) {
            try {
                display = ClientDisplay.load(Map.of("en", englishDir()));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return display;
    }
}
