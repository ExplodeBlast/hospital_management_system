package report;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.Department;
import admin.repository.DepartmentRepository;
import appointment.service.AppointmentService;
import billing.repository.BillingRepository;
import common.constants.FileConstants;
import doctor.model.Doctor;
import manager.repository.DoctorShiftRepository;
import patient.model.Feedback;
import patient.model.Patient;
import patient.repository.FeedbackRepository;
import shared.repository.UserRepository;

class ReportServiceFunctionalTest {
    private final ReportService reports = new ReportService(new BillingRepository(), new DoctorShiftRepository());
    private final UserRepository users = new UserRepository();
    private final AppointmentService appointments = new AppointmentService();
    private final FeedbackRepository feedback = new FeedbackRepository();
    private final DepartmentRepository departments = new DepartmentRepository();

    @BeforeEach
    void seedHospital() throws IOException {
        Path usersFile = Path.of(FileConstants.USERS_FILE);
        Files.createDirectories(usersFile.getParent());
        for (String file : new String[]{FileConstants.USERS_FILE, FileConstants.APPOINTMENTS_FILE,
                FileConstants.FEEDBACK_FILE, FileConstants.DEPARTMENTS_FILE,
                FileConstants.BILLING_FILE, FileConstants.DOCTOR_SHIFTS_FILE}) {
            Files.deleteIfExists(Path.of(file));
        }
        users.addUser(new Doctor("U001", "tan", "x", "Dr Tan", "M", "0123456789", "tan@h.com", "DOCTOR"));
        users.addUser(new Doctor("U002", "lim", "x", "Dr Lim", "F", "0123456789", "lim@h.com", "DOCTOR"));
        users.addUser(new Patient("P001", "ali", "x", "Ali", "M", "0123456789", "ali@h.com", "PATIENT"));
        users.addUser(new Patient("P002", "siti", "x", "Siti", "F", "0123456789", "siti@h.com", "PATIENT"));
        users.addUser(new Patient("P003", "raj", "x", "Raj", "M", "0123456789", "raj@h.com", "PATIENT"));

        appointments.bookAppointment("P001", "U001", "2026-10-01", "09:00");
        appointments.bookAppointment("P002", "U001", "2026-10-01", "10:00");
        appointments.bookAppointment("P003", "U002", "2026-10-01", "09:00");

        feedback.addFeedback(new Feedback("P001", "U001", 5, "Great"));
        feedback.addFeedback(new Feedback("P002", "U001", 3, "OK"));
        feedback.addFeedback(new Feedback("P003", "U002", 4, "Good"));

        departments.addDepartment(new Department("D001", "Cardiology", "Heart", List.of("U001", "U002")));
        departments.addDepartment(new Department("D002", "Neurology", "Brain", List.of()));
    }

    @Test
    void countsPatientsDoctorsAndAppointmentsFromTheirFiles() {
        HospitalReport report = reports.generateReport();

        assertEquals(3, report.getTotalPatients());
        assertEquals(2, report.getTotalDoctors());
        assertEquals(3, report.getTotalAppointments());
    }

    @Test
    void averagesEveryRatingAcrossTheHospital() {
        HospitalReport report = reports.generateReport();

        assertEquals(4.0, report.getAverageDoctorRating(), 0.001); // (5 + 3 + 4) / 3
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
}
