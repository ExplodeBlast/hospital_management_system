package manager.ui;

import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

// Lets the user choose a time in 30-minute steps.
public class TimePickerField extends JComboBox<String> {

    public TimePickerField() {
        super(generateTimeSlots());
        setEditable(false);
    }

    // Times are stored as HH:mm strings.
    public String getTimeString() {
        return (String) getSelectedItem();
    }

    // Used when putting an existing shift into the form.
    public void setTimeString(String time) {
        setSelectedItem(time);
        if (!time.equals(getSelectedItem())) {
            setSelectedIndex(0);
        }
    }

    private static String[] generateTimeSlots() {
        List<String> slots = new ArrayList<>();
        for (int hour = 0; hour < 24; hour++) {
            for (int minute = 0; minute < 60; minute += 30) {
                slots.add(String.format("%02d:%02d", hour, minute));
            }
        }
        return slots.toArray(new String[0]);
    }
}