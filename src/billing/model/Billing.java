package billing.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

public class Billing {
    private String billId;
    private String patientId;
    private double consultFee;
    private double insuranceDeduction;
    private double finalAmount;
    private String doctorId;
    private double medicineCost;
    private String appointmentId;

    public Billing(String billId, String patientId, double consultFee, double insuranceDeduction, double finalAmount,
                   String doctorId, double medicineCost, String appointmentId) {
        this.billId = billId;
        this.patientId = patientId;
        this.consultFee = consultFee;
        this.insuranceDeduction = insuranceDeduction;
        this.finalAmount = finalAmount;
        this.doctorId = doctorId;
        this.medicineCost = medicineCost;
        this.appointmentId = appointmentId;
    }

    public String getBillId() {
        return billId;
    }

    public String getPatientId() {
        return patientId;
    }

    public double getConsultFee() {
        return consultFee;
    }

    public double getInsuranceDeduction() {
        return insuranceDeduction;
    }

    public double getFinalAmount() {
        return finalAmount;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public double getMedicineCost() {
        return medicineCost;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,     // billId
        ColumnType.TEXT,     // patientId
        ColumnType.NUMBER,   // consultFee
        ColumnType.NUMBER,   // insuranceDeduction
        ColumnType.NUMBER,   // finalAmount
        ColumnType.ANY,      // doctorId
        ColumnType.NUMBER,   // medicineCost
        ColumnType.ANY       // appointmentId
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    public static Billing fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        try {
            return new Billing(f[0], f[1], Double.parseDouble(f[2]), Double.parseDouble(f[3]), Double.parseDouble(f[4]), f[5],
                    Double.parseDouble(f[6]), f[7]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String toLine() {
        return FileManager.joinLine(billId, patientId, String.valueOf(consultFee), String.valueOf(insuranceDeduction),
                String.valueOf(finalAmount), doctorId, String.valueOf(medicineCost), appointmentId);
    }
}
