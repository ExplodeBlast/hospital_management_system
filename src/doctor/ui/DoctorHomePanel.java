package doctor.ui;

import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Landing page with shortcuts to the Doctor's clinical work. */
public class DoctorHomePanel extends JPanel {
    public DoctorHomePanel(Runnable showAppointments, Runnable showConsultation, Runnable showHistory) {
        setLayout(new GridLayout(4, 1, 10, 10));
        setBorder(BorderFactory.createEmptyBorder(60, 160, 60, 160));
        add(new JLabel("Doctor Clinical Workspace", SwingConstants.CENTER));
        add(button("My Appointments", showAppointments));
        add(button("New Consultation", showConsultation));
        add(button("Medical History", showHistory));
    }

    private JButton button(String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(e -> action.run());
        return button;
    }
}
