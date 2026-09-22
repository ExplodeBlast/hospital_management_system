package doctor.ui;

import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Landing page with shortcuts to the Doctor's clinical work. */
public class DoctorHomePanel extends JPanel {
    public DoctorHomePanel(Runnable showAppointments, Runnable showConsultation, Runnable showHistory) {
        // GridBagLayout with no constraints centres the menu instead of stretching it
        setLayout(new GridBagLayout());
        JPanel menu = new JPanel(new GridLayout(4, 1, 10, 10));
        menu.setPreferredSize(new Dimension(240, 180));
        menu.add(new JLabel("Doctor Clinical Workspace", SwingConstants.CENTER));
        menu.add(button("My Appointments", showAppointments));
        menu.add(button("New Consultation", showConsultation));
        menu.add(button("Medical History", showHistory));
        add(menu);
    }

    private JButton button(String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(e -> action.run());
        return button;
    }
}
