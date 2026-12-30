package api;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.sun.net.httpserver.HttpServer;

import db.DatabaseRepository;
import gr.aueb.para8.db.DatabaseManager;
import gr.aueb.para8.db.Elevator;

public class RestApiServer {

    private HttpServer server;
    private final int floorCount;
    private final int elevatorCount;
    private final List<Elevator> elevators;
    private final DatabaseManager database;
    private final DatabaseRepository repository;

    public RestApiServer(int floorCount, int elevatorCount) {
        if (floorCount < 3 || floorCount > 200
                || elevatorCount < 2 || elevatorCount > 20) {
            throw new IllegalArgumentException("Invalid building size");
        }

        this.floorCount = floorCount;
        this.elevatorCount = elevatorCount;

        if (DatabaseManager.class.getResource("/db.properties") == null) {
            // Demo elevators when db.properties is missing.
            this.database = null;
            this.repository = null;
            this.elevators = defaultElevators();
        } else {
            this.database = new DatabaseManager();
            this.database.connectToDatabase();
            this.repository = new DatabaseRepository(database.getConnection());
            this.elevators = loadElevators();
        }
    }

    private List<Elevator> loadElevators() {
        try {
            return new ArrayList<>(repository.getElevators());
        } catch (SQLException exception) {
            throw new IllegalStateException("could not read elevators", exception);
        }
    }

    private static List<Elevator> defaultElevators() {
        Elevator a = new Elevator("A", 8);
        Elevator b = new Elevator("B", 8);
        Elevator c = new Elevator("C", 8);
        b.setCurrentFloor(4);
        c.setCurrentFloor(9);
        return new ArrayList<>(List.of(a, b, c));
    }

    public void startServer() throws IOException {
        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 8080), 0);
        configureRoutes();
        server.start();
    }

    public void stopServer() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
        if (database != null) {
            database.closeConnection();
        }
    }

    public void configureRoutes() {
        server.createContext("/api/ride-requests",
                new ClientRestController(floorCount, elevators, repository));

        server.createContext("/api/elevators",
                new FleetRestController(elevators));

        server.createContext("/api/elevators/",
                new ElevatorRestController(floorCount, elevatorCount));

        EmergencyRestController emergencyController
                = new EmergencyRestController(elevators);
        server.createContext("/api/emergency", emergencyController);
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            System.out.println("Enter floors and elevators");
            return;
        }

        int floors = Integer.parseInt(args[0]);
        int elevators = Integer.parseInt(args[1]);

        RestApiServer server = new RestApiServer(floors, elevators);
        server.startServer();

        System.out.println("Server started on port 8080");
    }
}
