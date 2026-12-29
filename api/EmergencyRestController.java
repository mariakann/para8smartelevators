package api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import gr.aueb.para8.db.Elevator;

public class EmergencyRestController implements HttpHandler {

    private final List<Elevator> elevators;
    private String lastEventType;

    public EmergencyRestController() {
        this(defaultElevators());
    }

    public EmergencyRestController(List<Elevator> elevators) {
        this.elevators = elevators;
    }

    private static List<Elevator> defaultElevators() {
        Elevator a = new Elevator("A", 8);
        Elevator b = new Elevator("B", 8);
        Elevator c = new Elevator("C", 8);
        b.setCurrentFloor(4);
        c.setCurrentFloor(9);
        return new ArrayList<>(List.of(a, b, c));
    }

    public String triggerEmergency(String eventType) {
        String event = (eventType == null || eventType.isBlank())
                ? "GENERAL_EMERGENCY"
                : eventType.trim();
        this.lastEventType = event;

        for (Elevator elevator : elevators) {
            elevator.setStatus("EMERGENCY");
        }

        return "{\"eventType\":\"" + escapeJson(event)
                + "\",\"availableElevators\":0,\"message\":\"No available elevator\"}";
    }

    public List<String> getElevatorIds() {
        List<String> ids = new ArrayList<>();
        for (Elevator elevator : elevators) {
            ids.add(elevator.getId());
        }
        return ids;
    }

    public List<String> getElevatorStatuses() {
        List<String> statuses = new ArrayList<>();
        for (Elevator elevator : elevators) {
            statuses.add(elevator.getStatus());
        }
        return statuses;
    }

    public String getLastEventType() {
        return lastEventType;
    }

    public void resetSystem() {
        for (Elevator elevator : elevators) {
            elevator.setStatus(Elevator.IDLE);
        }
        this.lastEventType = null;
    }

    public boolean isAvailable(int index) {
        if (index < 0 || index >= elevators.size()) {
            return false;
        }
        return elevators.get(index).isAvailable();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        if ("OPTIONS".equalsIgnoreCase(method)) {
            addCorsHeaders(exchange);
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        if ("GET".equalsIgnoreCase(method)) {
            String json = buildStatusJson();
            sendJson(exchange, 200, json);
            return;
        }

        if (!"POST".equalsIgnoreCase(method)) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }

        String body = readBody(exchange.getRequestBody());

        if (path != null && path.endsWith("/reset")) {
            resetSystem();
            String json = "{\"status\":\"IDLE\",\"lastEventType\":null,\"availableElevators\":"
                    + countAvailableElevators() + "}";
            sendJson(exchange, 200, json);
            return;
        }

        if (path != null && (path.endsWith("/alarm") || path.endsWith("/emergency") || path.endsWith("/emergency/"))) {
            String eventType = extractEventType(body);
            String json = triggerEmergency(eventType);
            sendJson(exchange, 200, json);
            return;
        }

        sendJson(exchange, 404, "{\"error\":\"Not found\"}");
    }

    private int countAvailableElevators() {
        int count = 0;
        for (int i = 0; i < elevators.size(); i++) {
            if (isAvailable(i)) {
                count++;
            }
        }
        return count;
    }

    private String buildStatusJson() {
        String eventJson = (lastEventType == null)
                ? "null"
                : "\"" + escapeJson(lastEventType) + "\"";
        return "{\"lastEventType\":" + eventJson
                + ",\"availableElevators\":" + countAvailableElevators()
                + ",\"statuses\":" + toJsonArray(getElevatorStatuses()) + "}";
    }

    private String toJsonArray(List<String> items) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\"").append(escapeJson(items.get(i))).append("\"");
        }
        sb.append("]");
        return sb.toString();
    }

    private String extractEventType(String body) {
        if (body == null || body.isBlank()) {
            return "GENERAL_EMERGENCY";
        }
        String trimmed = body.trim();
        int keyIndex = trimmed.indexOf("\"eventType\"");
        if (keyIndex < 0) {
            return trimmed;
        }
        int colonIndex = trimmed.indexOf(':', keyIndex);
        if (colonIndex < 0) {
            return "GENERAL_EMERGENCY";
        }
        int firstQuote = trimmed.indexOf('"', colonIndex + 1);
        if (firstQuote < 0) {
            return "GENERAL_EMERGENCY";
        }
        int secondQuote = trimmed.indexOf('"', firstQuote + 1);
        if (secondQuote < 0) {
            return "GENERAL_EMERGENCY";
        }
        return trimmed.substring(firstQuote + 1, secondQuote);
    }

    private String readBody(InputStream inputStream) throws IOException {
        try (InputStream in = inputStream) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        addCorsHeaders(exchange);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
