package doctor.service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import admin.repository.ConsultationRateRepository;
import appointment.model.Appointment;
import common.session.SessionManager;
import doctor.repository.DoctorAppointmentRepository;
import notification.service.NotificationService;
import shared.model.User;

/** Applies Doctor-specific rules to appointment access and consultation completion. */
public class DoctorAppointmentService {
    private final DoctorAppointmentRepository repository = new DoctorAppointmentRepository();
    private final ConsultationRateRepository rateRepository = new ConsultationRateRepository();

    public List<Appointment> getAppointmentsForDoctor(String doctorId) {
        return repository.findByDoctorId(requireDoctor(doctorId));
    }

    public boolean canStartConsultation(Appointment appointment) {
        if (appointment == null) return false;
        return "BOOKED".equals(appointment.getStatus())
                || "RESCHEDULED".equals(appointment.getStatus());
    }

    public void checkReadyForConsultation(String doctorId, Appointment appointment) {
        validateConsultationAppointment(doctorId, appointment);
        if (rateRepository.findByDoctorId(appointment.getDoctorId()) == null) {
            throw new IllegalStateException("Your consultation rate has not been set, so the patient "
                    + "cannot be billed. Please ask Admin to set your consultation rate first.");
        }
    }

    public void completeConsultation(String doctorId, Appointment appointment) {
        validateConsultationAppointment(doctorId, appointment);

        String oldLine = appointment.toLine();
        Appointment completedAppointment = new Appointment(appointment.getAppointmentId(),
                appointment.getPatientId(), appointment.getDoctorId(), appointment.getDate(),
                appointment.getTime(), "COMPLETED");
        if (!repository.update(oldLine, completedAppointment)) {
            throw new IllegalStateException("Appointment could not be marked as completed.");
        }
        appointment.setStatus("COMPLETED");
        new NotificationService().send(appointment.getPatientId(), "APPOINTMENT", "Your consultation with "
                + SessionManager.getCurrentUser().getFullName() + " on " + appointment.getDate()
                + " is complete (" + appointment.getAppointmentId() + ").");
    }

    public void validateConsultationAppointment(String doctorId, Appointment appointment) {
        doctorId = requireDoctor(doctorId);
        if (appointment == null || !doctorId.equals(appointment.getDoctorId())) {
            throw new SecurityException("This appointment does not belong to the logged-in doctor.");
        }
        if (!canStartConsultation(appointment)) {
            throw new IllegalArgumentException("Only booked or rescheduled appointments can be completed.");
        }
        LocalDate date;
        try {
            date = LocalDate.parse(appointment.getDate());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("The appointment date is not valid.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("This appointment is on " + appointment.getDate()
                    + ". A consultation can only be recorded on or after the appointment date.");
        }
    }

    private String requireDoctor(String doctorId) {
        User user = SessionManager.requireRole("DOCTOR");
        if (doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor ID is required.");
        }
        if (!doctorId.trim().equals(user.getUserID())) {
            throw new SecurityException("Doctors can only view their own appointments.");
        }
        return doctorId.trim();
    }
}
