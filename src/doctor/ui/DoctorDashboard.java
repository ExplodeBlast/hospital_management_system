package doctor.ui;

import javax.swing.JLabel;
import javax.swing.JPanel;

import shared.model.User;
import shared.ui.BaseDashboard;

public class DoctorDashboard extends BaseDashboard {

    public DoctorDashboard(User user) {
        super(user);
        addHomePage("Home", buildHomePage());
        showPage("Home");
    }

    private JPanel buildHomePage() {
        JPanel homePage = new JPanel();
        homePage.add(new JLabel("Welcome to the Doctor Dashboard!"));
        return homePage;
    }
}
