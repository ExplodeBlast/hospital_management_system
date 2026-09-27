package admin.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

import admin.model.Insurance;
import admin.model.Medicine;
import admin.service.InsuranceService;
import admin.service.MedicineService;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;

public class InsuranceManagement extends JPanel {
    private final InsuranceService insuranceService = new InsuranceService();
    private final MedicineService medicineService = new MedicineService();
    private final CrudTablePanel crudTablePanel;

    private final JTextField nameField = new JTextField();
    private final JTextField coverageField = new JTextField();
    private final JList<String> medicineList = new JList<>();
    private List<Medicine> medicineChoices = new ArrayList<>(); // mirrors medicineList by index

    public InsuranceManagement() {
        setLayout(new BorderLayout());

        crudTablePanel = new CrudTablePanel(
            new String[]{"ID", "Name", "Coverage", "Covered Medicines"},
            this::loadRows,
            this::addInsurancePanel,
            this::editInsurance,
            this::deleteInsurances
        );
        add(crudTablePanel, BorderLayout.CENTER);
    }

    private List<Object[]> loadRows() {
        Map<String, String> medicineNames = new HashMap<>();
        for (Medicine medicine : medicineService.getAllMedicines()) {
            medicineNames.put(medicine.getMedicineId(), medicine.getName());
        }
        List<Object[]> rows = new ArrayList<>();
        for (Insurance insurance : insuranceService.getAllPlans()) {
            List<String> covered = new ArrayList<>();
            for (String medicineId : insurance.getMedicineIds()) {
                covered.add(medicineNames.getOrDefault(medicineId, medicineId));
            }
            rows.add(new Object[]{insurance.getInsuranceId(), insurance.getName(), insurance.getCoverage(),
                    String.join(", ", covered)});
        }
        return rows;
    }

    private JPanel formPanel() {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.add(new JLabel("Name:"));
        formPanel.add(nameField);
        formPanel.add(new JLabel("Coverage:"));
        formPanel.add(coverageField);
        formPanel.add(new JLabel("Covered Medicines (Ctrl+click to choose several):"));
        formPanel.add(new JScrollPane(medicineList));
        return formPanel;
    }

    private void loadMedicineChoices(List<String> coveredIds) {
        medicineChoices = medicineService.getAllMedicines();
        DefaultListModel<String> names = new DefaultListModel<>();
        for (Medicine medicine : medicineChoices) {
            names.addElement(medicine.getName());
        }
        medicineList.setModel(names);
        for (int i = 0; i < medicineChoices.size(); i++) {
            if (coveredIds.contains(medicineChoices.get(i).getMedicineId())) {
                medicineList.addSelectionInterval(i, i);
            }
        }
    }

    private List<String> selectedMedicineIds() {
        List<String> ids = new ArrayList<>();
        for (int index : medicineList.getSelectedIndices()) {
            ids.add(medicineChoices.get(index).getMedicineId());
        }
        return ids;
    }

    private void addInsurancePanel() {
        nameField.setText("");
        coverageField.setText("");
        loadMedicineChoices(new ArrayList<>());
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Add Insurance Plan", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            try {
                if (insuranceService.addPlan(nameField.getText(), coverageField.getText(), selectedMedicineIds()) == null) {
                    UiHelpers.error(this, "Add Failed", "Failed to save the insurance plan.");
                    continue;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            JOptionPane.showMessageDialog(this, "Insurance plan added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void editInsurance(String insuranceId) {
        Insurance insuranceToEdit = insuranceService.getPlan(insuranceId);
        // The table is only reloaded on refresh, so the selected row may name a
        // plan that has since been removed from the file.
        if (insuranceToEdit == null) {
            UiHelpers.error(this, "Not Found", "That insurance plan no longer exists.");
            crudTablePanel.refresh();
            return;
        }
        nameField.setText(insuranceToEdit.getName());
        coverageField.setText(String.valueOf(insuranceToEdit.getCoverage()));
        loadMedicineChoices(insuranceToEdit.getMedicineIds());
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Edit Insurance Plan", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            try {
                if (!insuranceService.updatePlan(insuranceId, nameField.getText(), coverageField.getText(),
                        selectedMedicineIds())) {
                    UiHelpers.error(this, "Update Failed", "Failed to update insurance plan: " + insuranceId);
                    crudTablePanel.refresh();
                    return;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            JOptionPane.showMessageDialog(this, "Insurance plan updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void deleteInsurances(String[] insuranceIds) {
        try {
            if (!insuranceService.deletePlans(insuranceIds)) {
                UiHelpers.error(this, "Delete Failed", "Some insurance plans could not be deleted.");
            }
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelpers.error(this, "Cannot Delete", e.getMessage());
        }
        crudTablePanel.refresh();
    }
}
