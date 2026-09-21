package admin.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import admin.model.Department;
import admin.repository.DepartmentRepository;
import shared.model.User;
import shared.repository.UserRepository;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;

/**
 * Assigns doctors to departments. A doctor's assignment lives on the
 * department's own doctorIds list (in departments.txt) rather than as a
 * field on Doctor — Doctor has no column layout of its own, it uses User's
 * 8-column format directly, and a doctor-only extra column there would break
 * every existing user row's parsing.
 */
public class DoctorDepartmentManagement extends JPanel {
    private final DepartmentRepository departmentRepository = new DepartmentRepository();
    private final UserRepository userRepository = new UserRepository();
    private final CrudTablePanel crudTablePanel;

    private final JComboBox<String> doctorComboBox = new JComboBox<>();
    private final JComboBox<String> departmentComboBox = new JComboBox<>();
    private List<User> doctorChoices = new ArrayList<>(); // mirrors doctorComboBox items by index
    private List<Department> departmentChoices = new ArrayList<>(); // mirrors departmentComboBox items by index

    private final JLabel doctorLabel = new JLabel("Doctor:");
    private final JLabel departmentLabel = new JLabel("Department:");

    public DoctorDepartmentManagement() {
        setLayout(new BorderLayout());

        crudTablePanel = new CrudTablePanel(
            new String[]{"Doctor ID", "Doctor Name", "Department"},
            this::loadRows,
            this::addAssignmentPanel,
            this::editAssignment,
            this::deleteAssignments
        );
        add(crudTablePanel, BorderLayout.CENTER);
    }

    /** The department a doctor currently belongs to, or null if unassigned. */
    private Department findDepartmentOf(String doctorId) {
        for (Department department : departmentRepository.findAll()) {
            if (department.getDoctorIds().contains(doctorId)) {
                return department;
            }
        }
        return null;
    }

    private List<Object[]> loadRows() {
        // Names are looked up from one pass over users.txt - calling findById
        // per row would re-read and re-parse the whole file for every doctor.
        Map<String, User> doctorsById = new HashMap<>();
        for (User user : userRepository.findAll()) {
            doctorsById.put(user.getUserID(), user);
        }

        List<Object[]> rows = new ArrayList<>();
        for (Department department : departmentRepository.findAll()) {
            for (String doctorId : department.getDoctorIds()) {
                User doctor = doctorsById.get(doctorId);
                rows.add(new Object[]{
                    doctorId,
                    doctor != null ? doctor.getFullName() : "(unknown)",
                    department.getName()
                });
            }
        }
        return rows;
    }

    private JPanel formPanel() {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.add(doctorLabel);
        formPanel.add(doctorComboBox);
        formPanel.add(departmentLabel);
        formPanel.add(departmentComboBox);
        return formPanel;
    }

    private void loadDepartmentChoices() {
        departmentChoices = departmentRepository.findAll();
        departmentComboBox.removeAllItems();
        for (Department department : departmentChoices) {
            departmentComboBox.addItem(department.getDepartmentId() + " - " + department.getName());
        }
    }

    private void addAssignmentPanel() {
        List<Department> departments = departmentRepository.findAll();
        Set<String> assignedDoctorIds = new HashSet<>();
        for (Department department : departments) {
            assignedDoctorIds.addAll(department.getDoctorIds());
        }

        doctorChoices = new ArrayList<>();
        for (User doctor : userRepository.findByRole("DOCTOR")) {
            if (!assignedDoctorIds.contains(doctor.getUserID())) {
                doctorChoices.add(doctor);
            }
        }

        if (departments.isEmpty()) {
            UiHelpers.error(this, "No Departments Available", "Add a department first, in Department Management.");
            return;
        }
        if (doctorChoices.isEmpty()) {
            UiHelpers.error(this, "No Doctors Available", "Every doctor already has a department assigned.");
            return;
        }

        doctorComboBox.removeAllItems();
        for (User doctor : doctorChoices) {
            doctorComboBox.addItem(doctor.getUserID() + " - " + doctor.getFullName());
        }
        doctorComboBox.setEnabled(true);
        loadDepartmentChoices();
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Assign Doctor to Department", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            int doctorIndex = doctorComboBox.getSelectedIndex();
            int departmentIndex = departmentComboBox.getSelectedIndex();

            if (doctorIndex < 0 || departmentIndex < 0) {
                UiHelpers.error(this, "Invalid Input", "Choose a doctor and a department.");
                continue;
            }

            String doctorId = doctorChoices.get(doctorIndex).getUserID();
            Department department = departmentChoices.get(departmentIndex);

            synchronized (this) {
                department.getDoctorIds().add(doctorId);
                if (!departmentRepository.updateDepartment(department)) {
                    UiHelpers.error(this, "Assign Failed", "Failed to assign a department for: " + doctorId);
                    department.getDoctorIds().remove(doctorId);
                    continue;
                }
                JOptionPane.showMessageDialog(this, "Doctor assigned to department successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                crudTablePanel.refresh();
                break;
            }
        }
    }

    private void editAssignment(String doctorId) {
        Department currentDepartment = findDepartmentOf(doctorId);
        // The table is only reloaded on refresh, so the selected row may name a
        // doctor whose assignment has since been removed from the file.
        if (currentDepartment == null) {
            UiHelpers.error(this, "Not Found", "That doctor is no longer assigned to a department.");
            crudTablePanel.refresh();
            return;
        }
        User doctor = userRepository.findById(doctorId);

        doctorComboBox.removeAllItems();
        doctorComboBox.addItem(doctorId + (doctor != null ? " - " + doctor.getFullName() : ""));
        doctorComboBox.setEnabled(false); // doctor cannot be changed, only which department they're in

        loadDepartmentChoices();
        for (int i = 0; i < departmentChoices.size(); i++) {
            if (departmentChoices.get(i).getDepartmentId().equals(currentDepartment.getDepartmentId())) {
                departmentComboBox.setSelectedIndex(i);
                break;
            }
        }
        final JPanel formPanel = formPanel();
        formPanel.remove(doctorLabel); // doctor cannot be changed, only which department they're in
        formPanel.remove(doctorComboBox); // doctor cannot be changed, only which department they're in

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Edit Department Assignment", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            int departmentIndex = departmentComboBox.getSelectedIndex();
            if (departmentIndex < 0) {
                UiHelpers.error(this, "Invalid Input", "Choose a department.");
                continue;
            }

            Department newDepartment = departmentChoices.get(departmentIndex);
            if (newDepartment.getDepartmentId().equals(currentDepartment.getDepartmentId())) {
                UiHelpers.error(this, "No Changes", "No changes were made to the assignment.");
                continue;
            }

            // Moving a doctor is two writes, and a TXT file has no transaction
            // to wrap them in. If the second fails the first is undone, so the
            // doctor stays where they were instead of ending up in no
            // department at all.
            currentDepartment.getDoctorIds().remove(doctorId);
            if (!departmentRepository.updateDepartment(currentDepartment)) {
                currentDepartment.getDoctorIds().add(doctorId);
                UiHelpers.error(this, "Update Failed", "Failed to update department assignment for: " + doctorId);
                crudTablePanel.refresh();
                return;
            }

            newDepartment.getDoctorIds().add(doctorId);
            if (!departmentRepository.updateDepartment(newDepartment)) {
                newDepartment.getDoctorIds().remove(doctorId);
                currentDepartment.getDoctorIds().add(doctorId);

                if (departmentRepository.updateDepartment(currentDepartment)) {
                    UiHelpers.error(this, "Update Failed", doctorId + " could not be moved to "
                        + newDepartment.getName() + ", and is still in " + currentDepartment.getName() + ".");
                } else {
                    UiHelpers.error(this, "Update Failed", doctorId + " could not be moved to "
                        + newDepartment.getName() + ", and could not be put back into "
                        + currentDepartment.getName() + " either. They now have no department - reassign them.");
                }
                crudTablePanel.refresh();
                return;
            }
            JOptionPane.showMessageDialog(this, "Department assignment updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void deleteAssignments(String[] doctorIds) {
        for (String doctorId : doctorIds) {
            Department department = findDepartmentOf(doctorId);
            if (department == null) continue; // already unassigned

            department.getDoctorIds().remove(doctorId);
            if (!departmentRepository.updateDepartment(department)) {
                UiHelpers.error(this, "Delete Failed", "Failed to remove department assignment for: " + doctorId);
                crudTablePanel.refresh(); // earlier ones are already gone - do not leave them on screen
                return;
            }
        }
        crudTablePanel.refresh();
    }
}
