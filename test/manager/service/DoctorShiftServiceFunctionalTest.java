package manager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.DoctorManagerAssignment;
import admin.repository.DoctorManagerRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import manager.model.DoctorShift;
import notification.model.Notification;
import notification.service.NotificationService;
import shared.model.User;
import shared.repository.UserRepository;

class DoctorShiftServiceFunctionalTest {
    private final DoctorShiftService shifts = new DoctorShiftService();
    private final UserRepository users = new UserRepository();
    private final DoctorManagerRepository assignments = new DoctorManagerRepository();

    private final String tomorrow = LocalDate.now().plusDays(1).toString();
    private final User manager = user("U010", "Mary", "MANAGER");
    private final User otherManager = user("U011", "John", "MANAGER");
    private final User admin = user("U020", "Adam", "ADMIN");

    @BeforeEach
    void seed() throws IOException {
        Path usersFile = Path.of(FileConstants.USERS_FILE);
        Files.createDirectories(usersFile.getParent());
        for (String file : new String[]{FileConstants.USERS_FILE, FileConstants.DOCTOR_SHIFTS_FILE,
                FileConstants.DOCTOR_MANAGERS_FILE, FileConstants.NOTIFICATIONS_FILE}) {
            Files.deleteIfExists(Path.of(file));
        }
        users.addUser(user("U001", "Dr Tan", "DOCTOR"));
        users.addUser(user("U002", "Dr Lim", "DOCTOR"));
        users.addUser(user("P001", "Ali", "PATIENT"));
        users.addUser(manager);
        users.addUser(otherManager);
        users.addUser(admin);
        assignments.add(new DoctorManagerAssignment("U001", "U010"));
        assignments.add(new DoctorManagerAssignment("U002", "U011"));
        assignments.add(new DoctorManagerAssignment("U099", "U010")); // doctor since deleted

        SessionManager.setCurrentUser(manager);
    }

    @AfterEach
    void logOut() {
        SessionManager.logout();
    }

    private static User user(String id, String name, String role) {
        return User.create(id, id.toLowerCase(), "x", name, "M", "0123456789", id + "@h.com", role);
    }

    private void writeShiftRows(String... rows) throws IOException {
        Files.write(Path.of(FileConstants.DOCTOR_SHIFTS_FILE), List.of(rows));
    }

    @Test
    void managerCreatesShiftForTheirDoctor() {
        DoctorShift shift = shifts.createShift("U001", tomorrow, "09:00", "12:00");

        assertEquals("SH001", shift.getShiftId());
        assertEquals(1, shifts.getAllShifts().size());
    }

    @Test
    void doctorsAreToldWhenTheirShiftsAreAddedChangedOrRemoved() {
        String nextDay = LocalDate.now().plusDays(2).toString();
        users.addUser(user("U003", "Dr Wong", "DOCTOR"));
        assignments.add(new DoctorManagerAssignment("U003", "U010"));

        DoctorShift shift = shifts.createShift("U001", tomorrow, "09:00", "12:00");
        shifts.updateShift(shift.getShiftId(), "U001", nextDay, "10:00", "13:00");
        shifts.updateShift(shift.getShiftId(), "U003", nextDay, "10:00", "13:00");
        shifts.deleteShift(shift.getShiftId());

        assertTrue(new NotificationService().getInbox("U010").isEmpty());
        SessionManager.setCurrentUser(user("U001", "Dr Tan", "DOCTOR"));
        List<Notification> tan = new NotificationService().getInbox("U001");
        assertEquals(3, tan.size());
        assertEquals("SHIFT", tan.get(0).getType());
        assertEquals("You have a new shift on " + tomorrow + " from 09:00 to 12:00 (SH001).", tan.get(0).getMessage());
        assertEquals("Your shift on " + tomorrow + " from 09:00 to 12:00 has moved to " + nextDay
                + " from 10:00 to 13:00 (SH001).", tan.get(1).getMessage());
        assertEquals("Your shift on " + nextDay + " from 10:00 to 13:00 (SH001) was given to another doctor.",
                tan.get(2).getMessage());

        SessionManager.setCurrentUser(user("U003", "Dr Wong", "DOCTOR"));
        List<Notification> wong = new NotificationService().getInbox("U003");
        assertEquals(2, wong.size());
        assertEquals("You have a new shift on " + nextDay + " from 10:00 to 13:00 (SH001).", wong.get(0).getMessage());
        assertEquals("Your shift on " + nextDay + " from 10:00 to 13:00 (SH001) was cancelled.", wong.get(1).getMessage());
    }

    @Test
    void rejectsDoctorIdsThatAreNotExistingDoctors() {
        for (String doctorId : new String[]{"U010", "U020", "P001", "ZZZ", "u001", "U001|x", ""}) {
            assertThrows(IllegalArgumentException.class,
                    () -> shifts.createShift(doctorId, tomorrow, "09:00", "12:00"), doctorId);
        }
        assertTrue(shifts.getAllShifts().isEmpty());
    }

    @Test
    void rejectsUpdateThatMovesShiftToANonDoctor() {
        DoctorShift shift = shifts.createShift("U001", tomorrow, "09:00", "12:00");

        assertThrows(IllegalArgumentException.class,
                () -> shifts.updateShift(shift.getShiftId(), "U010", tomorrow, "09:00", "12:00"));
        assertEquals("U001", shifts.getAllShifts().get(0).getDoctorId());
    }

    @Test
    void managerCannotTouchAnotherManagersDoctors() throws IOException {
        writeShiftRows("SH001|U002|" + tomorrow + "|09:00|12:00");

        assertThrows(IllegalArgumentException.class, () -> shifts.createShift("U002", tomorrow, "13:00", "15:00"));
        assertThrows(IllegalArgumentException.class,
                () -> shifts.updateShift("SH001", "U001", tomorrow, "09:00", "12:00"));
        assertThrows(IllegalArgumentException.class, () -> shifts.deleteShift("SH001"));
        assertTrue(shifts.getAllShifts().isEmpty());

        SessionManager.setCurrentUser(otherManager);
        assertEquals(1, shifts.getAllShifts().size());
    }

    @Test
    void managerSeesOnlyTheirOwnExistingDoctors() {
        List<User> doctors = shifts.getDoctorsForManager();

        assertEquals(1, doctors.size());
        assertEquals("Dr Tan", doctors.get(0).getFullName());
    }

    @Test
    void rejectsPastDates() {
        String yesterday = LocalDate.now().minusDays(1).toString();

        assertThrows(IllegalArgumentException.class, () -> shifts.createShift("U001", yesterday, "09:00", "12:00"));
    }

    @Test
    void rejectsAShiftTodayThatHasAlreadyStarted() {
        String today = LocalDate.now().toString();

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> shifts.createShift("U001", today, "00:00", "00:01"));
        assertEquals("A shift cannot start in the past.", e.getMessage());
    }

    @Test
    void rejectsTimesThatAreNotStrictlyHHmm() {
        assertThrows(IllegalArgumentException.class, () -> shifts.createShift("U001", tomorrow, "9:00", "12:00"));
        assertThrows(IllegalArgumentException.class, () -> shifts.createShift("U001", tomorrow, "09:00:30", "12:00"));
        assertTrue(shifts.getAllShifts().isEmpty());
    }

    @Test
    void rosterSkipsRowsWithAnUnreadableDateOrTime() throws IOException {
        writeShiftRows("SH001|U001|" + tomorrow + "|09:00|12:00",
                "SH002|U001|" + tomorrow + "|nine|12:00",
                "SH003|U001|someday|13:00|14:00",
                "SH004|U001|" + tomorrow + "|13:00|2pm");

        List<DoctorShift> roster = shifts.getAllShifts();
        assertEquals(1, roster.size());
        assertEquals("SH001", roster.get(0).getShiftId());

        SessionManager.setCurrentUser(admin);
        assertEquals(1, shifts.getAllShifts().size());
    }

    @Test
    void keepsOverlapAndTimeChecks() {
        shifts.createShift("U001", tomorrow, "09:00", "12:00");

        assertThrows(IllegalArgumentException.class, () -> shifts.createShift("U001", tomorrow, "11:00", "13:00"));
        assertThrows(IllegalArgumentException.class, () -> shifts.createShift("U001", tomorrow, "15:00", "14:00"));
        shifts.createShift("U001", tomorrow, "12:00", "14:00");
        assertEquals(2, shifts.getAllShifts().size());
    }

    @Test
    void skipsCorruptedRowsWhenCheckingOverlap() throws IOException {
        writeShiftRows("SH050|U001|" + tomorrow + "|nine|12:00");

        DoctorShift shift = shifts.createShift("U001", tomorrow, "09:00", "12:00");

        assertEquals("SH051", shift.getShiftId());
    }

    @Test
    void newIdSurvivesAHugeExistingId() throws IOException {
        writeShiftRows("SH001|U001|" + tomorrow + "|08:00|09:00",
                "SH99999999999|U001|" + tomorrow + "|09:00|10:00");

        DoctorShift shift = shifts.createShift("U001", tomorrow, "13:00", "14:00");

        assertNotEquals("SH001", shift.getShiftId());
        assertNotEquals("SH99999999999", shift.getShiftId());
    }

    @Test
    void patientsCanReadShiftsButNotChangeThem() {
        shifts.createShift("U001", tomorrow, "09:00", "12:00");

        SessionManager.setCurrentUser(user("P001", "Ali", "PATIENT"));

        assertEquals(1, shifts.getShiftsForDoctor("U001").size());
        assertThrows(SecurityException.class, () -> shifts.createShift("U001", tomorrow, "13:00", "14:00"));
        assertThrows(SecurityException.class, () -> shifts.getAllShifts());
    }

    @Test
    void adminDeletesEveryShiftOfOneDoctor() throws IOException {
        writeShiftRows("SH001|U001|" + tomorrow + "|08:00|09:00",
                "SH002|U002|" + tomorrow + "|08:00|09:00",
                "SH003|U001|" + tomorrow + "|10:00|11:00");

        assertThrows(SecurityException.class, () -> shifts.deleteShiftsForDoctor("U001"));

        SessionManager.setCurrentUser(admin);
        assertEquals(2, shifts.deleteShiftsForDoctor("U001"));

        List<DoctorShift> left = shifts.getAllShifts();
        assertEquals(1, left.size());
        assertEquals("U002", left.get(0).getDoctorId());
        assertFalse(shifts.getShiftsForDoctor("U002").isEmpty());
    }
}
