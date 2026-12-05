package my.um.wix1002.rentTracker;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class AIHelper {
    private static final String DEFAULT_ENDPOINT = "https://api.ilmu.ai/v1/chat/completions";
    private static final String DEFAULT_MODEL = "ilmu-glm-5.3";
    private static final String SYSTEM_PROMPT = "You are a helpful assistant for the Rent Tracker property and rental management application.";
    private static final int CONNECT_TIMEOUT_MS = 10000;
    private static final int READ_TIMEOUT_MS = 30000;

    public String ask(String prompt, String fallbackText) {
        try {
            return requestReply(prompt);
        } catch (AIServiceException ex) {
            return "AI unavailable: " + ex.getMessage() + "\n\n" + fallbackText;
        }
    }

    private String requestReply(String prompt) throws AIServiceException {
        File config = AppPaths.file(AppPaths.CONFIG_NAME);
        if (!config.isFile()) {
            throw new AIServiceException("config.txt not found. Create it with API_KEY=your_key.");
        }
        String apiKey = readConfig(config, "API_KEY", "");
        if (apiKey.isEmpty()) {
            throw new AIServiceException("API_KEY is empty in config.txt.");
        }
        String model = readConfig(config, "MODEL", DEFAULT_MODEL);
        String endpoint = readConfig(config, "ENDPOINT", DEFAULT_ENDPOINT);

        String response = post(endpoint, apiKey, buildRequest(model, prompt));
        String reply = readJsonString(response, "content", Math.max(0, response.indexOf("\"message\"")));
        if (reply.trim().isEmpty()) {
            throw new AIServiceException("The AI service returned an empty reply.");
        }
        return reply.trim();
    }

    private String readConfig(File file, String key, String fallback) throws AIServiceException {
        try (BufferedReader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.replace("\uFEFF", "").trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int separator = line.indexOf('=');
                if (separator < 0 && key.equals("API_KEY")) {
                    return unquote(line);
                }
                if (separator > 0 && line.substring(0, separator).trim().equalsIgnoreCase(key)) {
                    String value = unquote(line.substring(separator + 1).trim());
                    return value.isEmpty() ? fallback : value;
                }
            }
        } catch (IOException ex) {
            throw new AIServiceException("Cannot read config.txt: " + ex.getMessage(), ex);
        }
        return fallback;
    }

    private String post(String endpoint, String apiKey, String body) throws AIServiceException {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create(endpoint).toURL().openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Authorization", "Bearer " + apiKey);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }
            int status = connection.getResponseCode();
            boolean success = status >= 200 && status < 300;
            String response = readAll(success ? connection.getInputStream() : connection.getErrorStream());
            if (!success) {
                String detail = readJsonString(response, "message", 0);
                throw new AIServiceException("AI service returned HTTP " + status + (detail.isEmpty() ? "." : ": " + detail));
            }
            return response;
        } catch (IOException | IllegalArgumentException ex) {
            throw new AIServiceException("Cannot reach AI service: " + ex.getMessage(), ex);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String readAll(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                text.append(line);
            }
        }
        return text.toString();
    }

    private String buildRequest(String model, String prompt) {
        return "{\"model\":\"" + escapeJson(model) + "\",\"messages\":["
                + "{\"role\":\"system\",\"content\":\"" + escapeJson(SYSTEM_PROMPT) + "\"},"
                + "{\"role\":\"user\",\"content\":\"" + escapeJson(prompt) + "\"}],\"temperature\":0.7}";
    }

    private String readJsonString(String json, String field, int from) {
        String marker = "\"" + field + "\"";
        int index = json.indexOf(marker, from);
        while (index >= 0) {
            int cursor = skipSpaces(json, index + marker.length());
            if (cursor < json.length() && json.charAt(cursor) == ':') {
                cursor = skipSpaces(json, cursor + 1);
                if (cursor < json.length() && json.charAt(cursor) == '"') {
                    return decodeJsonString(json, cursor + 1);
                }
            }
            index = json.indexOf(marker, index + marker.length());
        }
        return "";
    }

    private int skipSpaces(String text, int start) {
        int cursor = start;
        while (cursor < text.length() && Character.isWhitespace(text.charAt(cursor))) {
            cursor++;
        }
        return cursor;
    }

    private String decodeJsonString(String json, int start) {
        StringBuilder text = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"') {
                break;
            }
            if (c != '\\' || i + 1 >= json.length()) {
                text.append(c);
                continue;
            }
            char next = json.charAt(++i);
            switch (next) {
                case 'n':
                    text.append('\n');
                    break;
                case 't':
                    text.append('\t');
                    break;
                case 'r':
                    text.append('\r');
                    break;
                case 'b':
                    text.append('\b');
                    break;
                case 'f':
                    text.append('\f');
                    break;
                case 'u':
                    String hex = json.substring(i + 1, Math.min(i + 5, json.length()));
                    try {
                        text.append((char) Integer.parseInt(hex, 16));
                        i += hex.length();
                    } catch (NumberFormatException ex) {
                        text.append("\\u");
                    }
                    break;
                default:
                    text.append(next);
                    break;
            }
        }
        return text.toString();
    }

    private String escapeJson(String text) {
        StringBuilder escaped = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"':
                    escaped.append("\\\"");
                    break;
                case '\\':
                    escaped.append("\\\\");
                    break;
                case '\n':
                    escaped.append("\\n");
                    break;
                case '\r':
                    escaped.append("\\r");
                    break;
                case '\t':
                    escaped.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) c));
                    } else {
                        escaped.append(c);
                    }
                    break;
            }
        }
        return escaped.toString();
    }

    private String unquote(String text) {
        boolean quoted = text.length() >= 2
                && ((text.startsWith("\"") && text.endsWith("\"")) || (text.startsWith("'") && text.endsWith("'")));
        return quoted ? text.substring(1, text.length() - 1).trim() : text;
    }
}