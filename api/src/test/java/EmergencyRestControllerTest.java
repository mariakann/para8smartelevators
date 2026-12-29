
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import api.EmergencyRestController;

class EmergencyRestControllerTest {

    @Test
    void emergencyBlocksExpressCabinCAndResetRestoresIdle() {
        EmergencyRestController controller = new EmergencyRestController();

        String response = controller.triggerEmergency("FIRE");
        assertEquals("FIRE", controller.getLastEventType());

        List<String> elevatorIds = controller.getElevatorIds();
        int expressIndex = elevatorIds.indexOf("C");
        assertTrue(expressIndex >= 0, "Expected express elevator C in elevator list");

        List<String> statuses = controller.getElevatorStatuses();
        for (int i = 0; i < statuses.size(); i++) {
            assertNotEquals("IDLE", statuses.get(i));
            assertFalse(controller.isAvailable(i));
        }

        String meetingCode = "MEET9";
        assertFalse(
                controller.isAvailable(expressIndex),
                "Expected express elevator C to be unavailable for meeting request (" + meetingCode + ") during alarm"
        );
        assertNotEquals("IDLE", statuses.get(expressIndex));

        assertTrue(response.contains("\"availableElevators\":0"));
        assertTrue(response.contains("No available elevator"));

        controller.resetSystem();
        assertNull(controller.getLastEventType());

        List<String> resetStatuses = controller.getElevatorStatuses();
        for (int i = 0; i < resetStatuses.size(); i++) {
            assertEquals("IDLE", resetStatuses.get(i));
            assertTrue(controller.isAvailable(i));
        }

        assertEquals("IDLE", resetStatuses.get(expressIndex));
        assertTrue(controller.isAvailable(expressIndex));
    }
}
