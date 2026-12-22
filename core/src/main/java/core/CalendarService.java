
package core;

import db.DatabaseRepository;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;

public class CalendarService {

    private final DatabaseRepository repository;
    private final HttpClient httpClient;
    private final String calendarId;
    private final String accessToken;
    private final Clock clock;

    public CalendarService() {
        this(null);
    }

    public CalendarService(DatabaseRepository repository) {
        this(
            repository,
            HttpClient.newHttpClient(),
            System.getenv("GOOGLE_CALENDAR_ID"),
            System.getenv("GOOGLE_CALENDAR_ACCESS_TOKEN"),
            Clock.systemUTC()
        );
    }

    public CalendarService(
            DatabaseRepository repository,
            HttpClient httpClient,
            String calendarId,
            String accessToken,
            Clock clock) {

        this.repository = repository;
        this.httpClient = httpClient;
        this.calendarId = calendarId;
        this.accessToken = accessToken;
        this.clock = clock;
    }

    public boolean authenticate()
            throws IOException, InterruptedException {

        if (calendarId == null || calendarId.isBlank()
                || accessToken == null || accessToken.isBlank()) {
            return false;
        }

        String encodedId = URLEncoder.encode(
                calendarId, StandardCharsets.UTF_8
        ).replace("+", "%20");

        String url =
                "https://www.googleapis.com/calendar/v3/calendars/"
                + encodedId + "/events?maxResults=1";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build();

        HttpResponse<Void> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.discarding()
        );

        return response.statusCode() == 200;
    }

    public static boolean isValidMeeting(
            DatabaseRepository.MeetingAccess meeting,
            JsonObject event,
            OffsetDateTime now) {

        if (meeting == null || event == null || now == null) {
            return false;
        }

        try {
            String status = event.get("status").getAsString();

            if (!"confirmed".equals(status)) {
                return false;
            }

            OffsetDateTime start = OffsetDateTime.parse(
                event.getAsJsonObject("start")
                     .get("dateTime").getAsString()
            );

            OffsetDateTime end = OffsetDateTime.parse(
                event.getAsJsonObject("end")
                     .get("dateTime").getAsString()
            );

            if (meeting.startTime() == null
                    || !meeting.startTime().isEqual(start)) {
                return false;
            }

            if (!end.isAfter(start)) {
                return false;
            }

            return !now.isBefore(start.minusMinutes(15))
                    && now.isBefore(end);

        } catch (RuntimeException e) {
            return false;
        }
    }
}
