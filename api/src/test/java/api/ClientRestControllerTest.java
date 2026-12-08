package api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

public class ClientRestControllerTest {

    @Test
    public void choosesClosestElevator() throws Exception {
        ClientRestController controller = new ClientRestController(10);

        String elevatorId = controller.requestElevator(5, 1, 3);

        assertEquals("B", elevatorId);
    }
            @Test
        public void choosesExpressElevatorForMeeting() throws Exception {
            ClientRestController controller = new ClientRestController(10);

            String elevatorId = controller.requestElevator(5, 1, 2);

            assertEquals("C", elevatorId);
        }

}
