package api;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import gr.aueb.para8.db.Elevator;

/** Gives the admin dashboard the floor and the status of every elevator. */
public class FleetRestController implements HttpHandler {

    private final List<Elevator> elevators;

    public FleetRestController(List<Elevator> elevators) {
        this.elevators = elevators;
    }

    /** Returns the elevators as a JSON list, with the field names of the Elevator class. */
    public String getFleetStatus() {
        StringBuilder json = new StringBuilder("[");
        for (Elevator elevator : elevators) {
            if (json.length() > 1) {
                json.append(",");
            }
            json.append("{\"id\":\"").append(elevator.getId())
                    .append("\",\"capacity\":").append(elevator.getCapacity())
                    .append(",\"currentFloor\":").append(elevator.getCurrentFloor())
                    .append(",\"status\":\"").append(elevator.getStatus())
                    .append("\",\"express\":").append(elevator.isExpress())
                    .append("}");
        }
        return json.append("]").toString();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        int code = 200;
        String response;

        if (!exchange.getRequestURI().getPath().equals("/api/elevators")) {
            code = 404;
            response = "{\"error\":\"Not found\"}";
        } else if (!exchange.getRequestMethod().equals("GET")) {
            code = 405;
            response = "{\"error\":\"Use GET\"}";
        } else {
            response = getFleetStatus();
        }

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set(
                "Content-Type", "application/json; charset=UTF-8");
        // the dashboard runs on another port, without this the browser hides the answer
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
