package example.infrai;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class InfraiClient {
    private final HttpClient http = HttpClient.newHttpClient();
    private final String key;

    public InfraiClient(String key) {
        this.key = key;
    }

    public String request(String method, String path, String json, String retryKey)
            throws IOException, InterruptedException {
        int attempt = 0;
        while (true) {
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.infrai.cc" + path))
                    .method(method, HttpRequest.BodyPublishers.ofString(json == null ? "{}" : json))
                    .header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json")
                    .header("Idempotency-Key", retryKey)
                    .timeout(Duration.ofSeconds(30))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (envelope.contains("\"ok\":true")) return envelope;
            if (response.statusCode() == 429 && attempt < 4) {
                long retryAfter = response.headers().firstValueAsLong("Retry-After").orElse(0L);
                long wait = retryAfter > 0 ? retryAfter * 1000L : (long) Math.pow(2, attempt) * 250L;
                Thread.sleep(wait);
                attempt++;
                continue;
            }
            String error = value(envelope, "code");
            throw new IOException("Infrai request rejected: " + error);
        }
    }

    public String createQueue(String name, String deadLetterQueue, int maxRetries)
            throws IOException, InterruptedException {
        return request("POST", "/v1/queue/create",
                "{\"name\":\"" + name + "\",\"dead_letter_queue\":\"" + deadLetterQueue
                        + "\",\"max_retries\":" + maxRetries + "}", "queue-create-" + name);
    }

    public String publish(String queue, String payload, String messageKey)
            throws IOException, InterruptedException {
        return request("POST", "/v1/queue/publish",
                "{\"queue\":\"" + queue + "\",\"payload\":" + payload + "}", messageKey);
    }

    public String consume(String queue, int maxMessages, int visibilityTimeout)
            throws IOException, InterruptedException {
        return request("POST", "/v1/queue/consume",
                "{\"queue\":\"" + queue + "\",\"max_messages\":" + maxMessages
                        + ",\"visibility_timeout\":" + visibilityTimeout + "}", "consume-" + queue);
    }

    public String ack(String queue, String messageId) throws IOException, InterruptedException {
        return request("POST", "/v1/queue/ack",
                "{\"queue\":\"" + queue + "\",\"message_id\":\"" + messageId + "\"}",
                "ack-" + queue + "-" + messageId);
    }

    public String nack(String queue, String messageId) throws IOException, InterruptedException {
        return request("POST", "/v1/queue/nack",
                "{\"queue\":\"" + queue + "\",\"message_id\":\"" + messageId + "\"}",
                "nack-" + queue + "-" + messageId);
    }

    private static String value(String json, String field) {
        String marker = "\"" + field + "\":\"";
        int start = json.indexOf(marker);
        if (start < 0) return "unknown";
        start += marker.length();
        int end = json.indexOf('"', start);
        return end < 0 ? "unknown" : json.substring(start, end);
    }
}
