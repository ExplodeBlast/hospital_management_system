package manager.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * One doctor's working hours on a given day, as stored in doctor_shifts.txt.
 */
public class DoctorShift {
    //doctorId TEXT · day TEXT · startTime TEXT · endTime TEXT

    private String doctorId;
    private String day;
    private String startTime;
    private String endTime;

    public DoctorShift(String doctorId, String day, String startTime, String endTime) {
        this.doctorId = doctorId;
        this.day = day;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    // Getters and Setters

    // cannot change the id after doctor shift is created
    public String getDoctorId() {
        return doctorId;
    }

    public String getDay() {
        return day;
    }

    public void setDay(String day) {
        this.day = day;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,   // doctorId
        ColumnType.TEXT,   // day
        ColumnType.TEXT,   // startTime
        ColumnType.TEXT    // endTime
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates a DoctorShift from a line of text.
     * The expected format is:
     * doctorId|day|startTime|endTime
     * @param line The line of text representing a doctor shift.
     * @return A DoctorShift, or null if the line does not have exactly 4 fields.
     */
    public static DoctorShift fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        return new DoctorShift(f[0], f[1], f[2], f[3]);
    }

    /**
     * Converts the DoctorShift object into a line of text suitable for saving to a file.
     * The format is:
     * doctorId|day|startTime|endTime
     * @return the line of text representing the doctor shift
     */
    public String toLine() {
        return FileManager.joinLine(doctorId, day, startTime, endTime);
    }
}
