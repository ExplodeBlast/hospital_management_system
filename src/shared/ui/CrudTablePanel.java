package shared.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * Reusable list screen: a toolbar (Add/Edit/Delete) above a read-only table.
 * The caller supplies the columns, how to load rows, and what to do on
 * Add/Edit/Delete. The table's first column must be the row's unique ID,
 * since Edit/Delete read it from there to identify the selected row(s).
 */
public class CrudTablePanel extends JPanel {
    private final DefaultTableModel model;
    private final JTable table;
    private final Supplier<List<Object[]>> rowLoader;
    private final Consumer<String[]> onDelete;
    private final JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));

    public CrudTablePanel(String[] columns, Supplier<List<Object[]>> rowLoader,
                           Runnable onAdd, Consumer<String> onEdit, Consumer<String[]> onDelete) {
        this.rowLoader = rowLoader;
        this.onDelete = onDelete;
        this.model = UiHelpers.readOnlyModel(columns);
        this.table = new JTable(model);
        table.setRowHeight(24);

        setLayout(new BorderLayout());

        JButton addButton = new JButton("Add");
        addButton.addActionListener(e -> onAdd.run());
        toolbar.add(addButton);

        JButton editButton = new JButton("Edit");
        editButton.setEnabled(false);
        editButton.addActionListener(e -> onEdit.accept(selectedId()));
        toolbar.add(editButton);

        JButton deleteButton = new JButton("Delete");
        deleteButton.setEnabled(false);
        deleteButton.addActionListener(e -> confirmAndDelete());
        toolbar.add(deleteButton);

        add(toolbar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Enable Edit/Delete only while a row is selected
        table.getSelectionModel().addListSelectionListener(e -> {
            int count = table.getSelectedRows().length;
            deleteButton.setEnabled(count > 0);
            editButton.setEnabled(count == 1);
        });

        refresh();
    }

    /**
     * Adds a toolbar button that, like Edit, acts on the one selected row.
     * @param label The button's text.
     * @param onClick Called with the selected row's ID.
     */
    public void addRowButton(String label, Consumer<String> onClick) {
        JButton button = new JButton(label);
        button.setEnabled(false);
        button.addActionListener(e -> onClick.accept(selectedId()));
        table.getSelectionModel().addListSelectionListener(e -> button.setEnabled(table.getSelectedRows().length == 1));
        toolbar.add(button);
    }

    private String selectedId() {
        return (String) model.getValueAt(table.getSelectedRow(), 0);
    }

    private void confirmAndDelete() {
        int[] selectedRows = table.getSelectedRows();
        if (selectedRows.length == 0) {
            UiHelpers.error(this, "Invalid Selection", "No row selected for deletion.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to delete the selected item(s)?",
            "Confirm Deletion",
            JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        String[] ids = new String[selectedRows.length];
        for (int i = 0; i < selectedRows.length; i++) {
            ids[i] = (String) model.getValueAt(selectedRows[i], 0);
        }
        onDelete.accept(ids);
    }

    /** Clears and re-fills the table from the row loader. Call after add/update/delete. */
    public void refresh() {
        model.setRowCount(0);
        for (Object[] row : rowLoader.get()) {
            model.addRow(row);
        }
    }
}
