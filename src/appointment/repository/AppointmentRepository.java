package appointment.repository;

import java.util.ArrayList;
import java.util.List;

import appointment.model.Appointment;
import common.constants.FileConstants;
import common.utils.FileManager;

/**
 * Reads and writes appointments.txt.
 */
public class AppointmentRepository {

    private static final String FILE_PATH = FileConstants.APPOINTMENTS_FILE;

    /**
     * Finds all appointments for a given patient.
     * @param patientId The patient ID to search for.
     * @return A list of appointments for that patient.
     */
    public List<Appointment> findByPatientId(String patientId) {
        List<Appointment> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment appointment = Appointment.fromLine(line);
            if (appointment == null) continue; // skip malformed row
            if (appointment.getPatientId().equals(patientId)) {
                result.add(appointment);
            }
        }
        return result;
    }

    /**
     * Finds all appointments for a given doctor.
     * @param doctorId The doctor ID to search for.
     * @return A list of appointments for that doctor.
     */
    public List<Appointment> findByDoctorId(String doctorId) {
        List<Appointment> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment appointment = Appointment.fromLine(line);
            if (appointment == null) continue; // skip malformed row
            if (appointment.getDoctorId().equals(doctorId)) {
                result.add(appointment);
            }
        }
        return result;
    }

    /**
     * Finds an appointment by its ID.
     * @param appointmentId The appointment ID to search for.
     * @return The appointment, or null if not found.
     */
    public Appointment findById(String appointmentId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment appointment = Appointment.fromLine(line);
            if (appointment == null) continue; // skip malformed row
            if (appointment.getAppointmentId().equals(appointmentId)) {
                return appointment;
            }
        }
        return null;
    }

    /**
     * Finds all appointments for a given doctor on a specific date.
     * @param doctorId The doctor ID.
     * @param date The date to search for (format: YYYY-MM-DD).
     * @return A list of appointments on that date.
     */
    public List<Appointment> findByDoctorAndDate(String doctorId, String date) {
        List<Appointment> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment appointment = Appointment.fromLine(line);
            if (appointment == null) continue; // skip malformed row
            if (appointment.getDoctorId().equals(doctorId) && appointment.getDate().equals(date)) {
                result.add(appointment);
            }
        }
        return result;
    }

    /**
     * Checks if a doctor has an appointment at a specific date and time.
     * @param doctorId The doctor ID.
     * @param date The appointment date.
     * @param time The appointment time.
     * @return true if there is a conflict, false otherwise.
     */
    public boolean hasConflict(String doctorId, String date, String time) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment appointment = Appointment.fromLine(line);
            if (appointment == null) continue; // skip malformed row
            if (appointment.getDoctorId().equals(doctorId) &&
                appointment.getDate().equals(date) &&
                appointment.getTime().equals(time) &&
                (appointment.getStatus().equals("BOOKED") || appointment.getStatus().equals("RESCHEDULED")
                        || appointment.getStatus().equals("COMPLETED"))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Adds a new appointment to the file.
     * @param appointment The appointment to save.
     * @return true if successful.
     */
    public boolean addAppointment(Appointment appointment) {
        String line = appointment.toLine();
        return FileManager.addLine(FILE_PATH, line);
    }

    /**
     * Updates an existing appointment in the file.
     * @param appointment The appointment with updated values.
     * @return true if successful.
     */
    public boolean updateAppointment(Appointment appointment) {
        Appointment existing = findById(appointment.getAppointmentId());
        if (existing == null) return false;

        String oldLine = existing.toLine();
        String newLine = appointment.toLine();
        return FileManager.editLine(FILE_PATH, oldLine, newLine);
    }

    /**
     * Cancels an appointment (marks it as CANCELLED).
     * @param appointmentId The ID of the appointment to cancel.
     * @return true if successful.
     */
    public boolean cancelAppointment(String appointmentId) {
        Appointment appointment = findById(appointmentId);
        if (appointment == null) return false;

        appointment.setStatus("CANCELLED");
        return updateAppointment(appointment);
    }

    /**
     * Deletes an appointment from the file.
     * @param appointmentId The ID of the appointment to delete.
     * @return true if successful.
     */
    public boolean deleteAppointment(String appointmentId) {
        Appointment appointment = findById(appointmentId);
        if (appointment == null) return false;

        String line = appointment.toLine();
        return FileManager.deleteLine(FILE_PATH, line);
    }

    /**
     * Retrieves all appointments from the file.
     * @return A list of all appointments.
     */
    public List<Appointment> getAllAppointments() {
        List<Appointment> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment appointment = Appointment.fromLine(line);
            if (appointment == null) continue; // skip malformed row
            result.add(appointment);
        }
        return result;
    }
}
