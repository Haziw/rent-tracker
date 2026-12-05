package my.um.wix1002.rentTracker;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Sends prompts to the configured AI endpoint using HttpURLConnection and String JSON handling,
 * reads the API key from config.txt, throws AIServiceException on failure, and logs replies.
 */
public class AIHelper {
    private static final String CONFIG_FILE = "config.txt";
    private static final String LOG_FILE = "ai_log.txt";
    private static final String DEFAULT_ENDPOINT = "https://api.openai.com/v1/chat/completions";
    private static final String DEFAULT_MODEL = "gpt-4o-mini";

    private final String endpointUrl;
    private final String modelName;

    public AIHelper() {
        this(DEFAULT_ENDPOINT, DEFAULT_MODEL);
    }

    public AIHelper(String endpointUrl, String modelName) {
        this.endpointUrl = (endpointUrl == null || endpointUrl.trim().isEmpty())
                ? DEFAULT_ENDPOINT : endpointUrl.trim();
        this.modelName = (modelName == null || modelName.trim().isEmpty())
                ? DEFAULT_MODEL : modelName.trim();
    }

    public String ask(String prompt) throws AIServiceException {
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new AIServiceException("Prompt cannot be empty.");
        }

        String apiKey = loadApiKeyFromConfig();
        if (apiKey == null || apiKey.isEmpty()) {
            throw new AIServiceException("API key not found in " + CONFIG_FILE + ".");
        }

        HttpURLConnection conn = null;
        try {
            URL url = new URL(endpointUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(12000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);

            String requestBody = buildJsonRequest(modelName, prompt.trim());
            byte[] payloadBytes = requestBody.getBytes(StandardCharsets.UTF_8);
            conn.setRequestProperty("Content-Length", String.valueOf(payloadBytes.length));

            try (OutputStream os = conn.getOutputStream()) {
                os.write(payloadBytes);
                os.flush();
            }

            int statusCode = conn.getResponseCode();
            InputStream stream = (statusCode >= 200 && statusCode < 300)
                    ? conn.getInputStream()
                    : conn.getErrorStream();

            String rawResponse = readStream(stream);
            if (statusCode < 200 || statusCode >= 300) {
                throw new AIServiceException("AI HTTP error (" + statusCode + "): " + rawResponse);
            }

            String replyText = extractContentFromJson(rawResponse);
            if (replyText == null || replyText.trim().isEmpty()) {
                throw new AIServiceException("Empty response received from AI service.");
            }
            return replyText.trim();
        } catch (AIServiceException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new AIServiceException("Network or AI service connection failed: " + ex.getMessage(), ex);
        } catch (Exception ex) {
            throw new AIServiceException("Failed to process AI request: " + ex.getMessage(), ex);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    public void logReply(String unitId, String prompt, String replyShown) {
        String safeReply = (replyShown == null) ? "" : replyShown.replace("\r\n", "\n").replace("\n", " | ");
        String safePrompt = (prompt == null) ? "" : prompt.replace("\r\n", "\n").replace("\n", " ");
        String safeUnit = (unitId == null || unitId.trim().isEmpty()) ? "-" : unitId.trim();
        String line = "[" + LocalDateTime.now() + "] Unit=" + safeUnit
                + " | Prompt=" + safePrompt
                + " | Reply=" + safeReply;

        File logFile = new File(LOG_FILE);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(logFile, true))) {
            writer.write(line);
            writer.newLine();
        } catch (IOException ignored) {
            // Keep UI flow running even if logging fails
        }
    }

    private String loadApiKeyFromConfig() {
        File cfg = new File(CONFIG_FILE);
        if (!cfg.exists() || !cfg.isFile()) {
            return "";
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(cfg))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (trimmed.startsWith("API_KEY=")) {
                    return trimmed.substring("API_KEY=".length()).trim();
                }
                if (trimmed.startsWith("apiKey=")) {
                    return trimmed.substring("apiKey=".length()).trim();
                }
            }
        } catch (IOException ignored) {
            return "";
        }
        return "";
    }

    private String readStream(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private String buildJsonRequest(String model, String userMessage) {
        return "{\"model\":\"" + escapeJson(model) + "\","
                + "\"messages\":[{\"role\":\"user\",\"content\":\"" + escapeJson(userMessage) + "\"}]}";
    }

    private String extractContentFromJson(String json) {
        if (json == null) {
            return "";
        }
        String key = "\"content\"";
        int keyIdx = json.indexOf(key);
        while (keyIdx != -1) {
            int colonIdx = json.indexOf(':', keyIdx + key.length());
            if (colonIdx == -1) {
                break;
            }
            int firstQuote = json.indexOf('"', colonIdx + 1);
            if (firstQuote == -1) {
                break;
            }
            StringBuilder value = new StringBuilder();
            boolean escaping = false;
            for (int i = firstQuote + 1; i < json.length(); i++) {
                char c = json.charAt(i);
                if (escaping) {
                    if (c == 'n') {
                        value.append('\n');
                    } else if (c == 'r') {
                        // skip CR
                    } else if (c == 't') {
                        value.append('\t');
                    } else {
                        value.append(c);
                    }
                    escaping = false;
                } else if (c == '\\') {
                    escaping = true;
                } else if (c == '"') {
                    return value.toString();
                } else {
                    value.append(c);
                }
            }
            keyIdx = json.indexOf(key, firstQuote + 1);
        }
        return "";
    }

    private String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\') {
                sb.append("\\\\");
            } else if (c == '"') {
                sb.append("\\\"");
            } else if (c == '\n') {
                sb.append("\\n");
            } else if (c == '\r') {
                sb.append("\\r");
            } else if (c == '\t') {
                sb.append("\\t");
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}