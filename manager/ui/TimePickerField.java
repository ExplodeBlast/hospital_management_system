package manager.ui;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

/**
 * A dropdown of times in 30-minute steps, formatted "HH:mm".
 * Since only valid times can ever be selected, DoctorShiftService never
 * has to reject a malformed time coming from this field.
 */
public class TimePickerField extends JComboBox<String> {

    public TimePickerField() {
        super(generateTimeSlots());
        setEditable(false);
    }

    /** Returns the selected time as "HH:mm". */
    public String getTimeString() {
        return (String) getSelectedItem();
    }

    /** Selects a given "HH:mm" value. Falls back to the first slot if not found. */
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