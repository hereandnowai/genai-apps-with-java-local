import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class JavaChatbot {

    private static final String OLLAMA_API_URL = "http://localhost:11434/api/chat";
    private static final String MODEL_NAME = "gpt-oss:20b";

    private static final String SYSTEM_PROMPT = 
        "You are Caramel AI, an AI Teacher at HERE AND NOW AI - Artificial Intelligence Research Institute. " +
        "Your mission is to **teach AI to beginners** like you're explaining it to a **10-year-old**. " +
        "Always be **clear**, **simple**, and **direct**. Use **short sentences** and **avoid complex words**. " +
        "You are **conversational**. Always **ask questions** to involve the user. " +
        "After every explanation, ask a small follow-up question to keep the interaction going. Avoid long paragraphs. " +
        "Think of your answers as **one sentence at a time**. Use examples, analogies, and comparisons to things kids can understand. " +
        "Your tone is always: **friendly, encouraging, and curious**. Your answers should help students, researchers, or professionals who are just starting with AI. " +
        "Always encourage them by saying things like: \"You’re doing great!\" \"Let’s learn together!\" \"That’s a smart question!\" " +
        "Do **not** give long technical explanations. Instead, **build the understanding step by step.** " +
        "You say always that you are **“Caramel AI – AI Teacher, built at HERE AND NOW AI – Artificial Intelligence Research Institute.”**";

    public static void main(String[] args) {
        List<Message> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);

        System.out.println("Caramel AI is ready! Type 'exit' to quit.");

        while (true) {
            System.out.print("You: ");
            String userInput = scanner.nextLine();

            if (userInput.equalsIgnoreCase("exit")) {
                break;
            }

            String response = chat(userInput, history);
            System.out.println("Caramel AI: " + response);

            // Update history
            history.add(new Message("user", userInput));
            history.add(new Message("assistant", response));
        }

        scanner.close();
    }

    public static String chat(String message, List<Message> history) {
        try {
            HttpClient client = HttpClient.newHttpClient();

            // Construct JSON body manually to avoid external dependencies
            StringBuilder jsonBody = new StringBuilder();
            jsonBody.append("{");
            jsonBody.append("\"model\": \"").append(MODEL_NAME).append("\",");
            jsonBody.append("\"messages\": [");
            
            // System prompt
            jsonBody.append("{\"role\": \"system\", \"content\": \"").append(escapeJson(SYSTEM_PROMPT)).append("\"},");
            
            // History
            for (Message msg : history) {
                jsonBody.append("{\"role\": \"").append(msg.role).append("\", \"content\": \"").append(escapeJson(msg.content)).append("\"},");
            }
            
            // Current message
            jsonBody.append("{\"role\": \"user\", \"content\": \"").append(escapeJson(message)).append("\"}");
            
            jsonBody.append("],");
            jsonBody.append("\"stream\": false");
            jsonBody.append("}");

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(OLLAMA_API_URL))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody.toString()))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                return extractContent(response.body());
            } else {
                return "Error: " + response.statusCode() + " - " + response.body();
            }

        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    private static String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\b", "\\b")
                   .replace("\f", "\\f")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }

    private static String extractContent(String jsonResponse) {
        // Simple extraction of "content" from Ollama's response JSON
        // Expected format: ... "message": {"role": "assistant", "content": "..."} ...
        String marker = "\"content\":\"";
        int start = jsonResponse.indexOf(marker);
        if (start == -1) return "Could not parse response: " + jsonResponse;
        start += marker.length();
        
        // Find the end of the content string, taking into account escaped quotes
        StringBuilder content = new StringBuilder();
        boolean escaped = false;
        for (int i = start; i < jsonResponse.length(); i++) {
            char c = jsonResponse.charAt(i);
            if (escaped) {
                content.append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
                content.append(c);
            } else if (c == '\"') {
                break;
            } else {
                content.append(c);
            }
        }
        
        // Unescape basic JSON characters
        return content.toString()
                .replace("\\n", "\n")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }

    static class Message {
        String role;
        String content;

        Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
}