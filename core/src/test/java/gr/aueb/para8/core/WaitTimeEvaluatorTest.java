package gr.aueb.para8.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import gr.aueb.para8.db.Elevator;
import gr.aueb.para8.db.RideRequest;

public class WaitTimeEvaluatorTest {
    @Test
    void averageOfTwoCalls() {
        Elevator a = new Elevator("A", 8);

        RideRequest first = new RideRequest(1L, 3, 10, RideRequest.NORMAL);
        RideRequest second = new RideRequest(2L, 1, 10, RideRequest.NORMAL);

        WaitTimeEvaluator evaluator = new WaitTimeEvaluator();
        double average = evaluator.averageWaitTime(List.of(first, second), List.of(a));

        assertEquals(4, average, 0.001);
    }

    @Test
    void averagesAreSeparatePerPriority() {
        Elevator a = new Elevator("A", 8);

        RideRequest emergency = new RideRequest(1L, 1, 10, RideRequest.EMERGENCY);
        RideRequest meeting1 = new RideRequest(2L, 3, 10, RideRequest.MEETING);
        RideRequest meeting2 = new RideRequest(3L, 5, 10, RideRequest.MEETING);
        RideRequest normal = new RideRequest(4L, 6, 10, RideRequest.NORMAL);

        List<RideRequest> rides = List.of(emergency, meeting1, meeting2, normal);

        WaitTimeEvaluator evaluator = new WaitTimeEvaluator();

        assertEquals(2.0, evaluator.averageWaitTimeFor(rides, List.of(a), RideRequest.EMERGENCY), 0.001);
        assertEquals(8.0, evaluator.averageWaitTimeFor(rides, List.of(a), RideRequest.MEETING), 0.001);
        assertEquals(12.0, evaluator.averageWaitTimeFor(rides, List.of(a), RideRequest.NORMAL), 0.001);
    }
}
