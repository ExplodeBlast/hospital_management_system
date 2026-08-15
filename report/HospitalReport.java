package report;

/**
 * Represents a read-only summary of hospital metrics and revenue.
 *
 * This class is a simple report model. It does not modify
 * any hospital data.
 */
public class HospitalReport {

    private final int totalPatients;
    private final int totalDoctors;
    private final int totalAppointments;
    private final int totalDoctorShifts;

    private final int totalBills;
    private final double totalConsultationFees;
    private final double totalInsuranceDeduction;
    private final double totalRevenue;

    public HospitalReport(
            int totalPatients,
            int totalDoctors,
            int totalAppointments,
            int totalDoctorShifts,
            int totalBills,
            double totalConsultationFees,
            double totalInsuranceDeduction,
            double totalRevenue
    ) {
        this.totalPatients = totalPatients;
        this.totalDoctors = totalDoctors;
        this.totalAppointments = totalAppointments;
        this.totalDoctorShifts = totalDoctorShifts;
        this.totalBills = totalBills;
        this.totalConsultationFees = totalConsultationFees;
        this.totalInsuranceDeduction = totalInsuranceDeduction;
        this.totalRevenue = totalRevenue;
    }

    public int getTotalPatients() {
        return totalPatients;
    }

    public int getTotalDoctors() {
        return totalDoctors;
    }

    public int getTotalAppointments() {
        return totalAppointments;
    }

    public int getTotalDoctorShifts() {
        return totalDoctorShifts;
    }

    public int getTotalBills() {
        return totalBills;
    }

    public double getTotalConsultationFees() {
        return totalConsultationFees;
    }

    public double getTotalInsuranceDeduction() {
        return totalInsuranceDeduction;
    }

    public double getTotalRevenue() {
        return totalRevenue;
    }
}