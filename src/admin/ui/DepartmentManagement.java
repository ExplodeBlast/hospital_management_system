package admin.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import admin.model.Department;
import admin.service.DepartmentService;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;

public class DepartmentManagement extends JPanel {
    private final DepartmentService departmentService = new DepartmentService();
    private final CrudTablePanel crudTablePanel;

    private final JTextField nameField = new JTextField();
    private final JTextField descriptionField = new JTextField();

    public DepartmentManagement() {
        setLayout(new BorderLayout());

        crudTablePanel = new CrudTablePanel(
            new String[]{"ID", "Name", "Description"},
            this::loadRows,
            this::addDepartmentPanel,
            this::editDepartment,
            this::deleteDepartments
        );
        add(crudTablePanel, BorderLayout.CENTER);
    }

    private List<Object[]> loadRows() {
        List<Object[]> rows = new ArrayList<>();
        for (Department department : departmentService.getAllDepartments()) {
            rows.add(new Object[]{department.getDepartmentId(), department.getName(), department.getDescription()});
        }
        return rows;
    }

    private JPanel formPanel() {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.add(new JLabel("Name:"));
        formPanel.add(nameField);
        formPanel.add(new JLabel("Description:"));
        formPanel.add(descriptionField);
        return formPanel;
    }

    private void addDepartmentPanel() {
        nameField.setText("");
        descriptionField.setText("");
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Add Department", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            try {
                if (departmentService.addDepartment(nameField.getText(), descriptionField.getText()) == null) {
                    UiHelpers.error(this, "Add Failed", "Failed to save the department.");
                    continue;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            JOptionPane.showMessageDialog(this, "Department added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void editDepartment(String departmentId) {
        Department departmentToEdit = departmentService.getDepartment(departmentId);
        // The table is only reloaded on refresh, so the selected row may name a
        // department that has since been removed from the file.
        if (departmentToEdit == null) {
            UiHelpers.error(this, "Not Found", "That department no longer exists.");
            crudTablePanel.refresh();
            return;
        }
        nameField.setText(departmentToEdit.getName());
        descriptionField.setText(departmentToEdit.getDescription());
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Edit Department", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            try {
                if (!departmentService.updateDepartment(departmentId, nameField.getText(), descriptionField.getText())) {
                    UiHelpers.error(this, "Update Failed", "Failed to update department: " + departmentId);
                    crudTablePanel.refresh();
                    return;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            JOptionPane.showMessageDialog(this, "Department updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void deleteDepartments(String[] departmentIds) {
        try {
            if (!departmentService.deleteDepartments(departmentIds)) {
                UiHelpers.error(this, "Delete Failed", "Some departments could not be deleted.");
            }
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelpers.error(this, "Cannot Delete", e.getMessage());
        }
        crudTablePanel.refresh();
    }
}
