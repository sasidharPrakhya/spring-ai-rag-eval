package io.github.sasidharprakhya.rageval;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;

import com.sun.net.httpserver.HttpServer;

/**
 * A local stand-in for the Claude API. The app's real client talks to it, so the tests also
 * check the requests that would be sent, with no key and no cost.
 */
final class FakeClaude implements AutoCloseable {

    private final HttpServer server;

    private final Queue<String> replies = new ConcurrentLinkedQueue<>();

    final List<String> requests = new CopyOnWriteArrayList<>();

    FakeClaude() {
        try {
            this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        }
        catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
        this.server.createContext("/", exchange -> {
            this.requests.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String reply = this.replies.poll();
            byte[] body = (reply != null ? reply
                    : "{\"type\":\"error\",\"error\":{\"type\":\"invalid_request_error\",\"message\":\"no reply queued\"}}")
                .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(reply != null ? 200 : 400, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        this.server.start();
    }

    String url() {
        return "http://127.0.0.1:" + this.server.getAddress().getPort();
    }

    void reset() {
        this.replies.clear();
        this.requests.clear();
    }

    void replyText(String text) {
        reply("end_turn", "{\"type\":\"text\",\"text\":\"" + text + "\"}");
    }

    /** @param content the content blocks as JSON, separated by commas */
    void reply(String stopReason, String content) {
        this.replies.add("""
                {"id":"msg_test","type":"message","role":"assistant","model":"claude-opus-5-6",
                 "content":[%s],"stop_reason":"%s","stop_sequence":null,
                 "usage":{"input_tokens":1,"output_tokens":1}}""".formatted(content, stopReason));
    }

    @Override
    public void close() {
        this.server.stop(0);
    }
}
