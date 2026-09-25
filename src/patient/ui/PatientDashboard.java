package patient.ui;

import javax.swing.JPanel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.BorderFactory;

import shared.ui.BaseDashboard;
import shared.model.User;
import patient.model.Patient;

import java.awt.BorderLayout;
import java.awt.GridLayout;

public class PatientDashboard extends BaseDashboard {

    private final Patient patient;

    public PatientDashboard(User user) {
        super(user);
        this.patient = (Patient) user;
        
        addHomePage("Home", buildHomePage());
        addPage("View Doctors", new ViewDoctorsPanel(this, patient));
        addPage("Book Appointment", new BookAppointmentPanel(this, patient));
        addPage("My Appointments", new ViewAppointmentsPanel(this, patient));
        addPage("Rate Doctor", new RateDoctorPanel(this, patient));
        addPage("Medical History", new ViewMedicalHistoryPanel(this, patient));
        addPage("My Prescriptions", new ViewPrescriptionsPanel(this, patient));
        addPage("My Bills", new ViewBillsPanel(this));
        
        showPage("Home");
    }

    /** Lets the panels in this package return to the home page; showPage itself is protected. */
    void goHome() {
        showPage("Home");
    }

    private JPanel buildHomePage() {
        JPanel homePage = new JPanel(new BorderLayout());
        homePage.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        // Title and welcome message
        JLabel titleLabel = new JLabel("<html><h2>Welcome to Patient Dashboard</h2></html>");
        
        JLabel infoLabel = new JLabel(
            "<html><p>Use the buttons below to manage your appointments and health information.</p></html>"
        );
        
        // Navigation buttons
        JPanel buttonPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        
        JButton doctorsButton = new JButton("View Doctors");
        JButton bookButton = new JButton("Book Appointment");
        JButton appointmentsButton = new JButton("My Appointments");
        JButton rateButton = new JButton("Rate Doctor");
        JButton historyButton = new JButton("Medical History");
        JButton prescriptionsButton = new JButton("My Prescriptions");
        JButton billsButton = new JButton("My Bills");
        
        doctorsButton.addActionListener(e -> showPage("View Doctors"));
        bookButton.addActionListener(e -> showPage("Book Appointment"));
        appointmentsButton.addActionListener(e -> showPage("My Appointments"));
        rateButton.addActionListener(e -> showPage("Rate Doctor"));
        historyButton.addActionListener(e -> showPage("Medical History"));
        prescriptionsButton.addActionListener(e -> showPage("My Prescriptions"));
        billsButton.addActionListener(e -> showPage("My Bills"));
        
        buttonPanel.add(doctorsButton);
        buttonPanel.add(bookButton);
        buttonPanel.add(appointmentsButton);
        buttonPanel.add(rateButton);
        buttonPanel.add(historyButton);
        buttonPanel.add(prescriptionsButton);
        buttonPanel.add(billsButton);
        
        homePage.add(titleLabel, BorderLayout.NORTH);
        homePage.add(infoLabel, BorderLayout.CENTER);
        homePage.add(buttonPanel, BorderLayout.SOUTH);
        
        return homePage;
    }
}
