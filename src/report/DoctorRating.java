package report;

/**
 * One row of the doctor ratings report: how a doctor has been rated by patients.
 */
public class DoctorRating {

    private final String doctorId;
    private final String doctorName;
    private final int ratingCount;
    private final double averageRating;

    public DoctorRating(String doctorId, String doctorName, int ratingCount, double averageRating) {
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.ratingCount = ratingCount;
        this.averageRating = averageRating;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public int getRatingCount() {
        return ratingCount;
    }

    /** 0.0 when the doctor has not been rated yet. */
    public double getAverageRating() {
        return averageRating;
    }
}
