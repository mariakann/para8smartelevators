package api;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import db.DatabaseRepository;
import gr.aueb.para8.core.DispatchAlgorithm;
import gr.aueb.para8.db.Elevator;
import gr.aueb.para8.db.RideRequest;

public class ClientRestController implements HttpHandler {

    private final int floorCount;
    private final DatabaseRepository repository;
    private final List<Elevator> elevators;

    public ClientRestController(int floorCount) {
        this(floorCount, null, null);
    }

    public ClientRestController(int floorCount,
            DatabaseRepository repository) {
        this(floorCount, null, repository);
    }

    public ClientRestController(int floorCount, List<Elevator> elevators,
            DatabaseRepository repository) {
        this.floorCount = floorCount;
        this.elevators = elevators;
        this.repository = repository;
    }

    public String requestElevator(int origin, int destination,
            int priority) throws SQLException {

        RideRequest ride = new RideRequest(
                null, origin, destination, priority);
        List<Elevator> rideElevators;

        if (this.elevators != null) {
            rideElevators = this.elevators;
        } else if (repository == null) {
            Elevator a = new Elevator("A", 8);
            Elevator b = new Elevator("B", 8);
            Elevator c = new Elevator("C", 8);

            b.setCurrentFloor(4);
            c.setCurrentFloor(9);
            rideElevators = List.of(a, b, c);
        } else {
            rideElevators = repository.getElevators();
        }

        DispatchAlgorithm algorithm = new DispatchAlgorithm();
        Elevator chosen = algorithm.chooseElevator(ride, rideElevators);
        if (chosen == null) {
            return null;
        }

        if (repository != null) {
            long rideId = repository.saveRideRequest(ride);

            if (!repository.assignElevator(rideId, chosen.getId())) {
                throw new SQLException("Could not assign elevator");
            }
        }

        return chosen.getId();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        int code = 200;
        String response;
        String path = exchange.getRequestURI().getPath();

        if (!path.equals("/api/ride-requests")) {
            code = 404;
            response = "{\"error\":\"Not found\"}";
        } else if (!exchange.getRequestMethod().equals("POST")) {
            code = 405;
            response = "{\"error\":\"Use POST\"}";
        } else {
            try {
                String body = new String(
                        exchange.getRequestBody().readAllBytes(),
                        StandardCharsets.UTF_8).trim();

                if (!body.startsWith("{") || !body.endsWith("}")) {
                    throw new IllegalArgumentException();
                }

                Map<String, Integer> values = new HashMap<>();
                String data = body.substring(1, body.length() - 1);

                for (String field : data.split(",", -1)) {
                    String[] pair = field.split(":", -1);

                    if (pair.length != 2) {
                        throw new IllegalArgumentException();
                    }

                    String name = pair[0].trim();

                    if (!name.matches(
                            "\"(origin|destination|priority)\"")) {
                        throw new IllegalArgumentException();
                    }

                    name = name.substring(1, name.length() - 1);
                    int number = Integer.parseInt(pair[1].trim());

                    if (values.put(name, number) != null) {
                        throw new IllegalArgumentException();
                    }
                }

                if (values.size() != 3
                        || values.get("origin") < 0
                        || values.get("origin") >= floorCount
                        || values.get("destination") < 0
                        || values.get("destination") >= floorCount
                        || values.get("origin").equals(
                                values.get("destination"))
                        || values.get("priority") < 1
                        || values.get("priority") > 3) {
                    throw new IllegalArgumentException();
                }

                String elevatorId = requestElevator(
                        values.get("origin"),
                        values.get("destination"),
                        values.get("priority"));

                if (elevatorId == null) {
                    code = 503;
                    response = "{\"error\":"
                            + "\"No available elevator\"}";
                } else {
                    response = "{\"elevatorId\":\"" + elevatorId
                            + "\"}";
                }
            } catch (IllegalArgumentException e) {
                code = 400;
                response = "{\"error\":\"Invalid request\"}";
            } catch (SQLException e) {
                code = 500;
                response = "{\"error\":\"Database error\"}";
            }
        }

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set(
                "Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(code, bytes.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
