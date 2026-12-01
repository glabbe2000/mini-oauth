package com.glabbe2000.minioauth.e2e;

import static org.awaitility.Awaitility.await;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * A packaged Spring Boot application started with {@code java -jar}, using the same JVM binary as the tests.
 */
final class ServerProcess implements AutoCloseable {

    private static final Duration STARTUP_TIMEOUT = Duration.ofSeconds(90);

    private final Process process;
    private final String name;

    private ServerProcess(Process process, String name) {
        this.process = process;
        this.name = name;
    }

    static ServerProcess start(String name, Path jar, List<String> arguments) {
        List<String> command = new ArrayList<>(List.of(javaBinary(), "-jar", jar.toString()));
        command.addAll(arguments);
        Path log = logFile(name);
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
            return new ServerProcess(process, name);
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to start " + name + " from " + jar, e);
        }
    }

    /** Waits until {@code url} answers with any HTTP status, i.e. the embedded server is accepting requests. */
    ServerProcess awaitReady(String url) {
        RestClient client = RestClient.create();
        await(name + " ready").atMost(STARTUP_TIMEOUT).pollInterval(Duration.ofMillis(500)).until(() -> {
            if (!process.isAlive()) {
                throw new IllegalStateException(name + " exited, see " + logFile(name));
            }
            return answers(client, url);
        });
        return this;
    }

    @Override
    public void close() throws InterruptedException {
        process.destroy();
        if (!process.waitFor(10, TimeUnit.SECONDS)) {
            process.destroyForcibly();
        }
    }

    private static boolean answers(RestClient client, String url) {
        try {
            client.get().uri(url).exchange((_, _) -> null);
            return true;
        } catch (ResourceAccessException _) {
            return false;
        }
    }

    private static String javaBinary() {
        return ProcessHandle.current().info().command().orElse("java");
    }

    private static Path logFile(String name) {
        Path directory = Path.of(System.getProperty("e2e.logDirectory", "target/e2e-logs"));
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return directory.resolve(name + ".log");
    }
}
