package admin.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import admin.model.DoctorManagerAssignment;
import admin.service.DoctorManagerService;
import admin.service.UserService;
import shared.model.User;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;

public class DoctorManagerManagement extends JPanel {
    private final DoctorManagerService doctorManagerService = new DoctorManagerService();
    private final UserService userService = new UserService();
    private final CrudTablePanel crudTablePanel;

    private final JComboBox<String> doctorComboBox = new JComboBox<>();
    private final JComboBox<String> managerComboBox = new JComboBox<>();
    private List<User> doctorChoices = new ArrayList<>();
    private List<User> managerChoices = new ArrayList<>();

    public DoctorManagerManagement() {
        setLayout(new BorderLayout());

        crudTablePanel = new CrudTablePanel(
            new String[]{"Doctor ID", "Doctor Name", "Manager ID", "Manager Name"},
            this::loadRows,
            this::assignPanel,
            this::editAssignment,
            this::unassign
        );
        add(crudTablePanel, BorderLayout.CENTER);
    }

    private List<Object[]> loadRows() {
        Map<String, String> managerOf = new HashMap<>();
        for (DoctorManagerAssignment assignment : doctorManagerService.getAllAssignments()) {
            managerOf.put(assignment.getDoctorId(), assignment.getManagerId());
        }
        Map<String, User> usersById = new HashMap<>();
        for (User user : userService.getAllUsers()) {
            usersById.put(user.getUserID(), user);
        }

        List<Object[]> rows = new ArrayList<>();
        for (User doctor : userService.getUsersByRole("DOCTOR")) {
            String managerId = managerOf.get(doctor.getUserID());
            User manager = managerId == null ? null : usersById.get(managerId);
            rows.add(new Object[]{
                doctor.getUserID(),
                doctor.getFullName(),
                managerId == null ? "(none)" : managerId,
                manager == null ? "" : manager.getFullName()
            });
        }
        return rows;
    }

    private boolean loadManagerChoices(String selectedManagerId) {
        managerChoices = userService.getUsersByRole("MANAGER");
        if (managerChoices.isEmpty()) {
            UiHelpers.error(this, "No Managers Available", "Add a user with the MANAGER role first.");
            return false;
        }
        managerComboBox.removeAllItems();
        for (int i = 0; i < managerChoices.size(); i++) {
            User manager = managerChoices.get(i);
            managerComboBox.addItem(manager.getUserID() + " - " + manager.getFullName());
            if (manager.getUserID().equals(selectedManagerId)) {
                managerComboBox.setSelectedIndex(i);
            }
        }
        return true;
    }

    private void assignPanel() {
        doctorChoices = new ArrayList<>();
        for (User doctor : userService.getUsersByRole("DOCTOR")) {
            if (doctorManagerService.getManagerIdForDoctor(doctor.getUserID()) == null) {
                doctorChoices.add(doctor);
            }
        }
        if (doctorChoices.isEmpty()) {
            UiHelpers.error(this, "No Doctors Available", "Every doctor already has a manager. Use Edit to change one.");
            return;
        }
        if (!loadManagerChoices(null)) return;

        doctorComboBox.removeAllItems();
        for (User doctor : doctorChoices) {
            doctorComboBox.addItem(doctor.getUserID() + " - " + doctor.getFullName());
        }

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.add(new JLabel("Doctor:"));
        formPanel.add(doctorComboBox);
        formPanel.add(new JLabel("Manager:"));
        formPanel.add(managerComboBox);

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Assign Doctor to Manager", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            int doctorIndex = doctorComboBox.getSelectedIndex();
            int managerIndex = managerComboBox.getSelectedIndex();
            if (doctorIndex < 0 || managerIndex < 0) {
                UiHelpers.error(this, "Invalid Input", "Choose a doctor and a manager.");
                continue;
            }

            try {
                if (!doctorManagerService.assignManager(doctorChoices.get(doctorIndex).getUserID(),
                        managerChoices.get(managerIndex).getUserID())) {
                    UiHelpers.error(this, "Assign Failed", "Failed to save the assignment.");
                    continue;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            JOptionPane.showMessageDialog(this, "Doctor assigned to manager successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void editAssignment(String doctorId) {
        String currentManagerId = doctorManagerService.getManagerIdForDoctor(doctorId);
        if (!loadManagerChoices(currentManagerId)) return;

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.add(new JLabel("Manager for " + doctorId + ":"));
        formPanel.add(managerComboBox);

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Choose Manager", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            int managerIndex = managerComboBox.getSelectedIndex();
            if (managerIndex < 0) {
                UiHelpers.error(this, "Invalid Input", "Choose a manager.");
                continue;
            }
            String managerId = managerChoices.get(managerIndex).getUserID();

            try {
                boolean saved = currentManagerId == null
                    ? doctorManagerService.assignManager(doctorId, managerId)
                    : doctorManagerService.reassignManager(doctorId, managerId);
                if (!saved) {
                    UiHelpers.error(this, "Update Failed", "Failed to save the assignment for: " + doctorId);
                    crudTablePanel.refresh();
                    return;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            JOptionPane.showMessageDialog(this, "Manager assignment updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void unassign(String[] doctorIds) {
        for (String doctorId : doctorIds) {
            try {
                if (!doctorManagerService.unassignManager(doctorId)) {
                    UiHelpers.error(this, "Delete Failed", "Failed to remove the manager of: " + doctorId);
                    break;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Cannot Remove", e.getMessage());
                break;
            }
        }
        crudTablePanel.refresh();
    }
}
