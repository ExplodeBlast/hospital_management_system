package admin.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

public class Medicine {
    private String medicineId;
    private String name;
    private double price;

    public Medicine(String medicineId, String name, double price) {
        this.medicineId = medicineId;
        this.name = name;
        this.price = price;
    }

    public String getMedicineId() {
        return medicineId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,     // medicineId
        ColumnType.TEXT,     // name
        ColumnType.NUMBER    // price
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    public static Medicine fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        try {
            return new Medicine(f[0], f[1], Double.parseDouble(f[2]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String toLine() {
        return FileManager.joinLine(medicineId, name, String.valueOf(price));
    }
}
