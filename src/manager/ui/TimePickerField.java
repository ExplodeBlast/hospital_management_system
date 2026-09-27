package manager.ui;

import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public class TimePickerField extends JComboBox<String> {

    public TimePickerField() {
        super(generateTimeSlots());
        setEditable(false);
    }

    public String getTimeString() {
        return (String) getSelectedItem();
    }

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