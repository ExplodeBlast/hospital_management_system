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
import javax.swing.JTextField;

import admin.model.ConsultationRate;
import admin.service.ConsultationRateService;
import admin.service.UserService;
import shared.model.User;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;

/**
 * Assigns and edits how much each doctor charges per consultation.
 * Keyed by doctorId rather than a generated ID, so "Add" picks from doctors
 * who don't have a rate yet instead of creating a brand new record.
 */
public class ConsultationRateManagement extends JPanel {
    private final ConsultationRateService rateService = new ConsultationRateService();
    private final UserService userService = new UserService();
    private final CrudTablePanel crudTablePanel;

    private final JComboBox<String> doctorComboBox = new JComboBox<>();
    private final JTextField amountField = new JTextField();
    private List<User> doctorChoices = new ArrayList<>(); // mirrors doctorComboBox items by index

    public ConsultationRateManagement() {
        setLayout(new BorderLayout());

        crudTablePanel = new CrudTablePanel(
            new String[]{"Doctor ID", "Doctor Name", "Amount"},
            this::loadRows,
            this::addConsultationRatePanel,
            this::editConsultationRate,
            this::deleteConsultationRates
        );
        add(crudTablePanel, BorderLayout.CENTER);
    }

    private List<Object[]> loadRows() {
        // Names are looked up from one pass over users.txt - calling findById
        // per row would re-read and re-parse the whole file for every rate.
        Map<String, User> doctorsById = new HashMap<>();
        for (User user : userService.getAllUsers()) {
            doctorsById.put(user.getUserID(), user);
        }

        List<Object[]> rows = new ArrayList<>();
        for (ConsultationRate rate : rateService.getAllRates()) {
            User doctor = doctorsById.get(rate.getDoctorId());
            rows.add(new Object[]{
                rate.getDoctorId(),
                doctor != null ? doctor.getFullName() : "(unknown)",
                rate.getAmount()
            });
        }
        return rows;
    }

    private JPanel formPanel() {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.add(new JLabel("Doctor:"));
        formPanel.add(doctorComboBox);
        formPanel.add(new JLabel("Amount:"));
        formPanel.add(amountField);
        return formPanel;
    }

    private void addConsultationRatePanel() {
        doctorChoices = rateService.getDoctorsWithoutRate();

        if (doctorChoices.isEmpty()) {
            UiHelpers.error(this, "No Doctors Available", "Every doctor already has a consultation rate.");
            return;
        }

        doctorComboBox.removeAllItems();
        for (User doctor : doctorChoices) {
            doctorComboBox.addItem(doctor.getUserID() + " - " + doctor.getFullName());
        }
        doctorComboBox.setEnabled(true);
        amountField.setText("");
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Add Consultation Rate", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            int doctorIndex = doctorComboBox.getSelectedIndex();
            String doctorId = doctorIndex < 0 ? null : doctorChoices.get(doctorIndex).getUserID();
            try {
                if (!rateService.addRate(doctorId, amountField.getText())) {
                    UiHelpers.error(this, "Add Failed", "Failed to add consultation rate for: " + doctorId);
                    continue;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            JOptionPane.showMessageDialog(this, "Consultation rate added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void editConsultationRate(String doctorId) {
        ConsultationRate rateToEdit = rateService.getRate(doctorId);
        // The table is only reloaded on refresh, so the selected row may name a
        // doctor whose rate has since been removed from the file.
        if (rateToEdit == null) {
            UiHelpers.error(this, "Not Found", "That doctor no longer has a consultation rate.");
            crudTablePanel.refresh();
            return;
        }
        User doctor = userService.getUser(doctorId);

        doctorComboBox.removeAllItems();
        doctorComboBox.addItem(doctorId + (doctor != null ? " - " + doctor.getFullName() : ""));
        doctorComboBox.setEnabled(false); // doctor cannot be changed once a rate exists
        amountField.setText(String.valueOf(rateToEdit.getAmount()));
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Edit Consultation Rate", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            try {
                if (!rateService.updateRate(doctorId, amountField.getText())) {
                    UiHelpers.error(this, "Update Failed", "Failed to update consultation rate for: " + doctorId);
                    crudTablePanel.refresh();
                    return;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            JOptionPane.showMessageDialog(this, "Consultation rate updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void deleteConsultationRates(String[] doctorIds) {
        try {
            if (!rateService.deleteRates(doctorIds)) {
                UiHelpers.error(this, "Delete Failed", "Some consultation rates could not be deleted.");
            }
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelpers.error(this, "Cannot Delete", e.getMessage());
        }
        crudTablePanel.refresh();
    }
}
