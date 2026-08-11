package doctor.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JPanel;

import shared.model.User;
import shared.ui.BaseDashboard;

/** Main navigation window for the Doctor role. */
public class DoctorDashboard extends BaseDashboard {
    private static final String HOME = "Home";
    private static final String APPOINTMENTS = "My Appointments";
    private static final String CONSULTATION = "Consultation";
    private static final String HISTORY = "Medical History";

    private final DoctorConsultationPanel consultationPanel;
    private final DoctorAppointmentsPanel appointmentsPanel;
    private final DoctorHistoryPanel historyPanel;

    public DoctorDashboard(User user) {
        super(user);
        consultationPanel = new DoctorConsultationPanel(user, this::consultationSaved);
        appointmentsPanel = new DoctorAppointmentsPanel(user, appointment -> {
            consultationPanel.loadAppointment(appointment);
            showPage(CONSULTATION);
        });
        historyPanel = new DoctorHistoryPanel(user);

        addPage(HOME, new DoctorHomePanel(
                () -> openAppointments(), () -> showPage(CONSULTATION), () -> openHistory()));
        addPage(APPOINTMENTS, appointmentsPanel);
        addPage(CONSULTATION, consultationPanel);
        addPage(HISTORY, historyPanel);
        add(buildNavigation(), BorderLayout.WEST);
        showPage(HOME);
    }

    private JPanel buildNavigation() {
        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 10));
        navigation.setPreferredSize(new java.awt.Dimension(150, 0));
        navigation.add(navButton(HOME, () -> showPage(HOME)));
        navigation.add(navButton(APPOINTMENTS, this::openAppointments));
        navigation.add(navButton(CONSULTATION, () -> showPage(CONSULTATION)));
        navigation.add(navButton(HISTORY, this::openHistory));
        return navigation;
    }

    private JButton navButton(String label, Runnable action) {
        JButton button = new JButton(label);
        button.setPreferredSize(new java.awt.Dimension(135, 32));
        button.addActionListener(e -> action.run());
        return button;
    }

    private void openAppointments() {
        appointmentsPanel.refreshAppointments();
        showPage(APPOINTMENTS);
    }

    private void openHistory() {
        historyPanel.refreshHistory();
        showPage(HISTORY);
    }

    private void consultationSaved() {
        historyPanel.refreshHistory();
        showPage(HISTORY);
    }
}
