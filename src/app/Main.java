package app;

import auth.ui.LoginFrame;
import common.utils.DataFiles;
import common.utils.FileOperationException;
import common.utils.SelfCheckIssue;
import common.utils.SelfCheckReport;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Starts the application.
 */
public class Main {

    private Main() {
        throw new AssertionError("no instances");
    }

    /**
     * Checks the data files, then opens the login window.
     * @param args Not used.
     */
    public static void main(String[] args) {
        
        // initalize check files exist

        if (!DataFiles.ensureExist()) {
            JOptionPane.showMessageDialog(null, "Failed to initialize data files.", "Error", JOptionPane.ERROR_MESSAGE);
        }

        // Runs before the self-check, so rows still in an older column layout
        // are brought up to date rather than reported as broken on every start.
        if (!DataFiles.migrate()) {
            JOptionPane.showMessageDialog(null, "Failed to update the data files to the current format.", "Error", JOptionPane.ERROR_MESSAGE);
        }

        SelfCheckReport reports = DataFiles.selfCheck();

        try {
            if (!DataFiles.ensureAdminUserExists()) {
                JOptionPane.showMessageDialog(null, "There is no admin account, and the default one could not be created.\nIts username or email may already be in use.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (FileOperationException e) {
            JOptionPane.showMessageDialog(null, "An error occurred while ensuring admin user exists: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }

        if (reports.hasIssues()) {
            StringBuilder message = new StringBuilder("Data file issues detected:\n");
            for (SelfCheckIssue issue : reports.getIssues()) {
                message.append(issue.getfilePath()).append(" line ").append(issue.getlineNumber()).append(": ").append(issue.getmessage()).append("\n");
            }
            message.append("\nPlease fix or remove these rows.");
            JOptionPane.showMessageDialog(null, message.toString(), "Data File Issues", JOptionPane.WARNING_MESSAGE);
        }

        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
