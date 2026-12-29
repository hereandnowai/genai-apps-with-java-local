import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class JavaRagBot {

    private static final String OLLAMA_API_URL = "http://localhost:11434/api/chat";
    private static final String MODEL_NAME = "gpt-oss:20b";
    private static final String CONTEXT_URL = "https://raw.githubusercontent.com/hereandnowai/vac/refs/heads/master/prospectus-context.txt";

    private static String context = "";

    public static void main(String[] args) {
        System.out.println("Fetching context from: " + CONTEXT_URL);
        context = fetchContext(CONTEXT_URL);
        
        if (context.startsWith("Error")) {
            System.err.println(context);
            System.out.println("Proceeding without context...");
            context = "No context available.";
        } else {
            System.out.println("Context loaded successfully!");
        }

        List<Message> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);

        System.out.println("Caramel AI (RAG) is ready! Type 'exit' to quit.");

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

    private static String fetchContext(String urlString) {
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(urlString))
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                return response.body();
            } else {
                return "Error fetching context: " + response.statusCode();
            }
        } catch (Exception e) {
            return "Error fetching context: " + e.getMessage();
        }
    }

    public static String chat(String message, List<Message> history) {
        try {
            HttpClient client = HttpClient.newHttpClient();

            String systemPrompt = "You are Caramel AI an ai assistant built by HERE AND NOW AI. " +
                                 "Answer the user's questions based only on the following context: \n\n" + context;

            // Construct JSON body manually to avoid external dependencies
            StringBuilder jsonBody = new StringBuilder();
            jsonBody.append("{");
            jsonBody.append("\"model\": \"").append(MODEL_NAME).append("\",");
            jsonBody.append("\"messages\": [");
            
            // System prompt
            jsonBody.append("{\"role\": \"system\", \"content\": \"").append(escapeJson(systemPrompt)).append("\"},");
            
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
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\b", "\\b")
                   .replace("\f", "\\f")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }

    private static String extractContent(String jsonResponse) {
        String marker = "\"content\":\"";
        int start = jsonResponse.indexOf(marker);
        if (start == -1) return "Could not parse response: " + jsonResponse;
        start += marker.length();
        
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
