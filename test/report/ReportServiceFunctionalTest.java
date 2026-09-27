package report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.Department;
import admin.repository.DepartmentRepository;
import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import billing.model.Billing;
import billing.repository.BillingRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import manager.model.DoctorShift;
import manager.repository.DoctorShiftRepository;
import patient.model.Feedback;
import patient.repository.FeedbackRepository;
import shared.model.User;
import shared.repository.UserRepository;

class ReportServiceFunctionalTest {
    private final ReportService reports = new ReportService();
    private final UserRepository users = new UserRepository();
    private final AppointmentRepository appointments = new AppointmentRepository();
    private final FeedbackRepository feedback = new FeedbackRepository();
    private final DepartmentRepository departments = new DepartmentRepository();
    private final BillingRepository bills = new BillingRepository();
    private final DoctorShiftRepository shifts = new DoctorShiftRepository();

    @BeforeEach
    void seedHospital() throws IOException {
        Path usersFile = Path.of(FileConstants.USERS_FILE);
        Files.createDirectories(usersFile.getParent());
        for (String file : new String[]{FileConstants.USERS_FILE, FileConstants.APPOINTMENTS_FILE,
                FileConstants.FEEDBACK_FILE, FileConstants.DEPARTMENTS_FILE,
                FileConstants.BILLING_FILE, FileConstants.DOCTOR_SHIFTS_FILE}) {
            Files.deleteIfExists(Path.of(file));
        }
        users.addUser(user("U001", "Dr Tan", "DOCTOR"));
        users.addUser(user("U002", "Dr Lim", "DOCTOR"));
        users.addUser(user("P001", "Ali", "PATIENT"));
        users.addUser(user("P002", "Siti", "PATIENT"));
        users.addUser(user("P003", "Raj", "PATIENT"));
        User manager = user("U010", "Mary", "MANAGER");
        users.addUser(manager);

        appointments.addAppointment(new Appointment("A001", "P001", "U001", "2026-10-01", "09:00", "BOOKED"));
        appointments.addAppointment(new Appointment("A002", "P002", "U001", "2026-10-01", "10:00", "BOOKED"));
        appointments.addAppointment(new Appointment("A003", "P003", "U002", "2026-10-01", "09:00", "BOOKED"));

        feedback.addFeedback(new Feedback("P001", "U001", 5, "Great"));
        feedback.addFeedback(new Feedback("P002", "U001", 3, "OK"));
        feedback.addFeedback(new Feedback("P003", "U002", 4, "Good"));

        departments.addDepartment(new Department("D001", "Cardiology", "Heart", List.of("U001", "U002")));
        departments.addDepartment(new Department("D002", "Neurology", "Brain", List.of()));

        SessionManager.setCurrentUser(manager);
    }

    @AfterEach
    void logOut() {
        SessionManager.logout();
    }

    private User user(String id, String name, String role) {
        return User.create(id, id.toLowerCase(), "x", name, "M", "0123456789", id + "@h.com", role);
    }

    @Test
    void countsPatientsDoctorsAndAppointmentsFromTheirFiles() {
        HospitalReport report = reports.generateReport();

        assertEquals(3, report.getTotalPatients());
        assertEquals(2, report.getTotalDoctors());
        assertEquals(3, report.getTotalAppointments());
    }

    @Test
    void leavesCancelledAppointmentsOutOfTotalAndDepartmentCounts() {
        appointments.addAppointment(new Appointment("A004", "P001", "U002", "2026-10-02", "09:00", "CANCELLED"));

        assertEquals(3, reports.generateReport().getTotalAppointments());
        assertEquals(3, reports.getDepartmentStatistics().get(0).getAppointmentCount());
    }

    @Test
    void revenueIsEveryFeeAndMedicineBilledSplitIntoInsuranceAndPatientParts() {
        bills.add(new Billing("B001", "P001", 150.0, 115.0, 70.0, "U001", 35.0, "A001"));
        bills.add(new Billing("B002", "P002", 80.0, 0.0, 80.0, "U001", 0.0, ""));

        HospitalReport report = reports.generateReport();

        assertEquals(2, report.getTotalBills());
        assertEquals(35.0, report.getTotalMedicineCost(), 0.001);
        assertEquals(265.0, report.getTotalRevenue(), 0.001);
        assertEquals(115.0, report.getTotalInsurancePaid(), 0.001);
        assertEquals(150.0, report.getTotalPatientPaid(), 0.001);
    }

    @Test
    void averagesEveryRatingAcrossTheHospital() {
        HospitalReport report = reports.generateReport();

        assertEquals(4.0, report.getAverageDoctorRating(), 0.001); // (5 + 3 + 4) / 3
    }

    @Test
    void ignoresDoctorsThatNoLongerExist() {
        feedback.addFeedback(new Feedback("P001", "U099", 1, "Deleted doctor"));
        shifts.create(new DoctorShift("SH001", "U001", "2026-10-01", "09:00", "12:00"));
        shifts.create(new DoctorShift("SH002", "U099", "2026-10-01", "09:00", "12:00"));
        departments.addDepartment(new Department("D003", "Orthopedic", "Bones", List.of("U099", "U002")));

        HospitalReport report = reports.generateReport();

        assertEquals(4.0, report.getAverageDoctorRating(), 0.001);
        assertEquals(1, report.getTotalDoctorShifts());
        assertEquals(1, reports.getDepartmentStatistics().get(2).getDoctorCount());
    }

    @Test
    void totalAppointmentsLeavesOutDeletedDoctorsLikeTheAllDepartmentsRow() {
        appointments.addAppointment(new Appointment("A005", "P001", "U099", "2026-10-03", "09:00", "BOOKED"));

        assertEquals(3, reports.generateReport().getTotalAppointments());
        assertEquals(3, reports.getAllDepartmentsTotal().getAppointmentCount());
    }

    @Test
    void shiftCountSkipsRowsWithAnUnreadableDateOrTime() {
        shifts.create(new DoctorShift("SH001", "U001", "2026-10-01", "09:00", "12:00"));
        shifts.create(new DoctorShift("SH002", "U001", "2026-10-01", "nine", "12:00"));
        shifts.create(new DoctorShift("SH003", "U002", "someday", "09:00", "12:00"));

        assertEquals(1, reports.generateReport().getTotalDoctorShifts());
    }

    @Test
    void countsADoctorInTwoDepartmentsOnceInTheTotal() {
        departments.addDepartment(new Department("D003", "Orthopedic", "Bones", List.of("U001", "U001")));

        List<DepartmentStatistic> stats = reports.getDepartmentStatistics();
        DepartmentStatistic total = reports.getAllDepartmentsTotal();

        assertEquals(1, stats.get(2).getDoctorCount());
        assertEquals(2, stats.get(2).getAppointmentCount());
        assertEquals(2, total.getDoctorCount());
        assertEquals(3, total.getAppointmentCount());
    }

    @Test
    void ratesEachDoctorSeparatelyAndIncludesUnratedOnes() {
        feedback.deleteFeedback("P003", "U002");

        List<DoctorRating> ratings = reports.getDoctorRatings();

        assertEquals(2, ratings.size());
        assertEquals("Dr Tan", ratings.get(0).getDoctorName());
        assertEquals(2, ratings.get(0).getRatingCount());
        assertEquals(4.0, ratings.get(0).getAverageRating(), 0.001);
        assertEquals(0, ratings.get(1).getRatingCount());
        assertEquals(0.0, ratings.get(1).getAverageRating(), 0.001);
    }

    @Test
    void countsDoctorsAndAppointmentsPerDepartment() {
        List<DepartmentStatistic> stats = reports.getDepartmentStatistics();

        assertEquals(2, stats.size());
        assertEquals("Cardiology", stats.get(0).getDepartmentName());
        assertEquals(2, stats.get(0).getDoctorCount());
        assertEquals(3, stats.get(0).getAppointmentCount());
        assertEquals("Neurology", stats.get(1).getDepartmentName());
        assertEquals(0, stats.get(1).getDoctorCount());
        assertEquals(0, stats.get(1).getAppointmentCount());
    }

    @Test
    void onlyManagersCanViewReports() {
        SessionManager.setCurrentUser(user("U001", "Dr Tan", "DOCTOR"));

        assertThrows(SecurityException.class, () -> reports.generateReport());
        assertThrows(SecurityException.class, () -> reports.getDoctorRatings());
        assertThrows(SecurityException.class, () -> reports.getDepartmentStatistics());
    }
}
