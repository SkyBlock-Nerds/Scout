package net.hypixel.nerdbot.scout.watcher;

import com.sun.net.httpserver.HttpServer;
import net.hypixel.nerdbot.marmalade.Tuple;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class URLWatcherTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void synchronousFetchDoesNotRetryForbiddenResponses() throws Exception {
        AtomicInteger requests = startServer(403);

        try (TestWatcher watcher = new TestWatcher(url())) {
            assertTrue(watcher.fetchContent().isFailure());
        }

        assertEquals(1, requests.get());
    }

    @Test
    void asynchronousFetchDoesNotRetryTooManyRequestsResponses() throws Exception {
        AtomicInteger requests = startServer(429);

        try (TestWatcher watcher = new TestWatcher(url())) {
            assertTrue(watcher.fetchContentAsync().join().isFailure());
        }

        assertEquals(1, requests.get());
    }

    @Test
    void synchronousFetchRetriesOtherHttpFailuresThreeTimes() throws Exception {
        AtomicInteger requests = startServer(500);

        try (TestWatcher watcher = new TestWatcher(url())) {
            assertTrue(watcher.fetchContent().isFailure());
        }

        assertEquals(3, requests.get());
    }

    @Test
    void asynchronousFetchRetriesOtherHttpFailuresThreeTimes() throws Exception {
        AtomicInteger requests = startServer(500);

        try (TestWatcher watcher = new TestWatcher(url())) {
            assertTrue(watcher.fetchContentAsync().join().isFailure());
        }

        assertEquals(3, requests.get());
    }

    @Test
    void scheduledPollsStopAfterARefusal() throws Exception {
        AtomicInteger requests = startServer(403);

        try (TestWatcher watcher = new TestWatcher(url())) {
            watcher.startWatching(50, TimeUnit.MILLISECONDS, (oldContent, newContent, changedValues) -> {
            });
            Thread.sleep(1000);
        }

        assertTrue(requests.get() >= 1 && requests.get() <= 3, "requests: " + requests.get());
    }

    private AtomicInteger startServer(int status) throws IOException {
        AtomicInteger requests = new AtomicInteger();
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            requests.incrementAndGet();
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        server.start();
        return requests;
    }

    private String url() {
        return "http://localhost:" + server.getAddress().getPort() + "/";
    }

    private static final class TestWatcher extends URLWatcher {

        private TestWatcher(String url) {
            super(url, null, false);
        }

        @Override
        protected List<Tuple<String, Object, Object>> computeChangedValues(String oldContent, String newContent) {
            return List.of();
        }
    }
}
