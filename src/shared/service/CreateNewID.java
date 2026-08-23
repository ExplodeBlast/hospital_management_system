package shared.service;

import common.utils.FileManager;

/**
 * Generates the next ID for a data file.
 */
public class CreateNewID {

    private CreateNewID() {
        throw new AssertionError("no instances");
    }

    /**
     * The column a generated ID lives in.
     *
     * Every model whose file has a generated ID declares that ID as the first
     * entry of its COLUMNS array, so this is 0 for every file newID is used on.
     * The four files whose first column is not an ID — feedback.txt,
     * doctor_shifts.txt, consultation_rates.txt and activity_log.txt — have no
     * generated ID and never reach this class.
     *
     * If a model ever moves its ID out of column 0, this constant is the one
     * place to change, and that model's COLUMNS array is where you would see it.
     */
    private static final int ID_COLUMN = 0;

    /**
     * Builds the next unused ID by finding the highest one already in the file
     * and adding one. Blank, malformed and unparseable rows are skipped rather
     * than treated as errors.
     * @param filePath The file to scan.
     * @param prefix The letter the IDs start with, such as "U".
     * @return The next ID, such as "U004".
     */
    public static String newID(String filePath, String prefix) {
        int maxId = 0;

        for (String line : FileManager.readLines(filePath)) {
            String[] fields = line.split("\\|", -1); // -1 keeps trailing empty columns, as splitLine does
            if (fields.length <= ID_COLUMN) {
                continue; // skip blank/malformed line instead of crashing
            }

            String id = fields[ID_COLUMN];
            if (!id.startsWith(prefix)) {
                continue; // not one of ours, ignore
            }

            try {
                int num = Integer.parseInt(id.substring(prefix.length()));
                maxId = Math.max(maxId, num);
            } catch (NumberFormatException e) {
                continue; // corrupted ID, skip it rather than blow up
            }
        }

        return prefix + String.format("%03d", maxId + 1);
    }
}
