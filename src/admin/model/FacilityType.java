package admin.model;

public enum FacilityType {
    CONSULTATION_ROOM("Consultation Room", "CR"),
    LAB("Lab", "L"),
    XRAY_ROOM("X-Ray Room", "XR");

    private final String label;
    private final String idPrefix;

    FacilityType(String label, String idPrefix) {
        this.label = label;
        this.idPrefix = idPrefix;
    }

    public String getLabel() {
        return label;
    }

    public String getIdPrefix() {
        return idPrefix;
    }
}
