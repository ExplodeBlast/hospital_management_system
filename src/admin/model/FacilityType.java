package admin.model;

/**
 * The kinds of facility Admin manages. All three are stored in facilities.txt
 * and told apart by this type, so one screen and one repository serve them all.
 */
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

    /** How the type is shown on screen, e.g. "X-Ray Room". */
    public String getLabel() {
        return label;
    }

    /** The prefix new IDs of this type start with, e.g. "XR" for XR001. */
    public String getIdPrefix() {
        return idPrefix;
    }
}
