package doctor.service;

import java.util.List;

import appointment.model.Appointment;
import doctor.repository.DoctorAppointmentRepository;

/** Applies Doctor-specific rules to appointment access and consultation completion. */
public class DoctorAppointmentService {
    private final DoctorAppointmentRepository repository = new DoctorAppointmentRepository();

    public List<Appointment> getAppointmentsForDoctor(String doctorId) {
        if (doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor ID is required.");
        }
        return repository.findByDoctorId(doctorId.trim());
    }

    public boolean canStartConsultation(Appointment appointment) {
        if (appointment == null) return false;
        return "BOOKED".equals(appointment.getStatus())
                || "RESCHEDULED".equals(appointment.getStatus());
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
    }

    public void validateConsultationAppointment(String doctorId, Appointment appointment) {
        if (doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor ID is required.");
        }
        if (appointment == null || !doctorId.trim().equals(appointment.getDoctorId())) {
            throw new SecurityException("This appointment does not belong to the logged-in doctor.");
        }
        if (!canStartConsultation(appointment)) {
            throw new IllegalArgumentException("Only booked or rescheduled appointments can be completed.");
        }
    }
}
