package me.sshcrack.local_ai_lib.provider;

import me.sshcrack.mc_talking.api.provider.LlmProvider;
import me.sshcrack.mc_talking.api.provider.LlmRequest;
import me.sshcrack.mc_talking.api.provider.LlmResponse;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OllamaLlm implements LlmProvider {
    private String endpoint = "http://localhost:11434";
    private String model = "llama3.2";
    private final HttpClient httpClient;
    private final ExecutorService executor;

    public OllamaLlm() {
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "ollama-llm");
            t.setDaemon(true);
            return t;
        });
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .executor(executor)
                .build();
    }

    @Override
    public String providerId() {
        return "ollama";
    }

    @Override
    public String displayName() {
        return "Ollama (Local)";
    }

    @Override
    public CompletableFuture<LlmResponse> generate(LlmRequest request) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                StringBuilder messages = new StringBuilder();
                for (var msg : request.history()) {
                    messages.append(msg.role().name()).append(": ").append(msg.text()).append("\n");
                }
                messages.append(request.userText());

                String requestBody = String.format(
                        "{\"model\":\"%s\",\"prompt\":%s,\"system\":%s,\"stream\":false}",
                        escapeJson(model),
                        escapeJson(messages.toString()),
                        escapeJson(request.systemPrompt())
                );

                HttpRequest httpReq = HttpRequest.newBuilder()
                        .uri(URI.create(endpoint + "/api/generate"))
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofSeconds(60))
                        .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                        .build();

                HttpResponse<String> httpResp = httpClient.send(httpReq, HttpResponse.BodyHandlers.ofString());
                if (httpResp.statusCode() != 200) {
                    throw new RuntimeException("Ollama returned status " + httpResp.statusCode() + ": " + httpResp.body());
                }

                String body = httpResp.body();
                String response = extractResponse(body);
                if (response == null || response.isBlank()) {
                    throw new RuntimeException("Empty response from Ollama");
                }
                return LlmResponse.ofText(response);
            } catch (Exception e) {
                throw new RuntimeException("Ollama request failed", e);
            }
        }, executor);
    }

    private static String extractResponse(String json) {
        int responseIdx = json.indexOf("\"response\":\"");
        if (responseIdx < 0) return null;
        int start = responseIdx + "\"response\":\"".length();
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);
                if (next == '"') { sb.append('"'); i++; }
                else if (next == 'n') { sb.append('\n'); i++; }
                else if (next == 't') { sb.append('\t'); i++; }
                else if (next == '\\') { sb.append('\\'); i++; }
                else { sb.append(c); }
            } else if (c == '"') {
                break;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String escapeJson(String s) {
        if (s == null) return "\"\"";
        StringBuilder sb = new StringBuilder();
        sb.append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c);
            }
        }
        sb.append('"');
        return sb.toString();
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public void setModel(String model) {
        this.model = model;
    }
}
