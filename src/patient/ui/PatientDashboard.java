package patient.ui;

import javax.swing.JPanel;
import javax.swing.JLabel;

import shared.ui.BaseDashboard;
import shared.model.User;

public class PatientDashboard extends BaseDashboard {

    public PatientDashboard(User user) {
        super(user);
        addHomePage("Home", buildHomePage());
        showPage("Home");
    }

    private JPanel buildHomePage() {
        JPanel homePage = new JPanel();
        homePage.add(new JLabel("Welcome to the Patient Dashboard!"));
        return homePage;
    }

}
