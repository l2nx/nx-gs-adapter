package app.l2nx.gs.adapter.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.l2nx.gs.adapter.api.kafka.ops.model.ModuleStatus;
import app.l2nx.gs.adapter.api.rest.ConnectResponse;
import app.l2nx.gs.adapter.api.rest.KafkaCredentials;
import app.l2nx.gs.adapter.api.spi.AdapterModule;
import app.l2nx.gs.adapter.api.spi.ConnectContext;
import app.l2nx.gs.adapter.core.kafka.DefaultKafkaFactory;
import app.l2nx.gs.adapter.core.kafka.KafkaInitializer;
import app.l2nx.gs.kafka.KafkaException;
import app.l2nx.gs.kafka.KafkaState;
import app.l2nx.gs.kafka.NxKafka;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** JVM shutdown hooks run only on a real exit, so each case stops a JVM of its own. */
class NxAdapterJvmExitTest {

    private static final String HOST_CONTROLS = "host-controls";
    private static final String HOOK_ONLY = "hook-only";

    @TempDir
    Path dir;

    @Test
    void jvmExit_shouldKeepKafkaOpenUntilTheHostsShutdown_whenHostControlsShutdown() throws Exception {
        List<String> actual = stopJvm(HOST_CONTROLS);

        assertTrue(actual.contains("while saving players: module stopped, events open, kafka open"), actual::toString);
        assertTrue(actual.contains("after shutdown(): kafka closed, adapter CLOSED"), actual::toString);
    }

    @Test
    void jvmExit_shouldCloseTheAdapter_whenHostNeverCallsShutdown() throws Exception {
        List<String> actual = stopJvm(HOOK_ONLY);

        assertTrue(actual.contains("after the hook: kafka closed, adapter CLOSED"), actual::toString);
    }

    private List<String> stopJvm(String mode) throws Exception {
        Path services = Files.createDirectories(dir.resolve("META-INF").resolve("services"));
        Files.write(
                services.resolve(AdapterModule.class.getName()),
                HostModule.class.getName().getBytes(StandardCharsets.UTF_8));
        Path out = dir.resolve("host.log");
        Process host = new ProcessBuilder(
                        System.getProperty("java.home") + File.separator + "bin" + File.separator + "java",
                        "-cp",
                        dir + File.pathSeparator + System.getProperty("java.class.path"),
                        "-Dfile.encoding=UTF-8",
                        "-Dstdout.encoding=UTF-8",
                        "-Dstderr.encoding=UTF-8",
                        "-Dl2nx.enabled=true",
                        "-Dl2nx.gs-key=nx_sk_0123456789abcdef0123456789abcdef",
                        "-Dl2nx.platform-url=https://127.0.0.1:1",
                        Host.class.getName(),
                        mode)
                .redirectErrorStream(true)
                .redirectOutput(out.toFile())
                .start();
        try {
            assertTrue(host.waitFor(60, TimeUnit.SECONDS), "the host JVM did not stop");
        } finally {
            host.destroyForcibly();
        }
        List<String> lines = Files.readAllLines(out, StandardCharsets.UTF_8);
        assertEquals(0, host.exitValue(), lines::toString);
        return lines;
    }

    public static final class HostModule implements AdapterModule {

        private static final CountDownLatch STOPPED = new CountDownLatch(1);
        private static volatile boolean connected;

        @Override
        public String name() {
            return "host-events";
        }

        @Override
        public void onConnect(ConnectContext ctx) {
            connected = true;
        }

        @Override
        public void start() {}

        @Override
        public void stop() {
            STOPPED.countDown();
        }

        @Override
        public void onDisconnect() {
            connected = false;
        }

        @Override
        public ModuleStatus currentStatus() {
            return ModuleStatus.builder()
                    .name(name())
                    .state("ACTIVE")
                    .stats(ModuleStatus.Stats.empty())
                    .build();
        }
    }

    static final class Host {

        private static final CountDownLatch CLOSED = new CountDownLatch(1);

        public static void main(String[] args) {
            boolean controls = HOST_CONTROLS.equals(args[0]);
            NxAdapter.onStateChange(state -> {
                if (state == AdapterState.CLOSED) {
                    CLOSED.countDown();
                }
            });
            NxAdapter adapter = NxAdapter.start();
            NxAdapter.simulateInitKafkaForTesting(new KafkaInitializer(new DefaultKafkaFactory()), response());
            Runtime.getRuntime().addShutdownHook(new Thread(() -> stop(adapter, controls)));
            if (controls) {
                NxAdapter.hostControlsShutdown();
            }
            System.exit(0);
        }

        private static void stop(NxAdapter adapter, boolean controls) {
            if (!controls) {
                await(CLOSED, 30);
                System.out.println("after the hook: kafka " + kafka() + ", adapter " + NxAdapter.state());
                return;
            }
            boolean stopped = await(HostModule.STOPPED, 30);
            await(CLOSED, 3);
            System.out.println("while saving players: module " + (stopped ? "stopped" : "running") + ", events "
                    + (HostModule.connected ? "open" : "closed") + ", kafka " + kafka());
            adapter.shutdown();
            System.out.println("after shutdown(): kafka " + kafka() + ", adapter " + NxAdapter.state());
        }

        private static String kafka() {
            try {
                return NxKafka.instance().state() == KafkaState.CLOSED ? "closed" : "open";
            } catch (KafkaException shutDown) {
                return "closed";
            }
        }

        private static boolean await(CountDownLatch latch, long seconds) {
            try {
                return latch.await(seconds, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }

        private static ConnectResponse response() {
            return ConnectResponse.builder()
                    .tenantId(UUID.randomUUID())
                    .tenantSlug("acme")
                    .serverId(UUID.randomUUID())
                    .serverSlug("acme-x1")
                    .serverName("Test")
                    .kafka(KafkaCredentials.builder()
                            .bootstrap("localhost:19999")
                            .securityProtocol("SASL_PLAINTEXT")
                            .saslMechanism("SCRAM-SHA-256")
                            .saslUsername("u")
                            .saslPassword("p")
                            .build())
                    .heartbeatTopic("heartbeat")
                    .build();
        }
    }
}
