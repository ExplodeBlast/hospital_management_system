package admin.ui;

import javax.swing.JLabel;
import javax.swing.JPanel;

import shared.model.User;
import shared.ui.BaseDashboard;

public class AdminDashboard extends BaseDashboard {

    public AdminDashboard(User user) {
        super(user);
        addPage("Home", buildHomePage());
        showPage("Home");
    }

    private JPanel buildHomePage() {
        JPanel homePage = new JPanel();
        homePage.add(new JLabel("Welcome to the Admin Dashboard!"));
        return homePage;
    }
}