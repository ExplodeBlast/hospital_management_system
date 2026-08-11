package doctor.repository;

import java.util.ArrayList;
import java.util.List;

import appointment.model.Appointment;
import common.constants.FileConstants;
import common.utils.FileManager;

/** Provides read-only appointment access for the Doctor module. */
public class DoctorAppointmentRepository {
    public List<Appointment> findByDoctorId(String doctorId) {
        List<Appointment> appointments = new ArrayList<>();
        for (String line : FileManager.readLines(FileConstants.APPOINTMENTS_FILE)) {
            Appointment appointment = Appointment.fromLine(line);
            if (appointment != null && appointment.getDoctorId().equals(doctorId)) {
                appointments.add(appointment);
            }
        }
        return appointments;
    }
}
