package manager.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

/**
 * A JTextField that pops up a click-to-pick calendar instead of free text entry.
 * Always stores/returns dates as "yyyy-MM-dd", matching DoctorShiftService.
 */
public class DatePickerField extends JTextField {

    private static final SimpleDateFormat DISPLAY_FORMAT = new SimpleDateFormat("yyyy-MM-dd");
    private static final SimpleDateFormat MONTH_HEADER_FORMAT = new SimpleDateFormat("MMMM yyyy");

    private final Calendar calendar = Calendar.getInstance();
    private final JPopupMenu popup = new JPopupMenu();
    private final JLabel monthLabel = new JLabel("", SwingConstants.CENTER);
    private final JPanel daysGrid = new JPanel(new GridLayout(0, 7, 2, 2));

    public DatePickerField() {
        setEditable(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setDate(new Date());
        buildPopup();

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                refreshGrid();
                popup.show(DatePickerField.this, 0, getHeight());
            }
        });
    }

    /** Returns the picked date as "yyyy-MM-dd". */
    public String getDateString() {
        return getText();
    }

    /** Sets the field to a given date. */
    public void setDate(Date date) {
        calendar.setTime(date);
        setText(DISPLAY_FORMAT.format(date));
    }

    /** Sets the field from a stored "yyyy-MM-dd" string. Falls back to today if unparsable. */
    public void setDateFromString(String dateStr) {
        try {
            setDate(DISPLAY_FORMAT.parse(dateStr));
        } catch (Exception e) {
            setDate(new Date());
        }
    }

    // ---------- Popup calendar ----------

    private void buildPopup() {
        monthLabel.setFont(monthLabel.getFont().deriveFont(Font.BOLD));
        JButton prevButton = new JButton("<");
        JButton nextButton = new JButton(">");

        prevButton.addActionListener(e -> {
            calendar.add(Calendar.MONTH, -1);
            refreshGrid();
        });
        nextButton.addActionListener(e -> {
            calendar.add(Calendar.MONTH, 1);
            refreshGrid();
        });

        JPanel header = new JPanel(new BorderLayout());
        header.add(prevButton, BorderLayout.WEST);
        header.add(monthLabel, BorderLayout.CENTER);
        header.add(nextButton, BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        content.add(header, BorderLayout.NORTH);
        content.add(daysGrid, BorderLayout.CENTER);
        content.setPreferredSize(new Dimension(220, 190));

        popup.add(content);
    }

    private void refreshGrid() {
        monthLabel.setText(MONTH_HEADER_FORMAT.format(calendar.getTime()));
        daysGrid.removeAll();

        String[] weekdayHeaders = {"Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"};
        for (String header : weekdayHeaders) {
            JLabel headerLabel = new JLabel(header, SwingConstants.CENTER);
            headerLabel.setFont(headerLabel.getFont().deriveFont(Font.BOLD));
            daysGrid.add(headerLabel);
        }

        Calendar firstOfMonth = (Calendar) calendar.clone();
        firstOfMonth.set(Calendar.DAY_OF_MONTH, 1);
        int startWeekday = firstOfMonth.get(Calendar.DAY_OF_WEEK); // 1 = Sunday
        int daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH);

        for (int i = 1; i < startWeekday; i++) {
            daysGrid.add(new JLabel("")); // blank cells before day 1
        }

        for (int day = 1; day <= daysInMonth; day++) {
            JButton dayButton = new JButton(String.valueOf(day));
            dayButton.setMargin(new Insets(2, 2, 2, 2));
            final int selectedDay = day;
            dayButton.addActionListener(e -> {
                calendar.set(Calendar.DAY_OF_MONTH, selectedDay);
                setText(DISPLAY_FORMAT.format(calendar.getTime()));
                popup.setVisible(false);
            });
            daysGrid.add(dayButton);
        }

        daysGrid.revalidate();
        daysGrid.repaint();
    }
}