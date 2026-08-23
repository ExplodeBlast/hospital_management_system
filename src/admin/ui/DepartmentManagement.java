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
import admin.repository.DepartmentRepository;
import common.constants.FileConstants;
import shared.service.CreateNewID;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;

public class DepartmentManagement extends JPanel {
    private final DepartmentRepository departmentRepository = new DepartmentRepository();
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
        for (Department department : departmentRepository.findAll()) {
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

            String name = nameField.getText().trim();
            String description = descriptionField.getText().trim();

            if (name.isEmpty() || description.isEmpty()) {
                UiHelpers.error(this, "Invalid Input", "All fields must be filled.");
                continue;
            }

            synchronized (this) {
                String newId = CreateNewID.newID(FileConstants.DEPARTMENTS_FILE, "D");
                Department department = new Department(newId, name, description);
                if (!departmentRepository.addDepartment(department)) {
                    UiHelpers.error(this, "Add Failed", "Failed to add department: " + newId);
                    continue;
                }
                JOptionPane.showMessageDialog(this, "Department added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                crudTablePanel.refresh();
                break;
            }
        }
    }

    private void editDepartment(String departmentId) {
        Department departmentToEdit = departmentRepository.findById(departmentId);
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

            String name = nameField.getText().trim();
            String description = descriptionField.getText().trim();

            if (name.isEmpty() || description.isEmpty()) {
                UiHelpers.error(this, "Invalid Input", "All fields must be filled.");
                continue;
            }

            if (name.equals(departmentToEdit.getName()) && description.equals(departmentToEdit.getDescription())) {
                UiHelpers.error(this, "No Changes", "No changes were made to the department.");
                continue;
            }

            departmentToEdit.setName(name);
            departmentToEdit.setDescription(description);

            if (!departmentRepository.updateDepartment(departmentToEdit)) {
                UiHelpers.error(this, "Update Failed", "Failed to update department: " + departmentId);
                crudTablePanel.refresh();
                return;
            }
            JOptionPane.showMessageDialog(this, "Department updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void deleteDepartments(String[] departmentIds) {
        for (String id : departmentIds) {
            if (!departmentRepository.deleteDepartment(id)) {
                UiHelpers.error(this, "Delete Failed", "Failed to delete department: " + id);
                crudTablePanel.refresh(); // earlier ones are already gone - do not leave them on screen
                return;
            }
        }
        crudTablePanel.refresh();
    }
}
