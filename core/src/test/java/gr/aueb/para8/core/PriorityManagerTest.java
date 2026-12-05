package gr.aueb.para8.core;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import org.junit.jupiter.api.Test;

import gr.aueb.para8.db.RideRequest;

public class PriorityManagerTest {

    private final PriorityManager manager = new PriorityManager();

    @Test
    void servesEmergencyBeforeMeetingBeforeNormal() {
        RideRequest normal = new RideRequest(1L, 1, 3, RideRequest.NORMAL);
        RideRequest meeting = new RideRequest(2L, 2, 4, RideRequest.MEETING);
        RideRequest emergency = new RideRequest(3L, 5, 0, RideRequest.EMERGENCY);
        List<RideRequest> ordered = manager.evaluatePriority(List.of(normal, meeting, emergency));
        assertSame(emergency, ordered.get(0));
        assertSame(meeting, ordered.get(1));
        assertSame(normal, ordered.get(2));
    }
}
