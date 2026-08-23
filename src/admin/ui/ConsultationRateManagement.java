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
import javax.swing.JTextField;

import admin.model.ConsultationRate;
import admin.repository.ConsultationRateRepository;
import shared.model.User;
import shared.repository.UserRepository;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;
import shared.validation.Validator;

/**
 * Assigns and edits how much each doctor charges per consultation.
 * Keyed by doctorId rather than a generated ID, so "Add" picks from doctors
 * who don't have a rate yet instead of creating a brand new record.
 */
public class ConsultationRateManagement extends JPanel {
    private final ConsultationRateRepository consultationRateRepository = new ConsultationRateRepository();
    private final UserRepository userRepository = new UserRepository();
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
        for (User user : userRepository.findAll()) {
            doctorsById.put(user.getUserID(), user);
        }

        List<Object[]> rows = new ArrayList<>();
        for (ConsultationRate rate : consultationRateRepository.findAll()) {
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
        Set<String> doctorsWithARate = new HashSet<>();
        for (ConsultationRate rate : consultationRateRepository.findAll()) {
            doctorsWithARate.add(rate.getDoctorId());
        }

        doctorChoices = new ArrayList<>();
        for (User doctor : userRepository.findByRole("DOCTOR")) {
            if (!doctorsWithARate.contains(doctor.getUserID())) {
                doctorChoices.add(doctor);
            }
        }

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
            String amountText = amountField.getText().trim();

            if (doctorIndex < 0 || amountText.isEmpty()) {
                UiHelpers.error(this, "Invalid Input", "All fields must be filled.");
                continue;
            }

            if (!Validator.isValidPositiveNumber(amountText)) {
                UiHelpers.error(this, "Invalid Number", "Amount must be a number of zero or more.");
                continue;
            }

            String doctorId = doctorChoices.get(doctorIndex).getUserID();

            synchronized (this) {
                ConsultationRate rate = new ConsultationRate(doctorId, Double.parseDouble(amountText));
                if (!consultationRateRepository.add(rate)) {
                    UiHelpers.error(this, "Add Failed", "Failed to add consultation rate for: " + doctorId);
                    continue;
                }
                JOptionPane.showMessageDialog(this, "Consultation rate added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                crudTablePanel.refresh();
                break;
            }
        }
    }

    private void editConsultationRate(String doctorId) {
        ConsultationRate rateToEdit = consultationRateRepository.findByDoctorId(doctorId);
        // The table is only reloaded on refresh, so the selected row may name a
        // doctor whose rate has since been removed from the file.
        if (rateToEdit == null) {
            UiHelpers.error(this, "Not Found", "That doctor no longer has a consultation rate.");
            crudTablePanel.refresh();
            return;
        }
        User doctor = userRepository.findById(doctorId);

        doctorComboBox.removeAllItems();
        doctorComboBox.addItem(doctorId + (doctor != null ? " - " + doctor.getFullName() : ""));
        doctorComboBox.setEnabled(false); // doctor cannot be changed once a rate exists
        amountField.setText(String.valueOf(rateToEdit.getAmount()));
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Edit Consultation Rate", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            String amountText = amountField.getText().trim();

            if (amountText.isEmpty()) {
                UiHelpers.error(this, "Invalid Input", "Amount must be filled.");
                continue;
            }

            if (!Validator.isValidPositiveNumber(amountText)) {
                UiHelpers.error(this, "Invalid Number", "Amount must be a number of zero or more.");
                continue;
            }

            double amount = Double.parseDouble(amountText);
            if (amount == rateToEdit.getAmount()) {
                UiHelpers.error(this, "No Changes", "No changes were made to the consultation rate.");
                continue;
            }

            rateToEdit.setAmount(amount);
            if (!consultationRateRepository.update(rateToEdit)) {
                UiHelpers.error(this, "Update Failed", "Failed to update consultation rate for: " + doctorId);
                crudTablePanel.refresh();
                return;
            }
            JOptionPane.showMessageDialog(this, "Consultation rate updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void deleteConsultationRates(String[] doctorIds) {
        for (String id : doctorIds) {
            if (!consultationRateRepository.delete(id)) {
                UiHelpers.error(this, "Delete Failed", "Failed to delete consultation rate for: " + id);
                crudTablePanel.refresh(); // earlier ones are already gone - do not leave them on screen
                return;
            }
        }
        crudTablePanel.refresh();
    }
}
