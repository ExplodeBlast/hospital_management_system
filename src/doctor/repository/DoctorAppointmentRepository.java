package doctor.repository;

import java.util.ArrayList;
import java.util.List;

import appointment.model.Appointment;
import common.constants.FileConstants;
import common.utils.FileManager;

/** Reads and updates appointment rows used by the Doctor module. */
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

    public boolean update(String oldLine, Appointment appointment) {
        return FileManager.editLine(FileConstants.APPOINTMENTS_FILE, oldLine, appointment.toLine());
    }
}
