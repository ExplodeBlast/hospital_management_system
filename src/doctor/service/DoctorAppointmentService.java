package doctor.service;

import java.util.List;

import appointment.model.Appointment;
import doctor.repository.DoctorAppointmentRepository;

/** Applies Doctor-specific rules to read-only appointment access. */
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
}
