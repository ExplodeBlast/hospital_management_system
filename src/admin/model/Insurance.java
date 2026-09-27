package admin.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

public class Insurance {
    private static final String MEDICINE_ID_DELIMITER = ";";

    private String insuranceId;
    private String name;
    private double coverage;
    private List<String> medicineIds;

    public Insurance(String insuranceId, String name, double coverage) {
        this(insuranceId, name, coverage, new ArrayList<>());
    }

    public Insurance(String insuranceId, String name, double coverage, List<String> medicineIds) {
        this.insuranceId = insuranceId;
        this.name = name;
        this.coverage = coverage;
        setMedicineIds(medicineIds);
    }

    public String getInsuranceId() {
        return insuranceId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getCoverage() {
        return coverage;
    }

    public void setCoverage(double coverage) {
        this.coverage = coverage;
    }

    public List<String> getMedicineIds() {
        return medicineIds;
    }

    public void setMedicineIds(List<String> medicineIds) {
        this.medicineIds = medicineIds == null ? new ArrayList<>() : new ArrayList<>(medicineIds);
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,     // insuranceId
        ColumnType.TEXT,     // name
        ColumnType.NUMBER,   // coverage
        ColumnType.ANY       // medicineIds
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    public static Insurance fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        List<String> medicineIds = f[3].isEmpty()
            ? new ArrayList<>()
            : new ArrayList<>(Arrays.asList(f[3].split(MEDICINE_ID_DELIMITER)));
        try {
            return new Insurance(f[0], f[1], Double.parseDouble(f[2]), medicineIds);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String toLine(){
        return FileManager.joinLine(insuranceId, name, String.valueOf(coverage),
                String.join(MEDICINE_ID_DELIMITER, medicineIds));
    }
}
