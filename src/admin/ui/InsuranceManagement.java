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
import admin.repository.InsuranceRepository;
import common.constants.FileConstants;
import shared.service.CreateNewID;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;
import shared.validation.Validator;

public class InsuranceManagement extends JPanel {
    private final InsuranceRepository insuranceRepository = new InsuranceRepository();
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
        for (Insurance insurance : insuranceRepository.findAll()) {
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

            String name = nameField.getText().trim();
            String coverageText = coverageField.getText().trim();

            if (name.isEmpty() || coverageText.isEmpty()) {
                UiHelpers.error(this, "Invalid Input", "All fields must be filled.");
                continue;
            }

            if (!Validator.isValidPositiveNumber(coverageText)) {
                UiHelpers.error(this, "Invalid Number", "Coverage must be a number of zero or more.");
                continue;
            }
            synchronized (this) {
                String newId = CreateNewID.newID(FileConstants.INSURANCE_FILE, "I");
                Insurance insurance = new Insurance(newId, name, Double.parseDouble(coverageText));
                if (!insuranceRepository.addInsurance(insurance)) {
                    UiHelpers.error(this, "Add Failed", "Failed to add insurance plan: " + newId);
                    continue;
                }
                JOptionPane.showMessageDialog(this, "Insurance plan added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                crudTablePanel.refresh();
                break;
            }
        }
    }

    private void editInsurance(String insuranceId) {
        Insurance insuranceToEdit = insuranceRepository.findById(insuranceId);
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

            String name = nameField.getText().trim();
            String coverageText = coverageField.getText().trim();

            if (name.isEmpty() || coverageText.isEmpty()) {
                UiHelpers.error(this, "Invalid Input", "All fields must be filled.");
                continue;
            }

            if (!Validator.isValidPositiveNumber(coverageText)) {
                UiHelpers.error(this, "Invalid Number", "Coverage must be a number of zero or more.");
                continue;
            }

            double coverage = Double.parseDouble(coverageText);

            if (name.equals(insuranceToEdit.getName()) && coverage == insuranceToEdit.getCoverage()) {
                UiHelpers.error(this, "No Changes", "No changes were made to the insurance plan.");
                continue;
            }

            insuranceToEdit.setName(name);
            insuranceToEdit.setCoverage(coverage);

            if (!insuranceRepository.updateInsurance(insuranceToEdit)) {
                UiHelpers.error(this, "Update Failed", "Failed to update insurance plan: " + insuranceId);
                crudTablePanel.refresh();
                return;
            }
            JOptionPane.showMessageDialog(this, "Insurance plan updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void deleteInsurances(String[] insuranceIds) {
        for (String id : insuranceIds) {
            if (!insuranceRepository.deleteInsurance(id)) {
                UiHelpers.error(this, "Delete Failed", "Failed to delete insurance plan: " + id);
                crudTablePanel.refresh(); // earlier ones are already gone - do not leave them on screen
                return;
            }
        }
        crudTablePanel.refresh();
    }
}
