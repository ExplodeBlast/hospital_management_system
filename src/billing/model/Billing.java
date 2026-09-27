package billing.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * A patient's bill for one consultation, as stored in billing.txt.
 */
public class Billing {
    //billId TEXT · patientId TEXT · consultFee NUMBER · insuranceDeduction NUMBER · finalAmount NUMBER · doctorId ANY · medicineCost NUMBER · appointmentId ANY

    private String billId;
    private String patientId;
    private double consultFee;
    private double insuranceDeduction;
    private double finalAmount;
    private String doctorId;
    private double medicineCost;
    private String appointmentId;

    /**
     * Creates a bill.
     * @param billId The bill's unique ID.
     * @param patientId The patient being billed.
     * @param consultFee The consultation fee before any deduction.
     * @param insuranceDeduction How much insurance covers.
     * @param finalAmount What the patient actually pays.
     * @param doctorId The doctor who made the bill.
     * @param medicineCost The total price of the medicines prescribed at the visit.
     * @param appointmentId The appointment the bill is for; blank on bills made before bills were linked to one.
     */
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

    // Getters and Setters

    // all cannot be changed after billing is created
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

    /**
     * Creates a Billing from a line of text.
     * The expected format is:
     * billId|patientId|consultFee|insuranceDeduction|finalAmount|doctorId|medicineCost|appointmentId
     * @param line The line of text representing a bill.
     * @return A Billing, or null if the line does not have exactly 8 fields or
     *         the amounts cannot be parsed.
     */
    public static Billing fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        try {
            return new Billing(f[0], f[1], Double.parseDouble(f[2]), Double.parseDouble(f[3]), Double.parseDouble(f[4]), f[5],
                    Double.parseDouble(f[6]), f[7]);
        } catch (NumberFormatException e) {
            return null; // corrupt number, skip the row rather than crash
        }
    }

    /**
     * Converts the Billing object into a line of text suitable for saving to a file.
     * The format is:
     * billId|patientId|consultFee|insuranceDeduction|finalAmount|doctorId|medicineCost|appointmentId
     * @return the line of text representing the billing
     */
    public String toLine() {
        return FileManager.joinLine(billId, patientId, String.valueOf(consultFee), String.valueOf(insuranceDeduction),
                String.valueOf(finalAmount), doctorId, String.valueOf(medicineCost), appointmentId);
    }
}
