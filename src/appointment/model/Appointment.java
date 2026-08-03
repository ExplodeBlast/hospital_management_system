package appointment.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * A booking between a patient and a doctor, as stored in appointments.txt.
 */
public class Appointment {
    private String appointmentId;
    private String patientId;
    private String doctorId;
    private String date;
    private String time;
    private String status;

    /**
     * Creates an appointment.
     * @param appointmentId The appointment's unique ID.
     * @param patientId The patient being seen.
     * @param doctorId The doctor seeing them.
     * @param date The date of the appointment.
     * @param time The time of the appointment.
     * @param status One of BOOKED, COMPLETED, CANCELLED or RESCHEDULED.
     */
    public Appointment (String appointmentId, String patientId, String doctorId, String date, String time, String status){
        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.date = date;
        this.time = time;
        this.status = status;
    }

    // Getters and Setters
    
    // cannot be changed after appointment is created
    public String getAppointmentId() {
        return appointmentId;
    }

    // patientId cannot be removed because it is used to link the appointment to the patient if it change its considered as new appointment
    public String getPatientId() {
        return patientId;
    }

    // doctorId can be changed because it is possible to change the doctor for an appointment if the original doctor is unavailable
    public String getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(String doctorId) {
        this.doctorId = doctorId;
    }

    // cannot be changed after appointment is created
    public String getDate() {
        return date;
    }

    // cannot be changed after appointment is created
    public String getTime() {
        return time;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,                                                          // appointmentId
        ColumnType.TEXT,                                                          // patientId
        ColumnType.TEXT,                                                          // doctorId
        ColumnType.DATE,                                                          // date
        ColumnType.TEXT,                                                          // time
        ColumnValidator.oneOf("BOOKED", "COMPLETED", "CANCELLED", "RESCHEDULED")  // status
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates an Appointment from a line of text.
     * The expected format is:
     * appointmentId|patientId|doctorId|date|time|status
     * @param line The line of text representing an appointment.
     * @return An Appointment, or null if the line does not have exactly 6 fields.
     */
    public static Appointment fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        return new Appointment(f[0], f[1], f[2], f[3], f[4], f[5]);
    }

    /**
     * Converts the Appointment object into a line of text suitable for saving to a file.
     * The format is:
     * appointmentId|patientId|doctorId|date|time|status
     * @return the line of text representing the appointment
     */
    public String toLine () {
        return FileManager.joinLine(appointmentId, patientId, doctorId, date, time, status);
    }

}
