package appointment.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

public class Appointment {
    private String appointmentId;
    private String patientId;
    private String doctorId;
    private String date;
    private String time;
    private String status;

    public Appointment (String appointmentId, String patientId, String doctorId, String date, String time, String status){
        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.date = date;
        this.time = time;
        this.status = status;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    public String getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public static final String[] STATUSES = {"BOOKED", "COMPLETED", "CANCELLED", "RESCHEDULED"};

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,                                    // appointmentId
        ColumnType.TEXT,                                    // patientId
        ColumnType.TEXT,                                    // doctorId
        ColumnType.DATE,                                    // date
        ColumnType.TIME,                                    // time
        ColumnValidator.oneOf(Appointment.STATUSES)         // status
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    public static Appointment fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        return new Appointment(f[0], f[1], f[2], f[3], f[4], f[5]);
    }

    public String toLine () {
        return FileManager.joinLine(appointmentId, patientId, doctorId, date, time, status);
    }

}
