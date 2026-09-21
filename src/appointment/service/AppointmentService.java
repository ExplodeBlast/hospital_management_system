package appointment.service;

import java.util.List;

import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import common.constants.FileConstants;
import shared.service.CreateNewID;

/**
 * Business logic for appointments, including conflict checking and scheduling.
 */
public class AppointmentService {
    private final AppointmentRepository appointmentRepository = new AppointmentRepository();

    /**
     * Books a new appointment if there is no conflict.
     * @param patientId The patient booking the appointment.
     * @param doctorId The doctor for the appointment.
     * @param date The appointment date (format: YYYY-MM-DD).
     * @param time The appointment time (format: HH:MM).
     * @return The new appointment if successful, null if there is a conflict.
     */
    public Appointment bookAppointment(String patientId, String doctorId, String date, String time) {
        // Check for doctor-patient conflict
        if (hasConflict(doctorId, date, time)) {
            return null; // Doctor is already booked at this time
        }

        // Create new appointment
        String appointmentId = CreateNewID.newID(FileConstants.APPOINTMENTS_FILE, "APT");
        Appointment appointment = new Appointment(appointmentId, patientId, doctorId, date, time, "BOOKED");

        if (appointmentRepository.addAppointment(appointment)) {
            return appointment;
        }
        return null;
    }

    /**
     * Checks if a doctor has a conflict at the given date and time.
     * @param doctorId The doctor ID.
     * @param date The appointment date.
     * @param time The appointment time.
     * @return true if there is a conflict, false otherwise.
     */
    public boolean hasConflict(String doctorId, String date, String time) {
        return appointmentRepository.hasConflict(doctorId, date, time);
    }

    /**
     * Cancels an appointment.
     * @param appointmentId The ID of the appointment to cancel.
     * @return true if successful.
     */
    public boolean cancelAppointment(String appointmentId) {
        return appointmentRepository.cancelAppointment(appointmentId);
    }

    /**
     * Reschedules an appointment to a new date and time.
     * @param appointmentId The appointment to reschedule.
     * @param newDate The new date (format: YYYY-MM-DD).
     * @param newTime The new time (format: HH:MM).
     * @return true if successful, false if there is a conflict at the new time.
     */
    public boolean rescheduleAppointment(String appointmentId, String newDate, String newTime) {
        Appointment appointment = appointmentRepository.findById(appointmentId);
        if (appointment == null) return false;

        // Only a live appointment can be moved
        String status = appointment.getStatus();
        if (!status.equals("BOOKED") && !status.equals("RESCHEDULED")) {
            return false;
        }

        // Check for conflict at new time
        if (hasConflict(appointment.getDoctorId(), newDate, newTime)) {
            return false; // Doctor is already booked at new time
        }

        // Date and time have no setters, so save a copy with the new slot under the same ID
        Appointment moved = new Appointment(appointment.getAppointmentId(), appointment.getPatientId(),
                appointment.getDoctorId(), newDate, newTime, "RESCHEDULED");
        return appointmentRepository.updateAppointment(moved);
    }

    /**
     * Gets all appointments for a patient.
     * @param patientId The patient ID.
     * @return A list of the patient's appointments.
     */
    public List<Appointment> getPatientAppointments(String patientId) {
        return appointmentRepository.findByPatientId(patientId);
    }

    /**
     * Gets all appointments for a doctor.
     * @param doctorId The doctor ID.
     * @return A list of the doctor's appointments.
     */
    public List<Appointment> getDoctorAppointments(String doctorId) {
        return appointmentRepository.findByDoctorId(doctorId);
    }

    /**
     * Gets all appointments on a specific date for a doctor.
     * @param doctorId The doctor ID.
     * @param date The date to search for.
     * @return A list of appointments on that date.
     */
    public List<Appointment> getDoctorAppointmentsByDate(String doctorId, String date) {
        return appointmentRepository.findByDoctorAndDate(doctorId, date);
    }

    /**
     * Gets a specific appointment by ID.
     * @param appointmentId The appointment ID.
     * @return The appointment, or null if not found.
     */
    public Appointment getAppointment(String appointmentId) {
        return appointmentRepository.findById(appointmentId);
    }

    /**
     * Gets all appointments in the system.
     * @return A list of all appointments.
     */
    public List<Appointment> getAllAppointments() {
        return appointmentRepository.getAllAppointments();
    }
}
