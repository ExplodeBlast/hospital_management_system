package admin.model;

import shared.validation.ColumnValidator;
import shared.validation.ColumnType;
import common.utils.FileManager;

public class ConsultationRate {
    private String doctorId;
    private double amount;

    public ConsultationRate(String doctorId, double amount) {
        this.doctorId = doctorId;
        this.amount = amount;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,    // doctorId
        ColumnType.NUMBER   // amount
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    public static ConsultationRate fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        try {
            return new ConsultationRate(f[0], Double.parseDouble(f[1]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String toLine() {
        return FileManager.joinLine(doctorId, String.valueOf(amount));
    }
}
