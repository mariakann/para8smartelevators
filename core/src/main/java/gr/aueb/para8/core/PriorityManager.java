package gr.aueb.para8.core;

import java.util.ArrayList;
import java.util.List;

import gr.aueb.para8.db.RideRequest;

public class PriorityManager {
    public List<RideRequest> evaluatePriority(List<RideRequest> rides) {
        if (rides == null) {
            throw new IllegalArgumentException("Rides are required.");
        }

        List<RideRequest> emergency = new ArrayList<>();
        List<RideRequest> meeting = new ArrayList<>();
        List<RideRequest> normal = new ArrayList<>();
        
        for (RideRequest ride : rides) {
            if (ride.getPriorityLevel() == RideRequest.EMERGENCY) {
                emergency.add(ride);
            } else if (ride.getPriorityLevel() == RideRequest.MEETING) {
                meeting.add(ride);
            } else {
                normal.add(ride);
            }
        }

        List<RideRequest> ordered = new ArrayList<>();
        ordered.addAll(emergency);
        ordered.addAll(meeting);
        ordered.addAll(normal);
        return ordered;
    }
}
