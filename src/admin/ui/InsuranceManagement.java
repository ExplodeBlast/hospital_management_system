package admin.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import admin.model.Insurance;
import admin.service.InsuranceService;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;

public class InsuranceManagement extends JPanel {
    private final InsuranceService insuranceService = new InsuranceService();
    private final CrudTablePanel crudTablePanel;

    private final JTextField nameField = new JTextField();
    private final JTextField coverageField = new JTextField();

    public InsuranceManagement() {
        setLayout(new BorderLayout());

        crudTablePanel = new CrudTablePanel(
            new String[]{"ID", "Name", "Coverage"},
            this::loadRows,
            this::addInsurancePanel,
            this::editInsurance,
            this::deleteInsurances
        );
        add(crudTablePanel, BorderLayout.CENTER);
    }

    private List<Object[]> loadRows() {
        List<Object[]> rows = new ArrayList<>();
        for (Insurance insurance : insuranceService.getAllPlans()) {
            rows.add(new Object[]{insurance.getInsuranceId(), insurance.getName(), insurance.getCoverage()});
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
        return formPanel;
    }

    private void addInsurancePanel() {
        nameField.setText("");
        coverageField.setText("");
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Add Insurance Plan", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            try {
                if (insuranceService.addPlan(nameField.getText(), coverageField.getText()) == null) {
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
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Edit Insurance Plan", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            try {
                if (!insuranceService.updatePlan(insuranceId, nameField.getText(), coverageField.getText())) {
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
