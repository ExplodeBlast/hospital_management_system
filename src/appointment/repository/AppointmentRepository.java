package appointment.repository;

import java.util.ArrayList;
import java.util.List;

import appointment.model.Appointment;
import common.constants.FileConstants;
import common.utils.FileManager;

public class AppointmentRepository {

    private static final String FILE_PATH = FileConstants.APPOINTMENTS_FILE;

    public List<Appointment> findByPatientId(String patientId) {
        List<Appointment> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment appointment = Appointment.fromLine(line);
            if (appointment == null) continue;
            if (appointment.getPatientId().equals(patientId)) {
                result.add(appointment);
            }
        }
        return result;
    }

    public List<Appointment> findByDoctorId(String doctorId) {
        List<Appointment> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment appointment = Appointment.fromLine(line);
            if (appointment == null) continue;
            if (appointment.getDoctorId().equals(doctorId)) {
                result.add(appointment);
            }
        }
        return result;
    }

    public Appointment findById(String appointmentId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment appointment = Appointment.fromLine(line);
            if (appointment == null) continue;
            if (appointment.getAppointmentId().equals(appointmentId)) {
                return appointment;
            }
        }
        return null;
    }

    public List<Appointment> findByDoctorAndDate(String doctorId, String date) {
        List<Appointment> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment appointment = Appointment.fromLine(line);
            if (appointment == null) continue;
            if (appointment.getDoctorId().equals(doctorId) && appointment.getDate().equals(date)) {
                result.add(appointment);
            }
        }
        return result;
    }

    public boolean hasConflict(String doctorId, String date, String time) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment appointment = Appointment.fromLine(line);
            if (appointment == null) continue;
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

    public boolean addAppointment(Appointment appointment) {
        String line = appointment.toLine();
        return FileManager.addLine(FILE_PATH, line);
    }

    public boolean updateAppointment(Appointment appointment) {
        Appointment existing = findById(appointment.getAppointmentId());
        if (existing == null) return false;

        String oldLine = existing.toLine();
        String newLine = appointment.toLine();
        return FileManager.editLine(FILE_PATH, oldLine, newLine);
    }

    public boolean cancelAppointment(String appointmentId) {
        Appointment appointment = findById(appointmentId);
        if (appointment == null) return false;

        appointment.setStatus("CANCELLED");
        return updateAppointment(appointment);
    }

    public boolean deleteAppointment(String appointmentId) {
        Appointment appointment = findById(appointmentId);
        if (appointment == null) return false;

        String line = appointment.toLine();
        return FileManager.deleteLine(FILE_PATH, line);
    }

    public List<Appointment> getAllAppointments() {
        List<Appointment> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment appointment = Appointment.fromLine(line);
            if (appointment == null) continue;
            result.add(appointment);
        }
        return result;
    }
}
