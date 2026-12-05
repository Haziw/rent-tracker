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
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AIHelper {

    private static final String CONFIG_FILE = "config.txt";
    private static final String LOG_FILE = "ai_log.txt";
    private static final String ENDPOINT_URL = "https://api.ilmu.ai/v1/chat/completions";
    private static final String DEFAULT_MODEL = "ilmu-glm-5.3";
    private static final int CONNECT_TIMEOUT_MS = 10000;
    private static final int READ_TIMEOUT_MS = 20000;

    public String askAI(String prompt) throws AIServiceException {
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new AIServiceException("Sila masukkan soalan atau arahan sebelum menggunakan ASK AI.");
        }

        String apiKey = loadApiKey(CONFIG_FILE);
        String responseText = sendChatCompletionRequest(apiKey, DEFAULT_MODEL, prompt.trim());
        logInteraction(prompt.trim(), "SUCCESS", responseText);
        return responseText;
    }

    private String loadApiKey(String configPath) throws AIServiceException {
        File file = new File(configPath);
        if (!file.exists() || !file.isFile()) {
            throw new AIServiceException("Fail config.txt tidak dijumpai. Sila cipta config.txt dan letakkan API_KEY=...");
        }

        try (BufferedReader reader = new BufferedReader(
                new FileReader(file, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (trimmed.startsWith("API_KEY")) {
                    int eqIndex = trimmed.indexOf('=');
                    if (eqIndex != -1) {
                        String value = trimmed.substring(eqIndex + 1).trim();
                        value = stripQuotes(value);
                        if (!value.isEmpty()) {
                            return value;
                        }
                    }
                } else if (!trimmed.contains("=")) {
                    String value = stripQuotes(trimmed);
                    if (!value.isEmpty()) {
                        return value;
                    }
                }
            }
        } catch (IOException e) {
            throw new AIServiceException("Gagal membaca fail config.txt: " + e.getMessage());
        }

        throw new AIServiceException("API_KEY dalam config.txt masih kosong atau tidak sah.");
    }

    private String stripQuotes(String text) {
        if (text.length() >= 2) {
            if ((text.startsWith("\"") && text.endsWith("\""))
                    || (text.startsWith("'") && text.endsWith("'"))) {
                return text.substring(1, text.length() - 1).trim();
            }
        }
        return text;
    }

    private String sendChatCompletionRequest(String apiKey, String model, String prompt)
            throws AIServiceException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(ENDPOINT_URL);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);

            String payload = buildJsonPayload(model, prompt);
            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = payload.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int status = conn.getResponseCode();
            InputStream stream = (status >= 200 && status < 300)
                    ? conn.getInputStream()
                    : conn.getErrorStream();

            String rawBody = readStream(stream);
            if (status < 200 || status >= 300) {
                String detail = extractErrorMessage(rawBody);
                throw new AIServiceException("HTTP " + status + (detail.isEmpty() ? "" : " - " + detail));
            }

            String content = extractAssistantContent(rawBody);
            if (content == null || content.trim().isEmpty()) {
                throw new AIServiceException("Respons kosong diterima daripada pelayan AI.");
            }
            return content.trim();
        } catch (AIServiceException e) {
            throw e;
        } catch (IOException e) {
            throw new AIServiceException("Ralat sambungan rangkaian ke ilmu.ai: " + e.getMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private String buildJsonPayload(String model, String prompt) {
        return "{"
                + "\"model\":\"" + escapeJson(model) + "\","
                + "\"messages\":["
                + "{\"role\":\"system\",\"content\":\"You are a helpful assistant for the Rent Tracker property and rental management application.\"},"
                + "{\"role\":\"user\",\"content\":\"" + escapeJson(prompt) + "\"}"
                + "],"
                + "\"temperature\":0.7"
                + "}";
    }

    private String readStream(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private String extractAssistantContent(String json) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        // Cari medan "content":"..." selepas "message" atau secara terus
        int contentIdx = json.indexOf("\"content\"");
        while (contentIdx != -1) {
            int colonIdx = json.indexOf(':', contentIdx + 9);
            if (colonIdx == -1) {
                break;
            }
            int quoteStart = json.indexOf('"', colonIdx + 1);
            if (quoteStart == -1) {
                break;
            }
            String extracted = readJsonStringAt(json, quoteStart);
            if (extracted != null && !extracted.isEmpty()) {
                return extracted;
            }
            contentIdx = json.indexOf("\"content\"", quoteStart + 1);
        }
        return null;
    }

    private String extractErrorMessage(String json) {
        if (json == null || json.isEmpty()) {
            return "";
        }
        int msgIdx = json.indexOf("\"message\"");
        if (msgIdx != -1) {
            int colonIdx = json.indexOf(':', msgIdx + 9);
            if (colonIdx != -1) {
                int quoteStart = json.indexOf('"', colonIdx + 1);
                if (quoteStart != -1) {
                    String msg = readJsonStringAt(json, quoteStart);
                    if (msg != null) {
                        return msg;
                    }
                }
            }
        }
        return json.length() > 160 ? json.substring(0, 160) + "..." : json;
    }

    private String readJsonStringAt(String json, int openQuoteIndex) {
        StringBuilder sb = new StringBuilder();
        boolean escaping = false;
        for (int i = openQuoteIndex + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaping) {
                switch (c) {
                    case '"':
                        sb.append('"');
                        break;
                    case '\\':
                        sb.append('\\');
                        break;
                    case '/':
                        sb.append('/');
                        break;
                    case 'b':
                        sb.append('\b');
                        break;
                    case 'f':
                        sb.append('\f');
                        break;
                    case 'n':
                        sb.append('\n');
                        break;
                    case 'r':
                        sb.append('\r');
                        break;
                    case 't':
                        sb.append('\t');
                        break;
                    case 'u':
                        if (i + 4 < json.length()) {
                            String hex = json.substring(i + 1, i + 5);
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                                i += 4;
                            } catch (NumberFormatException ex) {
                                sb.append("\\u").append(hex);
                                i += 4;
                            }
                        }
                        break;
                    default:
                        sb.append(c);
                        break;
                }
                escaping = false;
            } else if (c == '\\') {
                escaping = true;
            } else if (c == '"') {
                return sb.toString();
            } else {
                sb.append(c);
            }
        }
        return null;
    }

    private String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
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
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                    break;
            }
        }
        return sb.toString();
    }

    private String buildFallbackMessage(String prompt, String reason) {
        return "[Mod Fallback AI] Perkhidmatan AI ilmu.ai tidak dapat dihubungi buat masa ini ("
                + reason + ").\n"
                + "Cadangan pantas untuk soalan \"" + prompt + "\":\n"
                + "- Semak rekod bayaran tertunggak dan status sewaan unit dalam Rent Tracker.\n"
                + "- Pastikan fail config.txt wujud dan mengandungi API_KEY daripada console.ilmu.ai.\n"
                + "- Semak sambungan internet serta nama model/endpoint yang disokong oleh ilmu.ai.";
    }

    private void logInteraction(String prompt, String status, String output) {
        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String cleanPrompt = (prompt == null) ? "" : prompt.replace("\r", " ").replace("\n", " ");
        String cleanOutput = (output == null) ? "" : output.replace("\r", " ").replace("\n", " ");

        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(LOG_FILE, StandardCharsets.UTF_8, true))) {
            writer.write("[" + timestamp + "] [" + status + "] Prompt: " + cleanPrompt
                    + " | Response: " + cleanOutput);
            writer.newLine();
        } catch (IOException ignored) {
            // Elak ralat log daripada menghentikan aliran aplikasi
        }
    }
}