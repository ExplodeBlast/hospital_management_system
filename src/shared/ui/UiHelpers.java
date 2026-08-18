package shared.ui;

import java.awt.Component;
import javax.swing.table.DefaultTableModel;
import javax.swing.JOptionPane;

public class UiHelpers {

    private UiHelpers() {
        throw new AssertionError("no instances");
    }

    public static void error(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.ERROR_MESSAGE);
    }

    public static DefaultTableModel readOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
    }
}
