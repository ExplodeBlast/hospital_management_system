package manager.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * One doctor's working hours on a given day, as stored in doctor_shifts.txt.
 */
public class DoctorShift {
    //shiftId TEXT · doctorId TEXT · day DATE · startTime TIME · endTime TIME

    private String shiftId;
    private String doctorId;
    private String day;
    private String startTime;
    private String endTime;

    public DoctorShift(String shiftId, String doctorId, String day, String startTime, String endTime) {
        this.shiftId = shiftId;
        this.doctorId = doctorId;
        this.day = day;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    // Getters and Setters

    // cannot change the id after doctor shift is created
    public String getShiftId() {
        return shiftId;
    }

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
        ColumnType.TEXT,   // shiftId
        ColumnType.TEXT,   // doctorId
        ColumnType.DATE,   // day
        ColumnType.TIME,   // startTime
        ColumnType.TIME    // endTime
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates a DoctorShift from a line of text.
     * Expected format: shiftId|doctorId|day|startTime|endTime
     * @param line The line of text representing a doctor shift.
     * @return A DoctorShift, or null if the line does not have exactly 5 fields.
     */
    public static DoctorShift fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        return new DoctorShift(f[0], f[1], f[2], f[3], f[4]);
    }

    /**
     * Converts the DoctorShift object into a line of text suitable for saving to a file.
     * Format: shiftId|doctorId|day|startTime|endTime
     */
    public String toLine() {
        return FileManager.joinLine(shiftId, doctorId, day, startTime, endTime);
    }
}