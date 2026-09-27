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
    private final double averageDoctorRating;

    private final int totalBills;
    private final double totalMedicineCost;
    private final double totalRevenue;
    private final double totalInsurancePaid;
    private final double totalPatientPaid;

    public HospitalReport(
            int totalPatients,
            int totalDoctors,
            int totalAppointments,
            int totalDoctorShifts,
            double averageDoctorRating,
            int totalBills,
            double totalMedicineCost,
            double totalRevenue,
            double totalInsurancePaid,
            double totalPatientPaid
    ) {
        this.totalPatients = totalPatients;
        this.totalDoctors = totalDoctors;
        this.totalAppointments = totalAppointments;
        this.totalDoctorShifts = totalDoctorShifts;
        this.averageDoctorRating = averageDoctorRating;
        this.totalBills = totalBills;
        this.totalMedicineCost = totalMedicineCost;
        this.totalRevenue = totalRevenue;
        this.totalInsurancePaid = totalInsurancePaid;
        this.totalPatientPaid = totalPatientPaid;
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

    /** Average of every rating patients have given, or 0.0 if there are none. */
    public double getAverageDoctorRating() {
        return averageDoctorRating;
    }

    public int getTotalBills() {
        return totalBills;
    }

    public double getTotalMedicineCost() {
        return totalMedicineCost;
    }

    public double getTotalRevenue() {
        return totalRevenue;
    }

    public double getTotalInsurancePaid() {
        return totalInsurancePaid;
    }

    public double getTotalPatientPaid() {
        return totalPatientPaid;
    }
}
