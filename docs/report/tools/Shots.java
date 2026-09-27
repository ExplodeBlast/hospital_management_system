import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import admin.model.AdminStaff;
import admin.model.FacilityType;
import admin.service.DepartmentService;
import admin.service.DoctorManagerService;
import admin.service.FacilityService;
import admin.service.InsuranceService;
import admin.service.MedicineService;
import admin.service.UserService;
import admin.service.WardService;
import admin.ui.AdminDashboard;
import appointment.model.Appointment;
import appointment.service.AppointmentService;
import auth.service.AuthenticationService;
import auth.service.EncryptionService;
import auth.ui.LoginFrame;
import auth.ui.RegisterFrame;
import billing.service.BillingService;
import common.constants.FileConstants;
import common.session.SessionManager;
import common.utils.DataFiles;
import common.utils.FileManager;
import common.utils.SelfCheckIssue;
import common.utils.SelfCheckReport;
import doctor.service.DoctorAppointmentService;
import doctor.ui.DoctorDashboard;
import manager.service.DoctorShiftService;
import manager.ui.ManagerDashboard;
import medicalrecord.model.MedicalRecord;
import medicalrecord.service.MedicalRecordService;
import notification.service.NotificationService;
import notification.ui.NotificationFrame;
import patient.model.Feedback;
import patient.model.Patient;
import patient.service.FeedbackService;
import patient.ui.PatientDashboard;
import prescription.service.PrescriptionService;
import shared.model.User;
import shared.repository.UserRepository;
import shared.ui.BaseDashboard;
import shared.ui.ProfilePanel;

public class Shots {
    static File out;
    static final String PW = "password123";
    static final LocalDate TODAY = LocalDate.now();
    static final UserRepository USERS = new UserRepository();

    static final String[] CROPPED = {
        "admin-user-management.png", "admin-department-management.png", "admin-ward-management.png",
        "admin-insurance-management.png", "admin-medicine-management.png", "admin-consultation-management.png", "admin-assign-doctors.png",
        "admin-doctor-managers.png", "admin-consultation-rooms.png", "admin-labs.png", "admin-x-ray-rooms.png",
        "manager-departments.png"
    };

    public static void main(String[] args) throws Exception {
        out = new File(args[0]);
        out.mkdirs();
        seed();

        SelfCheckReport check = DataFiles.selfCheck();
        for (SelfCheckIssue i : check.getIssues()) {
            System.out.println("selfCheck: " + i.getfilePath() + ":" + i.getlineNumber() + " " + i.getmessage());
        }
        if (check.hasIssues()) throw new IllegalStateException("seeded data fails selfCheck");
        System.out.println("selfCheck: no issues");
        for (String file : FileConstants.ALL_DATA_FILES) dataShot(file);

        User admin = user("U001");
        User manager = user("U002");
        User doctor = user("U003");
        User patient = user("U005");

        SessionManager.logout();
        LoginFrame login = onEdt(() -> { LoginFrame f = new LoginFrame(); f.addNotify(); f.validate(); return f; });
        fill(login, "sarahlim", PW);
        snap(login, "login.png");
        RegisterFrame register = onEdt(() -> new RegisterFrame(login));
        showModal(register);
        fill(register, "nurulain", PW, "Nurul Ain", "0167654321", "nurul.ain@mail.com");
        snap(register, "register.png");
        onEdt(() -> { register.dispose(); return null; });

        Method askForNewPassword = LoginFrame.class.getDeclaredMethod("askForNewPassword", User.class);
        askForNewPassword.setAccessible(true);
        SwingUtilities.invokeLater(() -> { try { askForNewPassword.invoke(login, patient); } catch (Exception e) { } });
        JDialog newPassword = waitForDialog("Set a New Password");
        List<JPasswordField> passwords = new ArrayList<>();
        collect(newPassword, JPasswordField.class, passwords);
        onEdt(() -> { for (JPasswordField f : passwords) f.setText("NewPassword456"); return null; });
        snap(newPassword, "set-new-password.png");
        onEdt(() -> { newPassword.dispose(); login.dispose(); return null; });

        SessionManager.setCurrentUser(admin);
        AdminDashboard adminDash = dashboard(() -> new AdminDashboard(admin));
        pages(adminDash, "admin", "Dashboard", "User Management", "Department Management", "Ward Management",
                "Insurance Management", "Medicine Management", "Consultation Management", "Assign Doctors", "Doctor Managers",
                "Consultation Rooms", "Labs", "X-Ray Rooms");

        Object userManagement = findPage(adminDash, "UserManagement");
        Method resetPassword = userManagement.getClass().getDeclaredMethod("resetPassword", String.class);
        resetPassword.setAccessible(true);
        SwingUtilities.invokeLater(() -> { try { resetPassword.invoke(userManagement, "U006"); } catch (Exception e) { } });
        JDialog confirm = waitForDialog("Reset Password");
        List<JButton> buttons = new ArrayList<>();
        collect(confirm, JButton.class, buttons);
        for (JButton b : buttons) if (b.getText().equals("Yes")) SwingUtilities.invokeLater(b::doClick);
        JDialog reset = waitForDialog("Password Reset");
        snap(reset, "admin-reset-password.png");
        onEdt(() -> { reset.dispose(); return null; });

        SessionManager.setCurrentUser(patient);
        NotificationFrame notif = onEdt(() -> new NotificationFrame(adminDash, "U005"));
        showModal(notif);
        snap(notif, "notifications.png");
        onEdt(() -> { notif.dispose(); return null; });
        ProfilePanel profile = onEdt(() -> new ProfilePanel(adminDash, patient));
        showModal(profile);
        snap(profile, "profile.png");
        onEdt(() -> { profile.dispose(); adminDash.dispose(); return null; });

        SessionManager.setCurrentUser(manager);
        ManagerDashboard mgrDash = dashboard(() -> new ManagerDashboard(manager));
        pages(mgrDash, "manager", "Home", "Departments", "Doctor Shifts", "Revenue");
        onEdt(() -> { mgrDash.setSize(800, 800); mgrDash.validate(); return null; });
        pages(mgrDash, "manager", "Reports");
        onEdt(() -> { mgrDash.dispose(); return null; });

        SessionManager.setCurrentUser(doctor);
        DoctorDashboard docDash = dashboard(() -> new DoctorDashboard(doctor));
        pages(docDash, "doctor", "Home", "My Appointments");
        Object history = field(docDash, "historyPanel");
        onEdt(() -> {
            history.getClass().getMethod("refreshHistory").invoke(history);
            ((JTable) field(history, "recordsTable")).setRowSelectionInterval(0, 0);
            return null;
        });
        pages(docDash, "doctor", "Medical History");

        Object consultation = field(docDash, "consultationPanel");
        Appointment apt = Appointment.fromLine(line(FileConstants.APPOINTMENTS_FILE, "APT004"));
        onEdt(() -> { consultation.getClass().getMethod("loadAppointment", Appointment.class).invoke(consultation, apt); return null; });
        setText(consultation, "systolic", "142");
        setText(consultation, "diastolic", "92");
        setText(consultation, "temperature", "36.7");
        setText(consultation, "heartRate", "78");
        setText(consultation, "diagnosis", "Hypertension, follow-up");
        setText(consultation, "notes", "Blood pressure still above target. Dose increased; review in 4 weeks.");
        setText(consultation, "labRequest", "Renal function panel");
        setText(consultation, "xRayRequest", "Chest PA view");
        setText(consultation, "imagingRequest", "Echocardiogram");
        onEdt(() -> {
            DefaultTableModel meds = (DefaultTableModel) field(consultation, "medicines");
            meds.addRow(new Object[]{"M004", "Amlodipine 5mg", "10mg once daily", "30 days", "Take in the morning"});
            meds.addRow(new Object[]{"M005", "Hydrochlorothiazide 12.5mg", "12.5mg once daily", "30 days", ""});
            ((JComboBox<?>) field(consultation, "insurance")).setSelectedIndex(1);
            return null;
        });
        onEdt(() -> { docDash.setSize(800, 740); docDash.validate(); return null; });
        pages(docDash, "doctor", "Consultation");
        onEdt(() -> { docDash.dispose(); return null; });

        SessionManager.setCurrentUser(patient);
        PatientDashboard patDash = dashboard(() -> new PatientDashboard(patient));
        Object book = findPage(patDash, "BookAppointmentPanel");
        onEdt(() -> {
            JComboBox<?> doctors = (JComboBox<?>) field(book, "doctorCombo");
            for (int i = 0; i < doctors.getItemCount(); i++) {
                if (doctors.getItemAt(i).toString().startsWith("U003")) doctors.setSelectedIndex(i);
            }
            ((JComboBox<?>) field(book, "dateCombo")).setSelectedItem(TODAY.plusDays(1).toString());
            ((JComboBox<?>) field(book, "timeCombo")).setSelectedItem("10:30");
            return null;
        });
        pages(patDash, "patient", "Home", "View Doctors", "Book Appointment", "My Appointments", "Rate Doctor",
                "Medical History", "My Prescriptions", "My Bills");
        onEdt(() -> { patDash.dispose(); return null; });

        for (String name : CROPPED) crop(name, name.equals("admin-user-management.png") ? 292 : 260);
        System.out.println("done");
        System.exit(0);
    }

    static void seed() throws Exception {
        new File("data").mkdirs();
        DataFiles.ensureExist();

        User admin = new AdminStaff("U001", "alicetan", EncryptionService.hash(PW), "Alice Tan", "F",
                "0121112222", "alice.tan@hms.com", "ADMIN");
        FileManager.addLine(FileConstants.USERS_FILE, admin.toLine());
        SessionManager.setCurrentUser(admin);
        UserService users = new UserService();
        users.addUser("michaellee", PW, "Michael Lee", "M", "0123334444", "michael.lee@hms.com", "MANAGER", null);
        users.addUser("drwong", PW, "Dr. Wong Mei Ling", "F", "0125556666", "wong.ml@hms.com", "DOCTOR", "120");
        users.addUser("drkumar", PW, "Dr. Kumar Raj", "M", "0127778888", "kumar.raj@hms.com", "DOCTOR", "80");

        SessionManager.logout();
        AuthenticationService auth = new AuthenticationService();
        auth.register(new Patient("", "sarahlim", PW, "Sarah Lim", "F", "0129990000", "sarah.lim@mail.com", "PATIENT"));
        auth.register(new Patient("", "ahmadfaiz", PW, "Ahmad Faiz", "M", "0131234567", "ahmad.faiz@mail.com", "PATIENT"));

        SessionManager.setCurrentUser(admin);
        users.addUser("nurulhuda", PW, "Nurul Huda", "F", "0135556677", "nurul.huda@hms.com", "MANAGER", null);
        users.addUser("drtan", PW, "Dr. Tan Wei Ming", "M", "0142223333", "tan.wm@hms.com", "DOCTOR", "100");

        DepartmentService departments = new DepartmentService();
        departments.addDepartment("Cardiology", "Heart and vascular care");
        departments.addDepartment("General Medicine", "Primary care and check-ups");
        departments.assignDoctor("U003", "D001");
        departments.assignDoctor("U004", "D002");
        departments.assignDoctor("U008", "D002");

        WardService wards = new WardService();
        wards.addWard("General Ward", "20", "12");
        wards.addWard("Intensive Care Unit", "8", "3");

        FacilityService facilities = new FacilityService();
        facilities.addFacility(FacilityType.CONSULTATION_ROOM, "Consultation Room 1A", "AVAILABLE");
        facilities.addFacility(FacilityType.CONSULTATION_ROOM, "Consultation Room 1B", "IN_USE");
        facilities.addFacility(FacilityType.LAB, "Blood Test Lab", "AVAILABLE");
        facilities.addFacility(FacilityType.LAB, "Pathology Lab", "IN_USE");
        facilities.addFacility(FacilityType.XRAY_ROOM, "X-Ray Room 1", "MAINTENANCE");

        MedicineService medicines = new MedicineService();
        medicines.addMedicine("Paracetamol 500mg", "5.50");
        medicines.addMedicine("Vitamin C 1000mg", "12.00");
        medicines.addMedicine("Aspirin 100mg", "8.90");
        medicines.addMedicine("Amlodipine 5mg", "24.00");
        medicines.addMedicine("Hydrochlorothiazide 12.5mg", "15.60");

        InsuranceService insurance = new InsuranceService();
        insurance.addPlan("AIA Medical Card", "100", List.of("M001", "M003", "M004"));
        insurance.addPlan("Prudential Health", "50", List.of("M001"));

        DoctorManagerService doctorManagers = new DoctorManagerService();
        doctorManagers.assignManager("U003", "U002");
        doctorManagers.assignManager("U004", "U002");
        doctorManagers.assignManager("U008", "U007");

        DoctorShiftService shifts = new DoctorShiftService();
        SessionManager.setCurrentUser(user("U002"));
        shifts.createShift("U003", day(1), "08:00", "16:00");
        shifts.createShift("U004", day(1), "12:00", "20:00");
        shifts.createShift("U004", day(2), "09:00", "17:00");
        shifts.createShift("U003", day(5), "08:00", "12:00");
        SessionManager.setCurrentUser(user("U007"));
        shifts.createShift("U008", day(1), "09:00", "13:00");

        FileManager.addLine(FileConstants.APPOINTMENTS_FILE, new Appointment("APT001", "U005", "U004", day(-14), "14:00", "BOOKED").toLine());
        FileManager.addLine(FileConstants.APPOINTMENTS_FILE, new Appointment("APT002", "U006", "U003", day(-7), "10:00", "BOOKED").toLine());
        FileManager.addLine(FileConstants.APPOINTMENTS_FILE, new Appointment("APT003", "U005", "U003", day(-3), "09:30", "BOOKED").toLine());
        FileManager.addLine(FileConstants.APPOINTMENTS_FILE, new Appointment("APT004", "U005", "U003", day(0), "09:00", "BOOKED").toLine());

        consult("U004", "APT001", "128", "84", "38.2", "88", "Seasonal influenza",
                "Rest and fluids advised. Review if fever persists.", "Full blood count", "", "", "I002",
                new String[]{"M001", "500mg twice daily", "5 days", "Take after meals"},
                new String[]{"M002", "1000mg once daily", "7 days", ""});
        consult("U003", "APT002", "126", "82", "36.9", "74", "Chest pain on exertion",
                "ECG normal at rest. Stress test arranged.", "Lipid profile", "Chest PA view", "", null,
                new String[]{"M003", "100mg once daily", "30 days", "Take with food"});
        consult("U003", "APT003", "148", "94", "36.6", "80", "Mild hypertension",
                "Advised low-salt diet and regular exercise. Review in 4 weeks.", "", "", "Echocardiogram", "I001",
                new String[]{"M004", "5mg once daily", "30 days", "Take in the morning"});

        AppointmentService appointments = new AppointmentService();
        SessionManager.setCurrentUser(user("U005"));
        appointments.bookAppointment("U005", "U004", day(2), "10:30");
        appointments.rescheduleAppointment("APT005", day(2), "11:00");
        appointments.bookAppointment("U005", "U003", day(5), "09:00");
        appointments.cancelAppointment("APT006");
        FeedbackService feedback = new FeedbackService();
        feedback.addFeedback(new Feedback("U005", "U004", 4, "Clear explanation, but the waiting time was long"));
        feedback.addFeedback(new Feedback("U005", "U003", 5, "Very attentive and explained everything clearly"));
        SessionManager.setCurrentUser(user("U006"));
        appointments.bookAppointment("U006", "U003", day(1), "09:00");
        feedback.addFeedback(new Feedback("U006", "U003", 4, "Thorough check-up and friendly staff"));

        SessionManager.setCurrentUser(user("U005"));
        NotificationService notifications = new NotificationService();
        notifications.markAsRead(notifications.getInbox("U005").get(0));
        SessionManager.logout();

        // staff made by an admin must change their first password; the demo logs straight in
        for (User u : USERS.findAll()) {
            u.setMustChangePassword(false);
            USERS.updateUser(u);
        }
    }

    static void consult(String doctorId, String appointmentId, String sys, String dia, String temp, String hr,
                        String diagnosis, String notes, String lab, String xRay, String imaging, String insuranceId,
                        String[]... medicines) {
        SessionManager.setCurrentUser(user(doctorId));
        Appointment apt = Appointment.fromLine(line(FileConstants.APPOINTMENTS_FILE, appointmentId));
        MedicalRecordService records = new MedicalRecordService();
        PrescriptionService prescriptions = new PrescriptionService();
        MedicalRecord record = records.createRecord(apt.getPatientId(), doctorId, apt.getDate(),
                records.formatVitalSigns(sys, dia, temp, hr), diagnosis, notes, lab,
                records.formatImagingRequests(xRay, imaging));
        List<String> ids = new ArrayList<>();
        for (String[] m : medicines) {
            ids.add(prescriptions.createPrescription(doctorId, record.getRecordId(), m[0], m[1], m[2], m[3]).getPrescriptionId());
        }
        records.linkPrescriptions(doctorId, record, ids);
        new BillingService().createBill(appointmentId, record.getRecordId(), insuranceId);
        new DoctorAppointmentService().completeConsultation(doctorId, apt);
    }

    static String day(int offset) {
        return TODAY.plusDays(offset).toString();
    }

    static User user(String id) {
        return USERS.findById(id);
    }

    static String line(String file, String id) {
        for (String l : FileManager.readLines(file)) if (l.startsWith(id + "|")) return l;
        throw new IllegalStateException(id + " not in " + file);
    }

    static void dataShot(String file) throws Exception {
        List<String> lines = FileManager.readLines(file);
        Font mono = new Font(Font.MONOSPACED, Font.PLAIN, 14);
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        FontMetrics fm = probe.createGraphics().getFontMetrics(mono);
        int width = fm.stringWidth(file);
        for (String l : lines) width = Math.max(width, fm.stringWidth(l));
        width += 24;
        int header = 30, lineHeight = 22;
        int height = header + 10 + Math.max(1, lines.size()) * lineHeight + 8;

        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.setColor(new Color(0xE8, 0xE8, 0xE8));
        g.fillRect(0, 0, width, header);
        g.setColor(new Color(0x99, 0x99, 0x99));
        g.drawRect(0, 0, width - 1, height - 1);
        g.setFont(mono);
        g.setColor(new Color(0x22, 0x22, 0x22));
        g.drawString(file, 12, 20);
        int y = header + 10 + fm.getAscent();
        for (String l : lines) {
            g.drawString(l, 12, y);
            y += lineHeight;
        }
        g.dispose();
        String name = "data-" + new File(file).getName().replace(".txt", ".png");
        ImageIO.write(img, "png", new File(out, name));
        System.out.println("captured " + name);
    }

    static void crop(String name, int height) throws Exception {
        File f = new File(out, name);
        BufferedImage img = ImageIO.read(f);
        if (img.getHeight() > height) ImageIO.write(img.getSubimage(0, 0, img.getWidth(), height), "png", f);
    }

    interface Make<T> { T make() throws Exception; }

    static <T> T onEdt(Make<T> m) throws Exception {
        List<Object> box = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> { try { box.add(m.make()); } catch (Exception e) { throw new RuntimeException(e); } });
        @SuppressWarnings("unchecked") T t = (T) (box.isEmpty() ? null : box.get(0));
        return t;
    }

    // Laid out without being shown: a mapped window gets tiled full screen by the window manager.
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

    static void showModal(java.awt.Dialog d) throws Exception {
        SwingUtilities.invokeLater(() -> d.setVisible(true));
        Thread.sleep(1000);
    }

    static void snap(Window w, String name) throws Exception {
        Thread.sleep(700);
        javax.swing.JRootPane root = ((javax.swing.RootPaneContainer) w).getRootPane();
        BufferedImage img = new BufferedImage(root.getWidth(), root.getHeight(), BufferedImage.TYPE_INT_RGB);
        SwingUtilities.invokeAndWait(() -> root.printAll(img.getGraphics()));
        ImageIO.write(img, "png", new File(out, name));
        System.out.println("captured " + name);
    }

    static JDialog waitForDialog(String title) throws Exception {
        for (int i = 0; i < 50; i++) {
            for (Window w : Window.getWindows()) {
                if (w instanceof JDialog && w.isShowing() && title.equals(((JDialog) w).getTitle())) return (JDialog) w;
            }
            Thread.sleep(200);
        }
        throw new IllegalStateException("no dialog titled " + title);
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

    static Object findPage(Container c, String simpleName) {
        for (Component k : c.getComponents()) {
            if (k.getClass().getSimpleName().equals(simpleName)) return k;
            if (k instanceof Container) {
                Object found = findPage((Container) k, simpleName);
                if (found != null) return found;
            }
        }
        return null;
    }

    static void fill(Container c, String... values) throws Exception {
        List<JTextField> fields = new ArrayList<>();
        collect(c, JTextField.class, fields);
        onEdt(() -> { for (int i = 0; i < values.length && i < fields.size(); i++) fields.get(i).setText(values[i]); return null; });
    }

    static <T> void collect(Container c, Class<T> type, List<T> into) {
        for (Component k : c.getComponents()) {
            if (type.isInstance(k)) into.add(type.cast(k));
            if (k instanceof Container) collect((Container) k, type, into);
        }
    }
}
