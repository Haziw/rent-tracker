package my.um.wix1002.rentTracker;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class AIHelper {
    private static final String CONFIG_FILE = "config.txt";
    private static final String ENDPOINT = "https://api.ilmu.ai/v1/chat/completions";
    private static final String MODEL = "ilmu-glm-5.3";
    private static final String SYSTEM_PROMPT = "You are a helpful assistant for the Rent Tracker property and rental management application.";

    public String ask(String prompt, String fallbackText) {
        try {
            return requestReply(prompt);
        } catch (AIServiceException ex) {
            return "AI unavailable: " + ex.getMessage() + "\n\n" + fallbackText;
        }
    }

    private String requestReply(String prompt) throws AIServiceException {
        String apiKey = readApiKey();
        String body = "{\"model\":\"" + MODEL + "\",\"messages\":["
                + "{\"role\":\"system\",\"content\":\"" + escape(SYSTEM_PROMPT) + "\"},"
                + "{\"role\":\"user\",\"content\":\"" + escape(prompt) + "\"}]}";

        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create(ENDPOINT).toURL().openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(30000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("Authorization", "Bearer " + apiKey);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }

            int status = connection.getResponseCode();
            boolean success = status >= 200 && status < 300;
            InputStream stream = success ? connection.getInputStream() : connection.getErrorStream();
            String response = stream == null ? "" : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            if (!success) {
                String detail = readField(response, "message");
                throw new AIServiceException("AI service returned HTTP " + status + ": "
                        + (detail.isEmpty() ? response.substring(0, Math.min(150, response.length())) : detail));
            }
            String reply = readField(response, "content").trim();
            if (reply.isEmpty()) {
                throw new AIServiceException("The AI service returned an empty reply.");
            }
            return reply;
        } catch (IOException | IllegalArgumentException ex) {
            throw new AIServiceException("Cannot reach AI service: " + ex.getMessage(), ex);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String readApiKey() throws AIServiceException {
        File config = new File(CONFIG_FILE);
        if (!config.isFile()) {
            throw new AIServiceException("config.txt not found. Create it with API_KEY=your_key.");
        }
        try (BufferedReader reader = Files.newBufferedReader(config.toPath(), StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.replace("\uFEFF", "").trim();
                if (!line.isEmpty() && !line.startsWith("#")) {
                    String key = line.substring(line.indexOf('=') + 1).replace("\"", "").replace("'", "").trim();
                    if (!key.isEmpty()) {
                        return key;
                    }
                }
            }
        } catch (IOException ex) {
            throw new AIServiceException("Cannot read config.txt: " + ex.getMessage(), ex);
        }
        throw new AIServiceException("API_KEY is empty in config.txt.");
    }

    private String readField(String json, String field) {
        int key = json.indexOf("\"" + field + "\"");
        int start = key < 0 ? -1 : json.indexOf(':', key) + 1;
        while (start > 0 && start < json.length() && json.charAt(start) == ' ') {
            start++;
        }
        if (start <= 0 || start >= json.length() || json.charAt(start) != '"') {
            return "";
        }
        int end = start + 1;
        while (end < json.length() && json.charAt(end) != '"') {
            end += json.charAt(end) == '\\' ? 2 : 1;
        }
        return json.substring(start + 1, Math.min(end, json.length()))
                .replace("\\n", "\n").replace("\\t", "\t").replace("\\r", "")
                .replace("\\\"", "\"").replace("\\/", "/").replace("\\\\", "\\");
    }

    private String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "").replace("\t", " ");
    }
}