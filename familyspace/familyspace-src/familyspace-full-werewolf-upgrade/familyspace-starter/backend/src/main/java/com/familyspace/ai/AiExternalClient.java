package com.familyspace.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AiExternalClient {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Value("${app.ai.provider:local}")
    private String legacyProvider;

    @Value("${app.ai.default-provider:local}")
    private String defaultProvider;

    @Value("${app.ai.providers.deepseek.enabled:false}")
    private boolean deepseekEnabled;

    @Value("${app.ai.providers.deepseek.api-key:}")
    private String deepseekKey;

    @Value("${app.ai.providers.deepseek.endpoint:https://api.deepseek.com/chat/completions}")
    private String deepseekEndpoint;

    @Value("${app.ai.providers.deepseek.model:deepseek-chat}")
    private String deepseekModel;

    @Value("${app.ai.providers.doubao.enabled:false}")
    private boolean doubaoEnabled;

    @Value("${app.ai.providers.doubao.api-key:}")
    private String doubaoKey;

    @Value("${app.ai.providers.doubao.endpoint:}")
    private String doubaoEndpoint;

    @Value("${app.ai.providers.doubao.model:}")
    private String doubaoModel;

    @Value("${app.ai.providers.yuanbao.enabled:false}")
    private boolean yuanbaoEnabled;

    @Value("${app.ai.providers.yuanbao.api-key:}")
    private String yuanbaoKey;

    @Value("${app.ai.providers.yuanbao.endpoint:}")
    private String yuanbaoEndpoint;

    @Value("${app.ai.providers.yuanbao.model:}")
    private String yuanbaoModel;

    public String preferredProvider(String requestedProvider) {
        if (requestedProvider != null && !requestedProvider.isBlank()) {
            return requestedProvider.trim().toLowerCase();
        }

        if (defaultProvider != null && !defaultProvider.isBlank()) {
            return defaultProvider.trim().toLowerCase();
        }

        if (legacyProvider != null && !legacyProvider.isBlank()) {
            return legacyProvider.trim().toLowerCase();
        }

        return "local";
    }

    public Optional<String> chat(String requestedProvider, String systemPrompt, String userPrompt) {
        String provider = preferredProvider(requestedProvider);

        if (provider.contains("deepseek")) {
            return callOpenAiCompatible(
                    deepseekEnabled,
                    deepseekEndpoint,
                    deepseekKey,
                    blank(deepseekModel) ? "deepseek-chat" : deepseekModel,
                    systemPrompt,
                    userPrompt
            );
        }

        if (provider.contains("doubao")) {
            return callOpenAiCompatible(
                    doubaoEnabled,
                    doubaoEndpoint,
                    doubaoKey,
                    doubaoModel,
                    systemPrompt,
                    userPrompt
            );
        }

        if (provider.contains("yuanbao")) {
            return callOpenAiCompatible(
                    yuanbaoEnabled,
                    yuanbaoEndpoint,
                    yuanbaoKey,
                    yuanbaoModel,
                    systemPrompt,
                    userPrompt
            );
        }

        return Optional.empty();
    }

    private Optional<String> callOpenAiCompatible(
            boolean enabled,
            String endpoint,
            String apiKey,
            String model,
            String systemPrompt,
            String userPrompt
    ) {
        if (!enabled || blank(endpoint) || blank(apiKey) || blank(model)) {
            return Optional.empty();
        }

        try {
            String json = buildOpenAiJson(model, systemPrompt, userPrompt);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return Optional.empty();
            }

            String content = extractAssistantContent(response.body());
            if (blank(content)) {
                return Optional.empty();
            }

            return Optional.of(content.trim());

        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private String buildOpenAiJson(String model, String systemPrompt, String userPrompt) {
        return "{"
                + "\"model\":\"" + escapeJson(model) + "\","
                + "\"temperature\":0.6,"
                + "\"messages\":["
                + "{\"role\":\"system\",\"content\":\"" + escapeJson(systemPrompt) + "\"},"
                + "{\"role\":\"user\",\"content\":\"" + escapeJson(userPrompt) + "\"}"
                + "]"
                + "}";
    }

    private String extractAssistantContent(String json) {
        if (blank(json)) {
            return "";
        }

        Pattern pattern = Pattern.compile(
                "\"content\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"",
                Pattern.DOTALL
        );

        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return unescapeJson(matcher.group(1));
        }

        return "";
    }

    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }

        StringBuilder sb = new StringBuilder();

        for (char c : value.toCharArray()) {
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    sb.append(c);
                    break;
            }
        }

        return sb.toString();
    }

    private String unescapeJson(String value) {
        if (value == null) {
            return "";
        }

        return value
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }

    private boolean blank(String value) {
        return value == null || value.trim().isEmpty() || value.contains("替换为");
    }
}
