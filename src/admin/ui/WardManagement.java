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
import admin.repository.WardsRepository;
import common.constants.FileConstants;
import shared.service.CreateNewID;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;

public class WardManagement extends JPanel {
    private final WardsRepository wardsRepository = new WardsRepository();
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
        for (Ward ward : wardsRepository.findAll()) {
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

            String name = nameField.getText().trim();
            String capacityText = capacityField.getText().trim();
            String occupancyText = occupancyField.getText().trim();

            if (name.isEmpty() || capacityText.isEmpty() || occupancyText.isEmpty()) {
                UiHelpers.error(this, "Invalid Input", "All fields must be filled.");
                continue;
            }

            int capacity;
            int occupancy;
            try {
                capacity = Integer.parseInt(capacityText);
                occupancy = Integer.parseInt(occupancyText);
            } catch (NumberFormatException e) {
                UiHelpers.error(this, "Invalid Number", "Capacity and occupancy must be whole numbers.");
                continue;
            }

            if (capacity < 0 || occupancy < 0) {
                UiHelpers.error(this, "Invalid Number", "Capacity and occupancy cannot be negative.");
                continue;
            }

            if (occupancy > capacity) {
                UiHelpers.error(this, "Invalid Input", "Occupancy cannot exceed capacity.");
                continue;
            }

            synchronized (this) {
                String newId = CreateNewID.newID(FileConstants.WARDS_FILE, "W");
                Ward ward = new Ward(newId, name, capacity, occupancy);
                if (!wardsRepository.addWard(ward)) {
                    UiHelpers.error(this, "Add Failed", "Failed to add ward: " + newId);
                    continue;
                }
                JOptionPane.showMessageDialog(this, "Ward added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                crudTablePanel.refresh();
                break;
            }
        }
    }

    private void editWard(String wardId) {
        Ward wardToEdit = wardsRepository.findById(wardId);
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

            String name = nameField.getText().trim();
            String capacityText = capacityField.getText().trim();
            String occupancyText = occupancyField.getText().trim();

            if (name.isEmpty() || capacityText.isEmpty() || occupancyText.isEmpty()) {
                UiHelpers.error(this, "Invalid Input", "All fields must be filled.");
                continue;
            }

            int capacity;
            int occupancy;
            try {
                capacity = Integer.parseInt(capacityText);
                occupancy = Integer.parseInt(occupancyText);
            } catch (NumberFormatException e) {
                UiHelpers.error(this, "Invalid Number", "Capacity and occupancy must be whole numbers.");
                continue;
            }

            if (capacity < 0 || occupancy < 0) {
                UiHelpers.error(this, "Invalid Number", "Capacity and occupancy cannot be negative.");
                continue;
            }

            if (occupancy > capacity) {
                UiHelpers.error(this, "Invalid Input", "Occupancy cannot exceed capacity.");
                continue;
            }

            if (name.equals(wardToEdit.getName()) && capacity == wardToEdit.getCapacity() && occupancy == wardToEdit.getOccupancy()) {
                UiHelpers.error(this, "No Changes", "No changes were made to the ward.");
                continue;
            }

            wardToEdit.setName(name);
            wardToEdit.setCapacity(capacity);
            wardToEdit.setOccupancy(occupancy);

            if (!wardsRepository.updateWard(wardToEdit)) {
                UiHelpers.error(this, "Update Failed", "Failed to update ward: " + wardId);
                crudTablePanel.refresh();
                return;
            }
            JOptionPane.showMessageDialog(this, "Ward updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void deleteWards(String[] wardIds) {
        for (String id : wardIds) {
            if (!wardsRepository.deleteWard(id)) {
                UiHelpers.error(this, "Delete Failed", "Failed to delete ward: " + id);
                crudTablePanel.refresh(); // earlier ones are already gone - do not leave them on screen
                return;
            }
        }
        crudTablePanel.refresh();
    }
}
