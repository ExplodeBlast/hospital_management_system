package admin.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import admin.model.Facility;
import admin.model.FacilityType;
import admin.repository.FacilityRepository;
import common.constants.FileConstants;
import shared.service.CreateNewID;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;

/**
 * Add / edit / delete screen for one kind of facility. The Admin dashboard
 * creates it three times - once each for consultation rooms, labs and
 * X-ray rooms - so the type decides which rows it shows and what it saves.
 */
public class FacilityManagement extends JPanel {
    private final FacilityRepository facilityRepository = new FacilityRepository();
    private final FacilityType type;
    private final CrudTablePanel crudTablePanel;

    private final JTextField nameField = new JTextField();
    private final JComboBox<String> statusBox = new JComboBox<>(Facility.STATUSES);

    public FacilityManagement(FacilityType type) {
        this.type = type;
        setLayout(new BorderLayout());

        crudTablePanel = new CrudTablePanel(
            new String[]{"ID", "Name", "Status"},
            this::loadRows,
            this::addFacilityPanel,
            this::editFacility,
            this::deleteFacilities
        );
        add(crudTablePanel, BorderLayout.CENTER);
    }

    private List<Object[]> loadRows() {
        List<Object[]> rows = new ArrayList<>();
        for (Facility facility : facilityRepository.findByType(type)) {
            rows.add(new Object[]{facility.getFacilityId(), facility.getName(), facility.getStatus()});
        }
        return rows;
    }

    private JPanel formPanel() {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.add(new JLabel("Name:"));
        formPanel.add(nameField);
        formPanel.add(new JLabel("Status:"));
        formPanel.add(statusBox);
        return formPanel;
    }

    private void addFacilityPanel() {
        nameField.setText("");
        statusBox.setSelectedIndex(0);
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Add " + type.getLabel(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            String name = nameField.getText().trim();
            String status = (String) statusBox.getSelectedItem();

            if (name.isEmpty()) {
                UiHelpers.error(this, "Invalid Input", "Name must be filled.");
                continue;
            }

            synchronized (this) {
                String newId = CreateNewID.newID(FileConstants.FACILITIES_FILE, type.getIdPrefix());
                Facility facility = new Facility(newId, type, name, status);
                if (!facilityRepository.addFacility(facility)) {
                    UiHelpers.error(this, "Add Failed", "Failed to add " + type.getLabel().toLowerCase() + ": " + newId);
                    continue;
                }
                JOptionPane.showMessageDialog(this, type.getLabel() + " added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                crudTablePanel.refresh();
                break;
            }
        }
    }

    private void editFacility(String facilityId) {
        Facility facilityToEdit = facilityRepository.findById(facilityId);
        // The table is only reloaded on refresh, so the selected row may name a
        // facility that has since been removed from the file.
        if (facilityToEdit == null) {
            UiHelpers.error(this, "Not Found", "That " + type.getLabel().toLowerCase() + " no longer exists.");
            crudTablePanel.refresh();
            return;
        }
        nameField.setText(facilityToEdit.getName());
        statusBox.setSelectedItem(facilityToEdit.getStatus());
        final JPanel formPanel = formPanel();

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Edit " + type.getLabel(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            String name = nameField.getText().trim();
            String status = (String) statusBox.getSelectedItem();

            if (name.isEmpty()) {
                UiHelpers.error(this, "Invalid Input", "Name must be filled.");
                continue;
            }

            if (name.equals(facilityToEdit.getName()) && status.equals(facilityToEdit.getStatus())) {
                UiHelpers.error(this, "No Changes", "No changes were made to the " + type.getLabel().toLowerCase() + ".");
                continue;
            }

            facilityToEdit.setName(name);
            facilityToEdit.setStatus(status);

            if (!facilityRepository.updateFacility(facilityToEdit)) {
                UiHelpers.error(this, "Update Failed", "Failed to update " + type.getLabel().toLowerCase() + ": " + facilityId);
                crudTablePanel.refresh();
                return;
            }
            JOptionPane.showMessageDialog(this, type.getLabel() + " updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void deleteFacilities(String[] facilityIds) {
        for (String id : facilityIds) {
            if (!facilityRepository.deleteFacility(id)) {
                UiHelpers.error(this, "Delete Failed", "Failed to delete " + type.getLabel().toLowerCase() + ": " + id);
                crudTablePanel.refresh(); // earlier ones are already gone - do not leave them on screen
                return;
            }
        }
        crudTablePanel.refresh();
    }
}
