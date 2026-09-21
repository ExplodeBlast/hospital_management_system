package report;

import admin.model.Department;
import admin.repository.DepartmentRepository;
import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import billing.model.Billing;
import billing.repository.BillingRepository;
import manager.repository.DoctorShiftRepository;
import patient.model.Feedback;
import patient.repository.FeedbackRepository;
import shared.model.User;
import shared.repository.UserRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Service responsible for generating hospital reports.
 *
 * Reports are read-only and do not modify any stored data.
 */
public class ReportService {

    private final BillingRepository billingRepository;
    private final DoctorShiftRepository doctorShiftRepository;
    private final UserRepository userRepository = new UserRepository();
    private final AppointmentRepository appointmentRepository = new AppointmentRepository();
    private final FeedbackRepository feedbackRepository = new FeedbackRepository();
    private final DepartmentRepository departmentRepository = new DepartmentRepository();

    public ReportService(
            BillingRepository billingRepository,
            DoctorShiftRepository doctorShiftRepository
    ) {
        if (billingRepository == null) {
            throw new IllegalArgumentException(
                    "Billing repository cannot be null."
            );
        }

        if (doctorShiftRepository == null) {
            throw new IllegalArgumentException(
                    "Doctor shift repository cannot be null."
            );
        }

        this.billingRepository = billingRepository;
        this.doctorShiftRepository = doctorShiftRepository;
    }

    /**
     * Generates the current hospital report.
     */
    public HospitalReport generateReport() {

        List<Billing> billings = billingRepository.getAll();

        int totalBills = billings.size();

        double totalConsultationFees = 0.0;
        double totalInsuranceDeduction = 0.0;
        double totalRevenue = 0.0;

        for (Billing billing : billings) {
            totalConsultationFees += billing.getConsultFee();
            totalInsuranceDeduction += billing.getInsuranceDeduction();
            totalRevenue += billing.getFinalAmount();
        }

        int totalPatients = userRepository.findByRole("PATIENT").size();
        int totalDoctors = userRepository.findByRole("DOCTOR").size();
        int totalAppointments = appointmentRepository.getAllAppointments().size();
        int totalDoctorShifts = doctorShiftRepository.findAll().size();

        return new HospitalReport(
                totalPatients,
                totalDoctors,
                totalAppointments,
                totalDoctorShifts,
                averageOf(feedbackRepository.getAllFeedback()),
                totalBills,
                totalConsultationFees,
                totalInsuranceDeduction,
                totalRevenue
        );
    }

    /**
     * How each doctor has been rated, in the order doctors appear in users.txt.
     * Doctors nobody has rated yet are included with a count of 0.
     */
    public List<DoctorRating> getDoctorRatings() {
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
        List<DepartmentStatistic> statistics = new ArrayList<>();
        List<Appointment> appointments = appointmentRepository.getAllAppointments();

        for (Department department : departmentRepository.findAll()) {
            List<String> doctorIds = department.getDoctorIds();

            int appointmentCount = 0;
            for (Appointment appointment : appointments) {
                if (doctorIds.contains(appointment.getDoctorId())) {
                    appointmentCount++;
                }
            }

            statistics.add(new DepartmentStatistic(
                    department.getName(),
                    doctorIds.size(),
                    appointmentCount
            ));
        }

        return statistics;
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
