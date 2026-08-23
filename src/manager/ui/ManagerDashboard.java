package manager.ui;

import javax.swing.JPanel;
import javax.swing.JLabel;

import shared.ui.BaseDashboard;
import shared.model.User;

public class ManagerDashboard extends BaseDashboard {

    public ManagerDashboard(User user) {
        super(user);
        addHomePage("Home", buildHomePage());
        showPage("Home");
    }

    private JPanel buildHomePage() {
        JPanel homePage = new JPanel();
        homePage.add(new JLabel("Welcome to the Manager Dashboard!"));
        return homePage;
    }
}
