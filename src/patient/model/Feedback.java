package patient.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * A patient's rating and comment for a doctor, as stored in feedback.txt.
 */
public class Feedback {

    private String patientId;
    private String doctorId;
    private int rating;
    private String comment;

    /**
     * Creates a feedback entry.
     * @param patientId The patient leaving the feedback.
     * @param doctorId The doctor being rated.
     * @param rating The score given, 1 to 5.
     * @param comment The patient's written comment.
     */
    public Feedback(String patientId, String doctorId, int rating, String comment) {
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.rating = rating;
        this.comment = comment;
    }

    // Getters and Setters
    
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

    /**
     * Creates a Feedback from a line of text.
     * The expected format is:
     * patientId|doctorId|rating|comment
     * @param line The line of text representing a feedback entry.
     * @return A Feedback, or null if the line does not have exactly 4 fields or
     *         the rating cannot be parsed.
     */
    public static Feedback fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        try {
            return new Feedback(f[0], f[1], Integer.parseInt(f[2]), f[3]);
        } catch (NumberFormatException e) {
            return null; // corrupt number, skip the row rather than crash
        }
    }

    /**
     * Converts the Feedback object into a line of text suitable for saving to a file.
     * The format is:
     * patientId|doctorId|rating|comment
     * @return the line of text representing the feedback
     */
    public String toLine() {
        return FileManager.joinLine(patientId, doctorId, String.valueOf(rating), comment);
    }
}
