package shared.service;

import java.nio.file.Files;
import java.nio.file.Path;

import common.constants.FileConstants;
import common.utils.FileManager;
import shared.validation.ColumnType;
import shared.validation.ColumnValidator;

/**
 * Generates the next ID for a data file.
 */
public class CreateNewID {

    private CreateNewID() {
        throw new AssertionError("no instances");
    }

    private static final int ID_COLUMN = 0;

    private static final String COUNTERS_FILE = FileConstants.ID_COUNTERS_FILE;

    private static final String ID_NUMBER_REGEX = "\\d{1,9}";

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,     // filePath
        ColumnType.TEXT,     // prefix
        ColumnType.NUMBER    // last number handed out
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Builds the next unused ID by finding the highest one already in the file
     * or handed out before, and adding one. Blank, malformed and unparseable
     * rows are skipped rather than treated as errors.
     * @param filePath The file to scan.
     * @param prefix The letter the IDs start with, such as "U".
     * @return The next ID, such as "U004".
     */
    public static String newID(String filePath, String prefix) {
        synchronized (FileManager.getFileLock(COUNTERS_FILE)) {
            String counterLine = null;
            long lastIssued = 0;
            for (String line : FileManager.readLines(COUNTERS_FILE)) {
                String[] f = FileManager.splitLine(line, COLUMNS.length);
                if (f == null || !f[0].equals(filePath) || !f[1].equals(prefix)) continue;
                counterLine = line;
                lastIssued = Math.max(0, parseNumber(f[2]));
                break;
            }

            // no data file means a fresh data set, so the old counter no longer applies
            if (!Files.exists(Path.of(filePath))) {
                lastIssued = 0;
            }

            long next = Math.max(highestInFile(filePath, prefix), lastIssued) + 1;

            String newLine = FileManager.joinLine(filePath, prefix, String.valueOf(next));
            if (counterLine == null) {
                FileManager.addLine(COUNTERS_FILE, newLine);
            } else {
                FileManager.editLine(COUNTERS_FILE, counterLine, newLine);
            }
            return prefix + String.format("%03d", next);
        }
    }

    private static long highestInFile(String filePath, String prefix) {
        long highest = 0;
        for (String line : FileManager.readLines(filePath)) {
            String id = line.split("\\|", -1)[ID_COLUMN];
            if (!id.startsWith(prefix)) continue;
            highest = Math.max(highest, parseNumber(id.substring(prefix.length())));
        }
        return highest;
    }

    private static long parseNumber(String text) {
        if (!text.matches(ID_NUMBER_REGEX)) return -1;
        return Long.parseLong(text);
    }
}
