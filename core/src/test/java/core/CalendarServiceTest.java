
package core;

import db.DatabaseRepository;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.Clock;
import java.time.ZoneOffset;
import java.net.http.HttpClient;

import static org.junit.jupiter.api.Assertions.*;

class CalendarServiceTest {

    private final OffsetDateTime start =
            OffsetDateTime.parse("2026-12-20T10:00:00+02:00");

    private final OffsetDateTime end = start.plusHours(1);

    private final DatabaseRepository.MeetingAccess meeting =
            new DatabaseRepository.MeetingAccess(
                    1L, 9, "event123", start
            );

    // Δημιουργία δοκιμαστικής απάντησης Google Calendar
    private JsonObject createEvent(String status) {

        JsonObject event = new JsonObject();
        event.addProperty("status", status);

        JsonObject startObject = new JsonObject();
        startObject.addProperty("dateTime", start.toString());

        JsonObject endObject = new JsonObject();
        endObject.addProperty("dateTime", end.toString());

        event.add("start", startObject);
        event.add("end", endObject);

        return event;
    }

    // TEST 1: Έγκυρη συνάντηση
    @Test
    void validMeetingReturnsTrue() {

        JsonObject event = createEvent("confirmed");

        assertTrue(
            CalendarService.isValidMeeting(
                meeting, event, start.minusMinutes(10)
            )
        );
    }

    // TEST 2: Πολύ νωρίς για τη συνάντηση
    @Test
    void earlyMeetingReturnsFalse() {

        JsonObject event = createEvent("confirmed");

        assertFalse(
            CalendarService.isValidMeeting(
                meeting, event, start.minusMinutes(30)
            )
        );
    }

    // TEST 3: Συνάντηση σε εξέλιξη
    @Test
    void ongoingMeetingReturnsTrue() {

        JsonObject event = createEvent("confirmed");

        assertTrue(
            CalendarService.isValidMeeting(
                meeting, event, start.plusMinutes(20)
            )
        );
    }

    // TEST 4: Συνάντηση που έχει λήξει
    @Test
    void expiredMeetingReturnsFalse() {

        JsonObject event = createEvent("confirmed");

        assertFalse(
            CalendarService.isValidMeeting(
                meeting, event, end.plusMinutes(1)
            )
        );
    }

    // TEST 5: Ακυρωμένη συνάντηση
    @Test
    void cancelledMeetingReturnsFalse() {

        JsonObject event = createEvent("cancelled");

        assertFalse(
            CalendarService.isValidMeeting(
                meeting, event, start
            )
        );
    }

    // TEST 6: Διαφορετική ώρα συνάντησης στη βάση
    @Test
    void incorrectMeetingTimeReturnsFalse() {

        JsonObject event = createEvent("confirmed");

        DatabaseRepository.MeetingAccess wrongMeeting =
                new DatabaseRepository.MeetingAccess(
                    1L,
                    9,
                    "event123",
                    start.plusHours(1)
                );

        assertFalse(
            CalendarService.isValidMeeting(
                wrongMeeting, event, start
            )
        );
    }

    // TEST 7: Ελλιπή στοιχεία συνάντησης
    @Test
    void missingMeetingDetailsReturnsFalse() {

        JsonObject event = new JsonObject();
        event.addProperty("status", "confirmed");

        assertFalse(
            CalendarService.isValidMeeting(
                meeting, event, start
            )
        );
    }

    // TEST 8: Απουσία στοιχείων εξουσιοδότησης Google
    @Test
    void missingCredentialsReturnsFalse() throws Exception {

        CalendarService service = new CalendarService(
                null,
                HttpClient.newHttpClient(),
                null,
                null,
                Clock.fixed(start.toInstant(), ZoneOffset.UTC)
        );

        assertFalse(service.authenticate());
    }
}
