package shared.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Small helpers for building input forms that keep their natural height.
 * A GridLayout form dropped into BorderLayout.CENTER stretches every row to
 * fill the window, which makes a text field 100 pixels tall; these rows stay
 * at the field's own preferred height instead.
 */
public final class Forms {
    private static final int LABEL_WIDTH = 200;

    private Forms() {}

    /** One form row: a fixed-width label on the left, the field filling the rest. */
    public static JPanel row(String label, JComponent field) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        JLabel text = new JLabel(label);
        text.setPreferredSize(new Dimension(LABEL_WIDTH, text.getPreferredSize().height));
        row.add(text, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    /** Stacks components top to bottom with a small gap, never stretching them vertically. */
    public static JPanel stack(JComponent... parts) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        for (JComponent part : parts) {
            part.setAlignmentX(JComponent.LEFT_ALIGNMENT);
            part.setMaximumSize(new Dimension(Integer.MAX_VALUE, part.getPreferredSize().height));
            panel.add(part);
            panel.add(Box.createVerticalStrut(8));
        }
        return panel;
    }
}
