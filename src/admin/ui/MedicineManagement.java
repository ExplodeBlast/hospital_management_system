package admin.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import admin.model.Medicine;
import admin.service.MedicineService;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;

public class MedicineManagement extends JPanel {
    private final MedicineService medicineService = new MedicineService();
    private final CrudTablePanel crudTablePanel;

    private final JTextField nameField = new JTextField();
    private final JTextField priceField = new JTextField();

    public MedicineManagement() {
        setLayout(new BorderLayout());

        crudTablePanel = new CrudTablePanel(
            new String[]{"ID", "Name", "Price"},
            this::loadRows,
            this::addMedicinePanel,
            this::editMedicine,
            this::deleteMedicines
        );
        add(crudTablePanel, BorderLayout.CENTER);
    }

    private List<Object[]> loadRows() {
        List<Object[]> rows = new ArrayList<>();
        for (Medicine medicine : medicineService.getAllMedicines()) {
            rows.add(new Object[]{medicine.getMedicineId(), medicine.getName(), String.format("RM %.2f", medicine.getPrice())});
        }
        return rows;
    }

    private JPanel formPanel() {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.add(new JLabel("Name:"));
        formPanel.add(nameField);
        formPanel.add(new JLabel("Price (RM):"));
        formPanel.add(priceField);
        return formPanel;
    }

    private void addMedicinePanel() {
        nameField.setText("");
        priceField.setText("");
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Add Medicine", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            try {
                if (medicineService.addMedicine(nameField.getText(), priceField.getText()) == null) {
                    UiHelpers.error(this, "Add Failed", "Failed to save the medicine.");
                    continue;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            JOptionPane.showMessageDialog(this, "Medicine added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void editMedicine(String medicineId) {
        Medicine medicineToEdit = medicineService.getMedicine(medicineId);
        if (medicineToEdit == null) {
            UiHelpers.error(this, "Not Found", "That medicine no longer exists.");
            crudTablePanel.refresh();
            return;
        }
        nameField.setText(medicineToEdit.getName());
        priceField.setText(String.valueOf(medicineToEdit.getPrice()));
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Edit Medicine", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            try {
                if (!medicineService.updateMedicine(medicineId, nameField.getText(), priceField.getText())) {
                    UiHelpers.error(this, "Update Failed", "Failed to update medicine: " + medicineId);
                    crudTablePanel.refresh();
                    return;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            JOptionPane.showMessageDialog(this, "Medicine updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void deleteMedicines(String[] medicineIds) {
        try {
            if (!medicineService.deleteMedicines(medicineIds)) {
                UiHelpers.error(this, "Delete Failed", "Some medicines could not be deleted.");
            }
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelpers.error(this, "Cannot Delete", e.getMessage());
        }
        crudTablePanel.refresh();
    }
}
