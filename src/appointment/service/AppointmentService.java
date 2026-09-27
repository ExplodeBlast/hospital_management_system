package appointment.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import manager.model.DoctorShift;
import manager.repository.DoctorShiftRepository;
import notification.service.NotificationService;
import shared.model.User;
import shared.repository.UserRepository;
import shared.service.CreateNewID;
import shared.validation.Validator;

public class AppointmentService {
    public static final int SLOT_MINUTES = 30;

    private final AppointmentRepository appointmentRepository = new AppointmentRepository();
    private final DoctorShiftRepository shiftRepository = new DoctorShiftRepository();
    private final UserRepository userRepository = new UserRepository();

    public Appointment bookAppointment(String patientId, String doctorId, String date, String time) {
        User current = SessionManager.requireRole("PATIENT");
        if (!current.getUserID().equals(patientId)) {
            throw new SecurityException("You can only book appointments for yourself.");
        }
        checkSlot(null, patientId, doctorId, date, time);

        String appointmentId = CreateNewID.newID(FileConstants.APPOINTMENTS_FILE, "APT");
        Appointment appointment = new Appointment(appointmentId, patientId, doctorId, date.trim(), time.trim(), "BOOKED");

        if (!appointmentRepository.addAppointment(appointment)) {
            return null;
        }
        new NotificationService().send(doctorId, "APPOINTMENT", current.getFullName() + " booked an appointment on "
                + appointment.getDate() + " at " + appointment.getTime() + " (" + appointmentId + ").");
        return appointment;
    }

    public boolean hasConflict(String doctorId, String date, String time) {
        SessionManager.requireRole("PATIENT", "DOCTOR", "ADMIN", "MANAGER");
        if (!Validator.isValidTime(time)) {
            return false;
        }
        for (Appointment other : appointmentRepository.findByDoctorId(doctorId)) {
            if (!other.getStatus().equals("CANCELLED") && isTooClose(other, date, LocalTime.parse(time))) {
                return true;
            }
        }
        return false;
    }

    public boolean cancelAppointment(String appointmentId) {
        User current = SessionManager.requireRole("PATIENT");
        Appointment appointment = findOwnAppointment(current, appointmentId);

        if (appointment.getStatus().equals("COMPLETED")) {
            throw new IllegalArgumentException("A completed appointment cannot be cancelled.");
        }
        if (appointment.getStatus().equals("CANCELLED")) {
            throw new IllegalArgumentException("This appointment is already cancelled.");
        }
        if (!appointmentRepository.cancelAppointment(appointmentId)) {
            return false;
        }
        new NotificationService().send(appointment.getDoctorId(), "APPOINTMENT", current.getFullName()
                + " cancelled the appointment on " + appointment.getDate() + " at " + appointment.getTime()
                + " (" + appointmentId + ").");
        return true;
    }

    public boolean rescheduleAppointment(String appointmentId, String newDate, String newTime) {
        User current = SessionManager.requireRole("PATIENT");
        Appointment appointment = findOwnAppointment(current, appointmentId);

        String status = appointment.getStatus();
        if (!status.equals("BOOKED") && !status.equals("RESCHEDULED")) {
            throw new IllegalArgumentException("A " + status.toLowerCase() + " appointment cannot be rescheduled.");
        }
        if (newDate != null && newTime != null && newDate.trim().equals(appointment.getDate())
                && newTime.trim().equals(appointment.getTime())) {
            throw new IllegalArgumentException("That is already the appointment's date and time.");
        }
        checkSlot(appointmentId, appointment.getPatientId(), appointment.getDoctorId(), newDate, newTime);

        // Date and time have no setters, so save a copy with the new slot under the same ID
        Appointment moved = new Appointment(appointment.getAppointmentId(), appointment.getPatientId(),
                appointment.getDoctorId(), newDate.trim(), newTime.trim(), "RESCHEDULED");
        if (!appointmentRepository.updateAppointment(moved)) {
            return false;
        }
        new NotificationService().send(appointment.getDoctorId(), "APPOINTMENT", current.getFullName()
                + " moved the appointment on " + appointment.getDate() + " at " + appointment.getTime()
                + " to " + moved.getDate() + " at " + moved.getTime() + " (" + appointmentId + ").");
        return true;
    }

    public List<DoctorShift> getDoctorShifts(String doctorId, String date) {
        SessionManager.requireRole("PATIENT", "DOCTOR", "ADMIN", "MANAGER");
        List<DoctorShift> result = new ArrayList<>();
        for (DoctorShift shift : shiftRepository.findByDoctorID(doctorId)) {
            if (date != null && shift.getDay().equals(date.trim())) {
                result.add(shift);
            }
        }
        return result;
    }

    public List<String> getAvailableDates(String doctorId) {
        SessionManager.requireRole("PATIENT", "DOCTOR", "ADMIN", "MANAGER");
        TreeSet<String> dates = new TreeSet<>();
        for (DoctorShift shift : shiftRepository.findByDoctorID(doctorId)) {
            try {
                if (!LocalDate.parse(shift.getDay()).isBefore(LocalDate.now())) {
                    dates.add(shift.getDay());
                }
            } catch (DateTimeParseException e) {
                continue;
            }
        }
        return new ArrayList<>(dates);
    }

    public List<String> getAvailableTimes(String doctorId, String date) {
        User current = SessionManager.requireRole("PATIENT");
        TreeSet<String> times = new TreeSet<>();
        for (DoctorShift shift : getDoctorShifts(doctorId, date)) {
            LocalTime slot;
            LocalTime end;
            try {
                slot = LocalTime.parse(shift.getStartTime());
                end = LocalTime.parse(shift.getEndTime());
            } catch (DateTimeParseException e) {
                continue;
            }
            while (!slot.plusMinutes(SLOT_MINUTES).isAfter(end) && slot.isBefore(slot.plusMinutes(SLOT_MINUTES))) {
                try {
                    checkSlot(null, current.getUserID(), doctorId, date, slot.toString());
                    times.add(slot.toString());
                } catch (IllegalArgumentException e) {
                    // Same check as booking, so a slot that is taken or already past is left out
                }
                slot = slot.plusMinutes(SLOT_MINUTES);
            }
        }
        return new ArrayList<>(times);
    }

    public List<Appointment> getPatientAppointments(String patientId) {
        User current = SessionManager.requireRole("PATIENT", "DOCTOR", "ADMIN", "MANAGER");
        if (current.getRole().equals("PATIENT") && !current.getUserID().equals(patientId)) {
            throw new SecurityException("You can only view your own appointments.");
        }
        return appointmentRepository.findByPatientId(patientId);
    }

    public List<Appointment> getDoctorAppointments(String doctorId) {
        SessionManager.requireRole("DOCTOR", "ADMIN", "MANAGER");
        return appointmentRepository.findByDoctorId(doctorId);
    }

    public List<Appointment> getDoctorAppointmentsByDate(String doctorId, String date) {
        SessionManager.requireRole("DOCTOR", "ADMIN", "MANAGER");
        return appointmentRepository.findByDoctorAndDate(doctorId, date);
    }

    public Appointment getAppointment(String appointmentId) {
        User current = SessionManager.requireRole("PATIENT", "DOCTOR", "ADMIN", "MANAGER");
        Appointment appointment = appointmentRepository.findById(appointmentId);
        if (appointment != null && current.getRole().equals("PATIENT")
                && !appointment.getPatientId().equals(current.getUserID())) {
            throw new SecurityException("You can only view your own appointments.");
        }
        return appointment;
    }

    public List<Appointment> getAllAppointments() {
        SessionManager.requireRole("DOCTOR", "ADMIN", "MANAGER");
        return appointmentRepository.getAllAppointments();
    }

    private Appointment findOwnAppointment(User current, String appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment " + appointmentId + " was not found.");
        }
        if (!appointment.getPatientId().equals(current.getUserID())) {
            throw new SecurityException("You can only change your own appointments.");
        }
        return appointment;
    }

    private void checkSlot(String appointmentId, String patientId, String doctorId, String date, String time) {
        if (Validator.isEmpty(doctorId) || Validator.isEmpty(date) || Validator.isEmpty(time)) {
            throw new IllegalArgumentException("Please choose a doctor, a date and a time.");
        }
        date = date.trim();
        time = time.trim();

        LocalDate day;
        LocalTime slot;
        try {
            day = LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date. Use YYYY-MM-DD, for example 2026-10-01.");
        }
        if (!Validator.isValidTime(time)) {
            throw new IllegalArgumentException("Invalid time. Use HH:MM in 24-hour format, for example 14:30.");
        }
        slot = LocalTime.parse(time);
        if (!LocalDateTime.of(day, slot).isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("The appointment must be in the future.");
        }

        User doctor = userRepository.findById(doctorId);
        if (doctor == null || !doctor.getRole().equals("DOCTOR")) {
            throw new IllegalArgumentException("Doctor " + doctorId + " does not exist.");
        }
        if (!isOnShift(doctorId, date, slot)) {
            throw new IllegalArgumentException(doctor.getFullName() + " is not on shift for a " + SLOT_MINUTES
                    + "-minute appointment at " + time + " on " + date + ".");
        }

        for (Appointment other : appointmentRepository.findByDoctorId(doctorId)) {
            if (!other.getStatus().equals("CANCELLED") && !other.getAppointmentId().equals(appointmentId)
                    && isTooClose(other, date, slot)) {
                throw new IllegalArgumentException("The doctor is already booked at that time. Please choose another slot.");
            }
        }

        for (Appointment other : appointmentRepository.findByPatientId(patientId)) {
            boolean active = other.getStatus().equals("BOOKED") || other.getStatus().equals("RESCHEDULED");
            if (active && !other.getAppointmentId().equals(appointmentId) && isTooClose(other, date, slot)) {
                throw new IllegalArgumentException("You already have an appointment at that time.");
            }
        }
    }

    private boolean isTooClose(Appointment other, String date, LocalTime slot) {
        if (!other.getDate().equals(date) || !Validator.isValidTime(other.getTime())) {
            return false;
        }
        long gap = Duration.between(LocalTime.parse(other.getTime()), slot).abs().toMinutes();
        return gap < SLOT_MINUTES;
    }

    private boolean isOnShift(String doctorId, String date, LocalTime slot) {
        for (DoctorShift shift : shiftRepository.findByDoctorID(doctorId)) {
            if (!shift.getDay().equals(date)) continue;
            try {
                LocalTime start = LocalTime.parse(shift.getStartTime());
                LocalTime end = LocalTime.parse(shift.getEndTime());
                if (!slot.isBefore(start) && !slot.plusMinutes(SLOT_MINUTES).isAfter(end)
                        && slot.isBefore(slot.plusMinutes(SLOT_MINUTES))) {
                    return true;
                }
            } catch (DateTimeParseException e) {
                continue;
            }
        }
        return false;
    }
}
