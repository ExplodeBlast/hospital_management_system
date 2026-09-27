package patient.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

public class Feedback {

    private String patientId;
    private String doctorId;
    private int rating;
    private String comment;

    public Feedback(String patientId, String doctorId, int rating, String comment) {
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.rating = rating;
        this.comment = comment;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,     // patientId
        ColumnType.TEXT,     // doctorId
        ColumnType.NUMBER,   // rating
        ColumnType.TEXT      // comment
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    public static Feedback fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        try {
            return new Feedback(f[0], f[1], Integer.parseInt(f[2]), f[3]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String toLine() {
        return FileManager.joinLine(patientId, doctorId, String.valueOf(rating), comment);
    }
}
