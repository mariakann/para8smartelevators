package api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import gr.aueb.para8.db.Elevator;

public class ClientRestControllerTest {

    @Test
    public void choosesClosestElevator() throws Exception {
        ClientRestController controller = new ClientRestController(10);

        String elevatorId = controller.requestElevator(5, 1, 3);

        assertEquals("B", elevatorId);
    }

    @Test
    public void alarmBlocksTheSharedElevatorList() throws Exception {
        Elevator a = new Elevator("A", 8);
        Elevator b = new Elevator("B", 8);
        Elevator c = new Elevator("C", 8);
        b.setCurrentFloor(4);
        c.setCurrentFloor(9);
        List<Elevator> elevators = new ArrayList<>(List.of(a, b, c));

        ClientRestController rides
                = new ClientRestController(10, elevators, null);
        EmergencyRestController emergency
                = new EmergencyRestController(elevators);

        assertEquals("B", rides.requestElevator(5, 1, 3));

        emergency.triggerEmergency("FIRE");
        assertNull(rides.requestElevator(5, 1, 3));

        emergency.resetSystem();
        assertEquals("B", rides.requestElevator(5, 1, 3));
    }
}
