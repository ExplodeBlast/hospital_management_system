package manager.model;

import common.utils.FileManager;
import shared.validation.ColumnType;
import shared.validation.ColumnValidator;

// Stores one doctor's shift from doctor_shifts.txt.
public class DoctorShift {
    // shiftId | doctorId | day | startTime | endTime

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

    // The shift id and doctor id stay the same after creation.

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

    // Used when reading a shift from the data file.
    public static DoctorShift fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        return new DoctorShift(f[0], f[1], f[2], f[3], f[4]);
    }

    // Turns the shift back into the same format used in the file.
    public String toLine() {
        return FileManager.joinLine(shiftId, doctorId, day, startTime, endTime);
    }
}