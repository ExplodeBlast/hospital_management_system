package shared.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

public final class Forms {
    private static final int LABEL_WIDTH = 200;

    private Forms() {}

    public static JPanel row(String label, JComponent field) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        JLabel text = new JLabel(label);
        text.setPreferredSize(new Dimension(LABEL_WIDTH, text.getPreferredSize().height));
        row.add(text, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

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
