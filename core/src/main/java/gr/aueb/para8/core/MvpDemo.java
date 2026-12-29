package gr.aueb.para8.core;

import java.util.List;

import gr.aueb.para8.db.Elevator;
import gr.aueb.para8.db.RideRequest;

public class MvpDemo {

    public static void main(String[] args) {
        Elevator a = new Elevator("A", 8);
        Elevator b = new Elevator("B", 8);
        b.setCurrentFloor(4);
        Elevator c = new Elevator("C", 8);
        c.setCurrentFloor(9);
        c.setExpress(true);

        List<Elevator> elevators = List.of(a, b, c);
        List<RideRequest> rides = List.of(
                new RideRequest(1L, 5, 1, RideRequest.NORMAL),
                new RideRequest(2L, 5, 1, RideRequest.MEETING),
                new RideRequest(3L, 5, 1, RideRequest.EMERGENCY));

        System.out.println("A at 0, B at 4, C at 9.");

        List<RideRequest> ordered = new PriorityManager().evaluatePriority(rides);
        DispatchAlgorithm algorithm = new DispatchAlgorithm();

        for (RideRequest ride : ordered) {
            Elevator chosen = algorithm.chooseElevator(ride, elevators);
            System.out.println("Priority " + ride.getPriorityLevel()
                    + ": Elevator " + chosen.getId());
        }

        a.setStatus("EMERGENCY");
        b.setStatus("EMERGENCY");
        c.setStatus("EMERGENCY");

        Elevator afterAlarm = algorithm.chooseElevator(ordered.get(0), elevators);
        if (afterAlarm == null) {
            System.out.println("Alarm: nobody is free.");
        }
    }
}
