
package db;

import java.time.OffsetDateTime;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;

import gr.aueb.para8.db.Elevator;
import gr.aueb.para8.db.RideRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class DatabaseRepositoryTest {

    private DatabaseRepository repository;
    private PreparedStatement statement;
    private ResultSet rows;

    @BeforeEach
    void setUp() throws SQLException {

        Connection connection = mock(Connection.class);

        statement = mock(PreparedStatement.class);
        rows = mock(ResultSet.class);

        when(connection.prepareStatement(anyString()))
                .thenReturn(statement);

        repository = new DatabaseRepository(connection);
    }

    // TEST 1: Ανάκτηση ανελκυστήρων
    @Test
    void getElevatorsReadsEachElevatorWithItsFloorAndStatus()
            throws SQLException {

        when(statement.executeQuery()).thenReturn(rows);
        when(rows.next()).thenReturn(true, true, false);
        when(rows.getString("id")).thenReturn("A", "B");
        when(rows.getInt("capacity")).thenReturn(8, 10);

        when(rows.getObject("current_floor", Integer.class))
                .thenReturn(0, 4);

        when(rows.getString("status"))
                .thenReturn("IDLE", "MOVING");

        List<Elevator> elevators = repository.getElevators();

        assertEquals(2, elevators.size());

        Elevator first = elevators.get(0);

        assertEquals("A", first.getId());
        assertEquals(0, first.getCurrentFloor());
        assertEquals("IDLE", first.getStatus());
        assertEquals(8, first.getCapacity());

        Elevator second = elevators.get(1);

        assertEquals("B", second.getId());
        assertEquals(4, second.getCurrentFloor());
        assertEquals("MOVING", second.getStatus());
        assertEquals(10, second.getCapacity());
    }

    // TEST 2: Αποθήκευση αιτήματος ανελκυστήρα
    @Test
    void saveRideRequestBindsRideFieldsAndReturnsGeneratedId()
            throws SQLException {

        RideRequest ride = new RideRequest(
                12L, 2, 7, RideRequest.NORMAL
        );

        when(statement.executeQuery()).thenReturn(rows);
        when(rows.next()).thenReturn(true);
        when(rows.getLong("id")).thenReturn(42L);

        long savedId = repository.saveRideRequest(ride);

        verify(statement).setObject(1, 12L, Types.BIGINT);
        verify(statement).setInt(2, 2);
        verify(statement).setInt(3, 7);
        verify(statement).setInt(4, RideRequest.NORMAL);
        verify(statement).setObject(5, null, Types.BIGINT);

        assertEquals(42L, savedId);
        assertEquals(42L, ride.getId());
    }

    // TEST 3: Ανάθεση ανελκυστήρα
    @Test
    void assignElevatorReportsWhetherAPendingRideWasUpdated()
            throws SQLException {

        when(statement.executeUpdate()).thenReturn(1, 0);

        assertTrue(repository.assignElevator(42L, "B"));

        verify(statement).setString(1, "B");
        verify(statement).setString(2, RideRequest.ASSIGNED);
        verify(statement).setLong(3, 42L);
        verify(statement).setString(4, RideRequest.PENDING);

        assertFalse(repository.assignElevator(42L, "B"));
    }

    // TEST 4: Έγκυρος κωδικός συνάντησης
    @Test
    void validAccessCodeReturnsMeeting() throws SQLException {

        OffsetDateTime start =
                OffsetDateTime.now().plusMinutes(10);

        when(statement.executeQuery()).thenReturn(rows);
        when(rows.next()).thenReturn(true, false);
        when(rows.getLong("id")).thenReturn(1L);
        when(rows.getInt("floor_id")).thenReturn(9);

        when(rows.getString("calendar_event_id"))
                .thenReturn("event123");

        when(rows.getObject("start_time", OffsetDateTime.class))
                .thenReturn(start);

        var result = repository.verifyAccessCode("MEET123");

        assertTrue(result.isPresent());

        assertEquals(1L, result.get().meetingId());
        assertEquals(9, result.get().floorNumber());
        assertEquals("event123", result.get().calendarEventId());
        assertEquals(start, result.get().startTime());

        verify(statement).setString(
                1, AccessCode.generateHash("MEET123")
        );
    }

    // TEST 5: Λανθασμένος κωδικός
    @Test
    void invalidAccessCodeReturnsEmpty() throws SQLException {

        when(statement.executeQuery()).thenReturn(rows);
        when(rows.next()).thenReturn(false);

        var result = repository.verifyAccessCode("WRONG");

        assertTrue(result.isEmpty());
    }

    // TEST 6: Κενός ή null κωδικός
    @Test
    void emptyAccessCodeReturnsEmpty() throws SQLException {

        assertTrue(repository.verifyAccessCode("").isEmpty());
        assertTrue(repository.verifyAccessCode(" ").isEmpty());
        assertTrue(repository.verifyAccessCode(null).isEmpty());

        verifyNoInteractions(statement, rows);
    }

    // TEST 7: Κωδικός με πολλαπλές αντιστοιχίσεις
    @Test
    void duplicateAccessCodeReturnsEmpty() throws SQLException {

        when(statement.executeQuery()).thenReturn(rows);
        when(rows.next()).thenReturn(true, true);

        var result = repository.verifyAccessCode("MEET123");

        assertTrue(result.isEmpty());
    }

    // TEST 8: Επιτυχής αποθήκευση συμβάντος
    @Test
    void saveAuditLogReturnsGeneratedId() throws SQLException {

        OffsetDateTime timestamp = OffsetDateTime.now();

        AuditLog log = new AuditLog(
                1,
                "MEETING_VERIFIED",
                "Meeting successfully verified",
                timestamp
        );

        when(statement.executeQuery()).thenReturn(rows);
        when(rows.next()).thenReturn(true);
        when(rows.getLong("id")).thenReturn(10L);

        long result = repository.saveAuditLog(log);

        assertEquals(10L, result);

        verify(statement).setString(1, "MEETING_VERIFIED");

        verify(statement).setString(
                2, "Meeting successfully verified"
        );

        verify(statement).setObject(3, timestamp);
    }

    // TEST 9: Αποτυχία αποθήκευσης συμβάντος
    @Test
    void saveAuditLogThrowsExceptionWhenNoIdReturned()
            throws SQLException {

        AuditLog log = new AuditLog(
                1,
                "MEETING_REJECTED",
                "Invalid meeting code",
                OffsetDateTime.now()
        );

        when(statement.executeQuery()).thenReturn(rows);
        when(rows.next()).thenReturn(false);

        assertThrows(
                SQLException.class,
                () -> repository.saveAuditLog(log)
        );
    }

@Test
void onlyElevatorCIsExpress() throws SQLException {

    // Arrange - Προετοιμασία δεδομένων
    when(statement.executeQuery()).thenReturn(rows);

    when(rows.next())
            .thenReturn(true, true, true, false);

    when(rows.getString("id"))
            .thenReturn("A", "B", "C");

    when(rows.getInt("capacity"))
            .thenReturn(8);

    when(rows.getObject("current_floor", Integer.class))
            .thenReturn(0, 4, 9);

    when(rows.getString("status"))
            .thenReturn("IDLE");

    // Act - Εκτέλεση μεθόδου
    List<Elevator> elevators = repository.getElevators();

    // Assert - Έλεγχος αποτελεσμάτων
    assertEquals(3, elevators.size());

    assertFalse(elevators.get(0).isExpress());
    assertFalse(elevators.get(1).isExpress());
    assertTrue(elevators.get(2).isExpress());
}

@Test
void expiredAccessCodeCannotBeValidated() {

    String code = "EXPIRED";

    AccessCode expiredCode = new AccessCode(
            1,
            1,
            AccessCode.generateHash(code),
            true,
            OffsetDateTime.now().minusMinutes(10)
    );

    assertTrue(expiredCode.isExpired());
    assertFalse(expiredCode.validateCode(code));
}

@Test
void expiredAccessCodeReturnsEmpty() throws SQLException {

    when(statement.executeQuery()).thenReturn(rows);
    when(rows.next()).thenReturn(false);

    assertTrue(
        repository.verifyAccessCode("EXPIRED").isEmpty()
    );

    verify(statement).setString(
        1, AccessCode.generateHash("EXPIRED")
    );
}

}
