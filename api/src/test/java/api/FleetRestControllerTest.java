package api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

import gr.aueb.para8.db.Elevator;

public class FleetRestControllerTest {

    private List<Elevator> elevators;
    private FleetRestController fleet;

    @BeforeEach
    public void setUp() {
        Elevator b = new Elevator("B", 8);
        Elevator c = new Elevator("C", 8);
        b.setCurrentFloor(4);
        c.setCurrentFloor(9);
        c.setExpress(true);
        elevators = List.of(b, c);
        fleet = new FleetRestController(elevators);
    }

    @Test
    public void listsFloorAndStatusOfEveryElevator() {
        assertEquals("[{\"id\":\"B\",\"capacity\":8,\"currentFloor\":4,"
                + "\"status\":\"IDLE\",\"express\":false},"
                + "{\"id\":\"C\",\"capacity\":8,\"currentFloor\":9,"
                + "\"status\":\"IDLE\",\"express\":true}]",
                fleet.getFleetStatus());
    }

    @Test
    public void showsTheAlarmAndTheReset() {
        EmergencyRestController emergency = new EmergencyRestController(elevators);
        String beforeAlarm = fleet.getFleetStatus();

        emergency.triggerEmergency("FIRE");
        assertEquals(beforeAlarm.replace("IDLE", "EMERGENCY"), fleet.getFleetStatus());

        emergency.resetSystem();
        assertEquals(beforeAlarm, fleet.getFleetStatus());
    }

    @Test
    public void answersOnlyToGetOnItsOwnPath() throws Exception {
        // port 0 picks a free port, so a running server on 8080 does not matter
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/elevators", fleet);
        server.start();

        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/elevators";

            HttpResponse<String> list = send(HttpRequest.newBuilder(URI.create(url)));
            assertEquals(200, list.statusCode());
            assertEquals(fleet.getFleetStatus(), list.body());
            assertEquals("*", list.headers()
                    .firstValue("Access-Control-Allow-Origin").orElse(""));

            assertEquals(405, send(HttpRequest.newBuilder(URI.create(url))
                    .POST(HttpRequest.BodyPublishers.noBody())).statusCode());
            assertEquals(404, send(HttpRequest.newBuilder(URI.create(url + "X"))).statusCode());
        } finally {
            server.stop(0);
        }
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return HttpClient.newHttpClient()
                .send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
