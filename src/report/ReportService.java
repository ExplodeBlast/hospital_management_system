package report;

import billing.model.Billing;
import billing.repository.BillingRepository;
import manager.model.DoctorShift;
import manager.repository.DoctorShiftRepository;

import java.util.List;

/**
 * Service responsible for generating hospital reports.
 *
 * Reports are read-only and do not modify any stored data.
 */
public class ReportService {

    private final BillingRepository billingRepository;
    private final DoctorShiftRepository doctorShiftRepository;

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
        List<DoctorShift> shifts = doctorShiftRepository.findAll();

        int totalBills = billings.size();

        double totalConsultationFees = 0.0;
        double totalInsuranceDeduction = 0.0;
        double totalRevenue = 0.0;

        for (Billing billing : billings) {
            totalConsultationFees += billing.getConsultFee();
            totalInsuranceDeduction += billing.getInsuranceDeduction();
            totalRevenue += billing.getFinalAmount();
        }

        /*
         * At the moment the existing repositories available to
         * Member 4 do not provide patient/doctor/appointment
         * repositories.
         *
         * Therefore these metrics are kept at zero rather than
         * inventing data or duplicating another member's work.
         *
         * They can be connected later when Member 1 integrates
         * the other modules.
         */
        int totalPatients = 0;
        int totalDoctors = 0;
        int totalAppointments = 0;

        int totalDoctorShifts = shifts.size();

        return new HospitalReport(
                totalPatients,
                totalDoctors,
                totalAppointments,
                totalDoctorShifts,
                totalBills,
                totalConsultationFees,
                totalInsuranceDeduction,
                totalRevenue
        );
    }
}