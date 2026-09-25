package report;

/**
 * One row of the department statistics report.
 */
public class DepartmentStatistic {

    private final String departmentName;
    private final int doctorCount;
    private final int appointmentCount;

    public DepartmentStatistic(String departmentName, int doctorCount, int appointmentCount) {
        this.departmentName = departmentName;
        this.doctorCount = doctorCount;
        this.appointmentCount = appointmentCount;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public int getDoctorCount() {
        return doctorCount;
    }

    /** Non-cancelled appointments with any doctor assigned to the department. */
    public int getAppointmentCount() {
        return appointmentCount;
    }
}
