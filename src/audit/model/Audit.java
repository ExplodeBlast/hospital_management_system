package audit.model;

import common.utils.FileManager;
import shared.validation.ColumnType;
import shared.validation.ColumnValidator;

/**
 * One entry in the activity log, as stored in activity_log.txt.
 */
public class Audit {
    private String Log_Timestamp;
    private String Log_User_ID;
    private String Log_Username;
    private String Log_User_Role;
    private String Log_Action;

    /**
     * Creates an audit log entry.
     * @param log_Timestamp When the action happened.
     * @param log_User_ID The user who did it.
     * @param log_Username That user's username.
     * @param log_User_Role That user's role.
     * @param log_Action What they did.
     */
    public Audit(String log_Timestamp, String log_User_ID, String log_Username, String log_User_Role, String log_Action) {
        this.Log_Timestamp = log_Timestamp;
        this.Log_User_ID = log_User_ID;
        this.Log_Username = log_Username;
        this.Log_User_Role = log_User_Role;
        this.Log_Action = log_Action;
    }

    public String getLog_Timestamp() {
        return Log_Timestamp;
    }

    public String getLog_User_ID() {
        return Log_User_ID;
    }

    public String getLog_Username() {
        return Log_Username;
    }

    public String getLog_User_Role() {
        return Log_User_Role;
    }

    public String getLog_Action() {
        return Log_Action;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TIMESTAMP,   // Log_Timestamp
        ColumnType.TEXT,        // Log_User_ID
        ColumnType.TEXT,        // Log_Username
        ColumnType.TEXT,        // Log_User_Role
        ColumnType.TEXT         // Log_Action
        };

    /**
     * Returns the column validators for the Audit class.
     * @return An array of ColumnValidator objects representing the columns of the Audit class.
     */
    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates an Audit object from a line of text.
     * The expected format is:
     * timestamp|userId|username|userRole|action
     * @param line The line of text representing the audit log entry.
     * @return An Audit object constructed from the provided line.
     */
    public static Audit fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;
        return new Audit(
            f[0], 
            f[1], 
            f[2], 
            f[3], 
            f[4]
        );
    }

    /**
     * Converts the Audit object into a line of text suitable for saving to a file.
     * The format is:
     * timestamp|userId|username|userRole|action
     * @return the line of text representing the audit log entry
     */
    public String toLine() {
        return FileManager.joinLine(Log_Timestamp, Log_User_ID, Log_Username, Log_User_Role, Log_Action);
    }
}
