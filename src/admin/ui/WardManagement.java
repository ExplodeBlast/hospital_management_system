package admin.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import admin.model.Ward;
import admin.service.WardService;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;

public class WardManagement extends JPanel {
    private final WardService wardService = new WardService();
    private final CrudTablePanel crudTablePanel;

    private final JTextField nameField = new JTextField();
    private final JTextField capacityField = new JTextField();
    private final JTextField occupancyField = new JTextField();

    public WardManagement() {
        setLayout(new BorderLayout());

        crudTablePanel = new CrudTablePanel(
            new String[]{"ID", "Name", "Capacity", "Occupancy"},
            this::loadRows,
            this::addWardPanel,
            this::editWard,
            this::deleteWards
        );
        add(crudTablePanel, BorderLayout.CENTER);
    }

    private List<Object[]> loadRows() {
        List<Object[]> rows = new ArrayList<>();
        for (Ward ward : wardService.getAllWards()) {
            rows.add(new Object[]{ward.getWardId(), ward.getName(), ward.getCapacity(), ward.getOccupancy()});
        }
        return rows;
    }

    private JPanel formPanel() {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.add(new JLabel("Name:"));
        formPanel.add(nameField);
        formPanel.add(new JLabel("Capacity:"));
        formPanel.add(capacityField);
        formPanel.add(new JLabel("Occupancy:"));
        formPanel.add(occupancyField);
        return formPanel;
    }

    private void addWardPanel() {
        nameField.setText("");
        capacityField.setText("");
        occupancyField.setText("");
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Add Ward", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            try {
                if (wardService.addWard(nameField.getText(), capacityField.getText(), occupancyField.getText()) == null) {
                    UiHelpers.error(this, "Add Failed", "Failed to save the ward.");
                    continue;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            JOptionPane.showMessageDialog(this, "Ward added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void editWard(String wardId) {
        Ward wardToEdit = wardService.getWard(wardId);
        // The table is only reloaded on refresh, so the selected row may name a
        // ward that has since been removed from the file.
        if (wardToEdit == null) {
            UiHelpers.error(this, "Not Found", "That ward no longer exists.");
            crudTablePanel.refresh();
            return;
        }
        nameField.setText(wardToEdit.getName());
        capacityField.setText(String.valueOf(wardToEdit.getCapacity()));
        occupancyField.setText(String.valueOf(wardToEdit.getOccupancy()));
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Edit Ward", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            try {
                if (!wardService.updateWard(wardId, nameField.getText(), capacityField.getText(), occupancyField.getText())) {
                    UiHelpers.error(this, "Update Failed", "Failed to update ward: " + wardId);
                    crudTablePanel.refresh();
                    return;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            JOptionPane.showMessageDialog(this, "Ward updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void deleteWards(String[] wardIds) {
        try {
            if (!wardService.deleteWards(wardIds)) {
                UiHelpers.error(this, "Delete Failed", "Some wards could not be deleted.");
            }
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelpers.error(this, "Cannot Delete", e.getMessage());
        }
        crudTablePanel.refresh();
    }
}
