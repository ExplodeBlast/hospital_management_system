import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import admin.model.AdminStaff;
import admin.ui.AdminDashboard;
import appointment.model.Appointment;
import auth.service.EncryptionService;
import auth.ui.LoginFrame;
import auth.ui.RegisterFrame;
import common.constants.FileConstants;
import common.utils.FileManager;
import doctor.model.Doctor;
import doctor.ui.DoctorDashboard;
import manager.ui.ManagerDashboard;
import medicalrecord.model.MedicalManager;
import notification.ui.NotificationFrame;
import patient.model.Patient;
import patient.ui.PatientDashboard;
import shared.model.User;
import shared.ui.BaseDashboard;
import shared.ui.ProfilePanel;

/** Seeds demo data, opens every screen of the HMS and renders it to PNG for the report. */
public class Shots {
    static File out;

    public static void main(String[] args) throws Exception {
        out = new File(args[0]);
        out.mkdirs();
        seed();

        User admin = User.fromLine(line(FileConstants.USERS_FILE, "U001"));
        User manager = User.fromLine(line(FileConstants.USERS_FILE, "U002"));
        User doctor = User.fromLine(line(FileConstants.USERS_FILE, "U003"));
        User patient = User.fromLine(line(FileConstants.USERS_FILE, "U005"));

        // Login + Register
        LoginFrame login = onEdt(() -> { LoginFrame f = new LoginFrame(); f.addNotify(); f.validate(); return f; });
        fill(login, "sarahlim", "password123");
        snap(login, "login.png");
        RegisterFrame register = onEdt(() -> new RegisterFrame(login));
        showModal(register);
        fill(register, "ahmadfaiz", "password123", "Ahmad Faiz", "0123456789", "ahmad@mail.com");
        snap(register, "register.png");
        onEdt(() -> { register.dispose(); return null; });
        onEdt(() -> { login.dispose(); return null; });

        // Admin
        AdminDashboard adminDash = dashboard(() -> new AdminDashboard(admin));
        pages(adminDash, "admin", "Dashboard", "User Management", "Department Management", "Ward Management",
                "Insurance Management", "Consultation Management", "Assign Doctors", "Consultation Rooms", "Labs", "X-Ray Rooms");
        NotificationFrame notif = onEdt(() -> new NotificationFrame(adminDash, "U005"));
        showModal(notif);
        snap(notif, "notifications.png");
        onEdt(() -> { notif.dispose(); return null; });
        ProfilePanel profile = onEdt(() -> new ProfilePanel(adminDash, patient));
        showModal(profile);
        snap(profile, "profile.png");
        onEdt(() -> { profile.dispose(); adminDash.dispose(); return null; });

        // Manager
        ManagerDashboard mgrDash = dashboard(() -> new ManagerDashboard(manager));
        pages(mgrDash, "manager", "Home", "Departments", "Doctor Shifts", "Revenue", "Reports");
        onEdt(() -> { mgrDash.dispose(); return null; });

        // Doctor
        DoctorDashboard docDash = dashboard(() -> new DoctorDashboard(doctor));
        pages(docDash, "doctor", "Home", "My Appointments", "Medical History");
        Object consultation = field(docDash, "consultationPanel");
        Appointment apt = Appointment.fromLine(line(FileConstants.APPOINTMENTS_FILE, "APT001"));
        onEdt(() -> { try {
            consultation.getClass().getMethod("loadAppointment", Appointment.class).invoke(consultation, apt);
        } catch (Exception e) { throw new RuntimeException(e); } return null; });
        setText(consultation, "vitalSigns", "BP 118/76, HR 70, Temp 36.7C");
        setText(consultation, "diagnosis", "Mild hypertension");
        setText(consultation, "notes", "Advised low-salt diet and regular exercise. Review in 4 weeks.");
        setText(consultation, "labRequest", "Lipid profile");
        setText(consultation, "medicine", "Amlodipine");
        setText(consultation, "dosage", "5mg once daily");
        setText(consultation, "duration", "30 days");
        setText(consultation, "prescriptionNotes", "Take in the morning");
        onEdt(() -> { ((javax.swing.JComboBox<?>) field(consultation, "insurance")).setSelectedIndex(1); return null; });
        pages(docDash, "doctor", "Consultation");
        onEdt(() -> { docDash.dispose(); return null; });

        // Patient
        PatientDashboard patDash = dashboard(() -> new PatientDashboard(patient));
        pages(patDash, "patient", "Home", "View Doctors", "Book Appointment", "My Appointments", "Rate Doctor", "Medical History", "My Prescriptions");
        onEdt(() -> { patDash.dispose(); return null; });

        System.out.println("done");
        System.exit(0);
    }

    // ---- seeding -------------------------------------------------------------------------------

    static void seed() {
        String pw = EncryptionService.hash("password123");
        write(FileConstants.USERS_FILE,
            new AdminStaff("U001", "alicetan", pw, "Alice Tan", "F", "0121112222", "alice.tan@hms.com", "ADMIN").toLine(),
            new MedicalManager("U002", "michaellee", pw, "Michael Lee", "M", "0123334444", "michael.lee@hms.com", "MANAGER").toLine(),
            new Doctor("U003", "drwong", pw, "Dr. Wong Mei Ling", "F", "0125556666", "wong.ml@hms.com", "DOCTOR").toLine(),
            new Doctor("U004", "drkumar", pw, "Dr. Kumar Raj", "M", "0127778888", "kumar.raj@hms.com", "DOCTOR").toLine(),
            new Patient("U005", "sarahlim", pw, "Sarah Lim", "F", "0129990000", "sarah.lim@mail.com", "PATIENT").toLine(),
            new Patient("U006", "ahmadfaiz", pw, "Ahmad Faiz", "M", "0131234567", "ahmad.faiz@mail.com", "PATIENT").toLine());
        write(FileConstants.DEPARTMENTS_FILE,
            "D001|Cardiology|Heart and vascular care|U003",
            "D002|General Medicine|Primary care and check-ups|U004");
        write(FileConstants.WARDS_FILE, "W001|General Ward|20|12", "W002|Intensive Care Unit|8|3");
        write(FileConstants.FACILITIES_FILE,
            "CR001|CONSULTATION_ROOM|Consultation Room 1A|AVAILABLE",
            "CR002|CONSULTATION_ROOM|Consultation Room 1B|IN_USE",
            "L001|LAB|Blood Test Lab|AVAILABLE",
            "XR001|XRAY_ROOM|X-Ray Room 1|MAINTENANCE");
        write(FileConstants.INSURANCE_FILE, "I001|AIA Medical Card|150.0", "I002|Prudential Health|50.0");
        write(FileConstants.CONSULTATION_RATES_FILE, "U003|120.0", "U004|80.0");
        write(FileConstants.APPOINTMENTS_FILE,
            "APT001|U005|U003|2026-09-22|09:00|BOOKED",
            "APT002|U006|U004|2026-09-23|10:30|RESCHEDULED",
            "APT003|U005|U004|2026-09-10|14:00|COMPLETED");
        write(FileConstants.MEDICAL_RECORDS_FILE,
            "MR001|U005|U004|2026-09-10|BP 120/80, HR 72, Temp 36.8C|Seasonal influenza|Rest and fluids advised. Review if fever persists.|Paracetamol|Full blood count|None");
        write(FileConstants.PRESCRIPTIONS_FILE, "PR001|MR001|Paracetamol|500mg twice daily|5 days|Take after meals");
        write(FileConstants.BILLING_FILE, "B001|U005|80.0|50.0|30.0");
        write(FileConstants.FEEDBACK_FILE,
            "U005|U003|5|Very attentive and explained everything clearly",
            "U006|U004|4|Good consultation but the waiting time was long");
        write(FileConstants.DOCTOR_SHIFTS_FILE, "SH001|U003|Monday|08:00|16:00", "SH002|U004|Tuesday|12:00|20:00");
        write(FileConstants.NOTIFICATIONS_FILE,
            "N001|U005|APPOINTMENT|Your appointment APT001 with Dr. Wong Mei Ling on 2026-09-22 at 09:00 is confirmed.|2026-09-20T14:05:00|false",
            "N002|U005|BILLING|Bill B001 of RM 30.00 has been issued for your consultation.|2026-09-10T14:40:00|true");
        write(FileConstants.ACTIVITY_LOG_FILE,
            "2026-09-20T09:12:41|U001|alicetan|ADMIN|Logged in",
            "2026-09-20T09:15:03|U001|alicetan|ADMIN|Added consultation room CR002",
            "2026-09-20T14:05:00|U005|sarahlim|PATIENT|Booked appointment APT001");
    }

    static void write(String file, String... lines) {
        new File(file).getParentFile().mkdirs();
        new File(file).delete();
        for (String l : lines) FileManager.addLine(file, l);
    }

    static String line(String file, String id) {
        for (String l : FileManager.readLines(file)) if (l.startsWith(id + "|")) return l;
        throw new IllegalStateException(id + " not in " + file);
    }

    // ---- capture helpers -----------------------------------------------------------------------

    interface Make<T> { T make() throws Exception; }

    static <T> T onEdt(Make<T> m) throws Exception {
        List<Object> box = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> { try { box.add(m.make()); } catch (Exception e) { throw new RuntimeException(e); } });
        @SuppressWarnings("unchecked") T t = (T) (box.isEmpty() ? null : box.get(0));
        return t;
    }

    /**
     * Lays the frame out at the app's real 800x600 without mapping the window: a shown
     * window gets tiled to full screen by the window manager, which stretches every page.
     */
    static <T extends JFrame> T dashboard(Make<T> m) throws Exception {
        return onEdt(() -> { T f = m.make(); f.addNotify(); f.setSize(800, 600); f.validate(); return f; });
    }

    static void pages(JFrame dash, String prefix, String... names) throws Exception {
        Method showPage = BaseDashboard.class.getDeclaredMethod("showPage", String.class);
        showPage.setAccessible(true);
        for (String page : names) {
            onEdt(() -> { showPage.invoke(dash, page); dash.validate(); return null; });
            snap(dash, prefix + "-" + page.toLowerCase().replace(' ', '-') + ".png");
        }
    }

    /** Modal dialogs block invokeAndWait, so show them asynchronously and wait a moment. */
    static void showModal(java.awt.Dialog d) throws Exception {
        SwingUtilities.invokeLater(() -> d.setVisible(true));
        Thread.sleep(1000);
    }

    static void snap(Window w, String name) throws Exception {
        Thread.sleep(700);
        // Print the root pane, not the window: the native title bar otherwise overlaps the header.
        javax.swing.JRootPane root = ((javax.swing.RootPaneContainer) w).getRootPane();
        BufferedImage img = new BufferedImage(root.getWidth(), root.getHeight(), BufferedImage.TYPE_INT_RGB);
        SwingUtilities.invokeAndWait(() -> root.printAll(img.getGraphics()));
        ImageIO.write(img, "png", new File(out, name));
        System.out.println("captured " + name);
    }

    static void setText(Object panel, String fieldName, String value) throws Exception {
        javax.swing.text.JTextComponent c = (javax.swing.text.JTextComponent) field(panel, fieldName);
        onEdt(() -> { c.setText(value); return null; });
    }

    static Object field(Object o, String name) throws Exception {
        java.lang.reflect.Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }

    /** Fills JTextField/JPasswordField components in tree order. */
    static void fill(Container c, String... values) throws Exception {
        List<JTextField> fields = new ArrayList<>();
        collect(c, JTextField.class, fields);
        onEdt(() -> { for (int i = 0; i < values.length && i < fields.size(); i++) fields.get(i).setText(values[i]); return null; });
    }

    /** Fills JTextArea components in tree order, then any remaining JTextFields. */
    static void fillAreas(Container c, String... values) throws Exception {
        List<JTextArea> areas = new ArrayList<>();
        collect(c, JTextArea.class, areas);
        List<JTextField> fields = new ArrayList<>();
        collect(c, JTextField.class, fields);
        onEdt(() -> {
            int i = 0;
            for (JTextArea a : areas) if (i < values.length) a.setText(values[i++]);
            for (JTextField f : fields) if (i < values.length && f.getText().isEmpty() && !(f instanceof JPasswordField)) f.setText(values[i++]);
            return null;
        });
    }

    static <T> void collect(Container c, Class<T> type, List<T> into) {
        for (Component k : c.getComponents()) {
            if (type.isInstance(k)) into.add(type.cast(k));
            if (k instanceof Container) collect((Container) k, type, into);
        }
    }
}
