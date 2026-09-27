package report;

import admin.model.Department;
import admin.repository.DepartmentRepository;
import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import billing.model.Billing;
import billing.repository.BillingRepository;
import common.session.SessionManager;
import manager.model.DoctorShift;
import manager.repository.DoctorShiftRepository;
import patient.model.Feedback;
import patient.repository.FeedbackRepository;
import shared.model.User;
import shared.repository.UserRepository;
import shared.validation.Validator;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Service responsible for generating hospital reports.
 *
 * Reports are read-only and do not modify any stored data.
 */
public class ReportService {

    private final BillingRepository billingRepository = new BillingRepository();
    private final DoctorShiftRepository doctorShiftRepository = new DoctorShiftRepository();
    private final UserRepository userRepository = new UserRepository();
    private final AppointmentRepository appointmentRepository = new AppointmentRepository();
    private final FeedbackRepository feedbackRepository = new FeedbackRepository();
    private final DepartmentRepository departmentRepository = new DepartmentRepository();

    /**
     * Generates the current hospital report.
     */
    public HospitalReport generateReport() {
        SessionManager.requireRole("MANAGER");

        List<Billing> billings = billingRepository.getAll();

        double totalMedicineCost = 0.0;
        double totalRevenue = 0.0;
        double totalInsurancePaid = 0.0;
        double totalPatientPaid = 0.0;

        for (Billing billing : billings) {
            totalMedicineCost += billing.getMedicineCost();
            totalRevenue += billing.getConsultFee() + billing.getMedicineCost();
            totalInsurancePaid += billing.getInsuranceDeduction();
            totalPatientPaid += billing.getFinalAmount();
        }

        Set<String> doctorIds = existingDoctorIds();

        int totalDoctorShifts = 0;
        for (DoctorShift shift : doctorShiftRepository.findAll()) {
            if (doctorIds.contains(shift.getDoctorId()) && Validator.isValidDate(shift.getDay())
                    && Validator.isValidTime(shift.getStartTime()) && Validator.isValidTime(shift.getEndTime())) {
                totalDoctorShifts++;
            }
        }

        int totalAppointments = 0;
        for (Appointment appointment : activeAppointments()) {
            if (doctorIds.contains(appointment.getDoctorId())) {
                totalAppointments++;
            }
        }

        List<Feedback> ratedDoctorFeedback = new ArrayList<>();
        for (Feedback item : feedbackRepository.getAllFeedback()) {
            if (doctorIds.contains(item.getDoctorId())) {
                ratedDoctorFeedback.add(item);
            }
        }

        return new HospitalReport(
                userRepository.findByRole("PATIENT").size(),
                doctorIds.size(),
                totalAppointments,
                totalDoctorShifts,
                averageOf(ratedDoctorFeedback),
                billings.size(),
                totalMedicineCost,
                totalRevenue,
                totalInsurancePaid,
                totalPatientPaid
        );
    }

    /**
     * How each doctor has been rated, in the order doctors appear in users.txt.
     * Doctors nobody has rated yet are included with a count of 0.
     */
    public List<DoctorRating> getDoctorRatings() {
        SessionManager.requireRole("MANAGER");
        List<DoctorRating> ratings = new ArrayList<>();

        for (User doctor : userRepository.findByRole("DOCTOR")) {
            List<Feedback> received = feedbackRepository.findByDoctorId(doctor.getUserID());
            ratings.add(new DoctorRating(
                    doctor.getUserID(),
                    doctor.getFullName(),
                    received.size(),
                    averageOf(received)
            ));
        }

        return ratings;
    }

    /**
     * Doctors and appointments per department. An appointment belongs to a
     * department when its doctor is assigned to that department.
     */
    public List<DepartmentStatistic> getDepartmentStatistics() {
        SessionManager.requireRole("MANAGER");
        List<DepartmentStatistic> statistics = new ArrayList<>();
        Set<String> existingDoctors = existingDoctorIds();
        List<Appointment> appointments = activeAppointments();

        for (Department department : departmentRepository.findAll()) {
            statistics.add(statisticFor(department.getName(), department.getDoctorIds(),
                    existingDoctors, appointments));
        }

        return statistics;
    }

    public DepartmentStatistic getAllDepartmentsTotal() {
        SessionManager.requireRole("MANAGER");
        List<String> allDoctorIds = new ArrayList<>();
        for (Department department : departmentRepository.findAll()) {
            allDoctorIds.addAll(department.getDoctorIds());
        }
        return statisticFor("All departments", allDoctorIds, existingDoctorIds(), activeAppointments());
    }

    private DepartmentStatistic statisticFor(String name, List<String> assignedIds,
                                             Set<String> existingDoctors, List<Appointment> appointments) {
        Set<String> doctorIds = new LinkedHashSet<>();
        for (String doctorId : assignedIds) {
            if (existingDoctors.contains(doctorId)) {
                doctorIds.add(doctorId);
            }
        }

        int appointmentCount = 0;
        for (Appointment appointment : appointments) {
            if (doctorIds.contains(appointment.getDoctorId())) {
                appointmentCount++;
            }
        }

        return new DepartmentStatistic(name, doctorIds.size(), appointmentCount);
    }

    private Set<String> existingDoctorIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (User doctor : userRepository.findByRole("DOCTOR")) {
            ids.add(doctor.getUserID());
        }
        return ids;
    }

    private List<Appointment> activeAppointments() {
        List<Appointment> active = new ArrayList<>();
        for (Appointment appointment : appointmentRepository.getAllAppointments()) {
            if (!"CANCELLED".equals(appointment.getStatus())) {
                active.add(appointment);
            }
        }
        return active;
    }

    /** Average rating of the given feedback, or 0.0 if there is none. */
    private double averageOf(List<Feedback> feedback) {
        if (feedback.isEmpty()) {
            return 0.0;
        }

        int total = 0;
        for (Feedback item : feedback) {
            total += item.getRating();
        }

        return (double) total / feedback.size();
    }
}
