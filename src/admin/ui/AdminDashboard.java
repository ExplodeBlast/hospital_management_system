package admin.ui;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import admin.model.FacilityType;
import shared.model.User;
import shared.ui.BaseDashboard;

public class AdminDashboard extends BaseDashboard {

    public AdminDashboard(User user) {
        super(user);
        addHomePage("Dashboard", buildHomePage());
        addPage("User Management", new UserManagement(user));
        addPage("Department Management", new DepartmentManagement());
        addPage("Ward Management", new WardManagement());
        addPage("Insurance Management", new InsuranceManagement());
        addPage("Medicine Management", new MedicineManagement());
        addPage("Consultation Management", new ConsultationRateManagement());
        addPage("Assign Doctors", new DoctorDepartmentManagement());
        addPage("Doctor Managers", new DoctorManagerManagement());
        addPage("Consultation Rooms", new FacilityManagement(FacilityType.CONSULTATION_ROOM));
        addPage("Labs", new FacilityManagement(FacilityType.LAB));
        addPage("X-Ray Rooms", new FacilityManagement(FacilityType.XRAY_ROOM));
        showPage("Dashboard");
    }

    // page to display all button after login and allow admin to navigate to different sections
    private JPanel buildHomePage() {
        JPanel homePage = new JPanel(new GridBagLayout());

        JLabel welcomeLabel = new JLabel("Welcome to the Admin Dashboard!");
        welcomeLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));

        JPanel menuPanel = new JPanel(new GridLayout(0, 1, 0, 10));
        menuPanel.add(welcomeLabel);
        for (JButton button : buildNavigationButton()) {
            menuPanel.add(button);
        }

        GridBagConstraints gbc = new GridBagConstraints();
        homePage.add(menuPanel, gbc);
        return homePage;
    }

    // page to display all button after login and allow admin to navigate to different sections
    private List<JButton> buildNavigationButton() {
        List<JButton> buttons = new ArrayList<>();

        JButton navigationButton = new JButton("User Management");
        navigationButton.addActionListener(e -> showPage("User Management"));
        buttons.add(navigationButton);
        
        JButton departmentButton = new JButton("Department Management");
        departmentButton.addActionListener(e -> showPage("Department Management"));
        buttons.add(departmentButton);

        JButton wardButton = new JButton("Ward Management");
        wardButton.addActionListener(e -> showPage("Ward Management"));
        buttons.add(wardButton);

        JButton assignDoctorsButton = new JButton("Assign Doctors");
        assignDoctorsButton.addActionListener(e -> showPage("Assign Doctors"));
        buttons.add(assignDoctorsButton);

        JButton doctorManagersButton = new JButton("Doctor Managers");
        doctorManagersButton.addActionListener(e -> showPage("Doctor Managers"));
        buttons.add(doctorManagersButton);

        JButton ConsultationButton = new JButton("Consultation Management");
        ConsultationButton.addActionListener(e -> showPage("Consultation Management"));
        buttons.add(ConsultationButton);

        JButton InsuranceButton = new JButton("Insurance Management");
        InsuranceButton.addActionListener(e -> showPage("Insurance Management"));
        buttons.add(InsuranceButton);

        JButton medicineButton = new JButton("Medicine Management");
        medicineButton.addActionListener(e -> showPage("Medicine Management"));
        buttons.add(medicineButton);

        JButton roomsButton = new JButton("Consultation Rooms");
        roomsButton.addActionListener(e -> showPage("Consultation Rooms"));
        buttons.add(roomsButton);

        JButton labsButton = new JButton("Labs");
        labsButton.addActionListener(e -> showPage("Labs"));
        buttons.add(labsButton);

        JButton xrayButton = new JButton("X-Ray Rooms");
        xrayButton.addActionListener(e -> showPage("X-Ray Rooms"));
        buttons.add(xrayButton);

        return buttons;
    }
}