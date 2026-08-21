package common.utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reads and writes the pipe-delimited data files.
 * Every operation locks on the file it touches, so two parts of the app cannot
 * write the same file at once.
 */
public class FileManager {

    private FileManager() {
        throw new AssertionError("no instances");
    }

    private static final Map<String, Object> fileLocks = new ConcurrentHashMap<>();

    /**
     * Returns the lock object for a file, creating it on first use.
     * Every read and write to the same path synchronizes on this object.
     * @param filePath The file to get the lock for.
     * @return The lock object for that file.
     */
    public static Object getFileLock(String filePath) {
        return fileLocks.computeIfAbsent(filePath, k -> new Object());
    }

    /**
     * Replaces the first line that exactly matches oldLine.
     * Writes to a temporary file and moves it into place, so the file is never
     * left half-written if the program stops mid-save.
     * @param filePath The file to edit.
     * @param oldLine The line to replace.
     * @param newLine The line to put in its place.
     * @return true if the line was found and replaced; false if it was not found.
     * @throws FileOperationException if the file cannot be written.
     */
    public static boolean editLine(String filePath, String oldLine, String newLine) {
        synchronized (getFileLock(filePath)) {
            List<String> lines = new ArrayList<>(readLines(filePath));

            int index = lines.indexOf(oldLine);
            if (index == -1) return false;
            lines.set(index, newLine);

            Path target = Path.of(filePath).toAbsolutePath();
            Path tempFile = null;
            try {
                tempFile = Files.createTempFile(target.getParent(), "hms_", ".tmp");
                Files.write(tempFile, lines);
                Files.move(tempFile, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                if (tempFile != null) {
                    try {
                        Files.deleteIfExists(tempFile);
                    } catch (IOException ex) {
                        throw new FileOperationException("Failed to clean up temporary file: " + tempFile, ex);
                    }
                }
                throw new FileOperationException("Failed to write: " + filePath, e);
            }
            return true;
        }
    }

    /**
     * Reads every line of a file.
     * @param filePath The file to read.
     * @return The lines in the file, or an empty list if the file does not exist.
     * @throws FileOperationException if the file exists but cannot be read.
     */
    public static List<String> readLines(String filePath) {
        synchronized (getFileLock(filePath)) {
            try {
                return Files.readAllLines(Path.of(filePath));
            } catch (NoSuchFileException e) {
                return new ArrayList<>();
            } catch (IOException e) {
                throw new FileOperationException("Failed to read file: " + filePath, e);
            }
        }
    }

    /**
     * Finds the first row whose value in searchColumnIndex equals columnField,
     * and returns that row's value at returnColumnIndex.
     * @param filePath The file to read from.
     * @param columnField The value to search for.
     * @param searchColumnIndex The index of the column to search.
     * @param returnColumnIndex The index of the column to return.
     * @return The column value if found, or null if not found.
     * @throws FileOperationException if the file exists but cannot be read.
     */
    public static String getLine(String filePath, String columnField, int searchColumnIndex, int returnColumnIndex) {
        synchronized (getFileLock(filePath)) {
            try {
                List<String> lines = Files.readAllLines(Path.of(filePath));
                for (String line : lines) {
                    String[] columns = line.split("\\|", -1);
                    if (searchColumnIndex < columns.length && decode(columns[searchColumnIndex]).equals(columnField)) {
                        return returnColumnIndex < columns.length ? decode(columns[returnColumnIndex]) : null;
                    }
                }
                return null;
            } catch (NoSuchFileException e) {
                return null;
            } catch (IOException e) {
                throw new FileOperationException("Failed to read file: " + filePath, e);
            }
        }
    }

    /**
     * Adds a line to the end of a file.
     * @param filePath The file to add to.
     * @param newLine The line to add.
     * @return true if the line was saved; false if the write failed.
     */
    public static boolean addLine (String filePath, String newLine){
        synchronized (getFileLock(filePath)) {
            List<String> lines = readLines(filePath);

            lines.add(newLine);

            try {
                Files.write(Path.of(filePath), lines);
            } catch (IOException e) {
                return false;
            }
            return true;
        }
    }

    /**
     * Removes the first line that exactly matches lineToDelete.
     * @param filePath The file to delete from.
     * @param lineToDelete The line to remove.
     * @return true if the line was removed; false if it was not found or the write failed.
     */
    public static boolean deleteLine (String filePath, String lineToDelete){
        synchronized (getFileLock(filePath)) {
            List<String> lines = readLines(filePath);

            if (!lines.remove(lineToDelete)) return false;

            try {
                Files.write(Path.of(filePath), lines);
            } catch (IOException e) {
                return false;
            }
            return true;
        }
    }

    /**
     * Splits a line into columns based on the '|' delimiter and checks if the number of columns matches the expected count.
     * Each column is decoded, undoing what {@link #joinLine} escaped.
     * @param line The line to be split.
     * @param expectedColumns The expected number of columns.
     * @return An array of columns if the count matches; otherwise, null.
     */
    public static String[] splitLine (String line, int expectedColumns){
        String[] column = line.split("\\|", - 1);

        if (column.length != expectedColumns){
            return null;
        }

        for (int i = 0; i < column.length; i++) {
            column[i] = decode(column[i]);
        }
        return column;
    }

    /**
     * Joins values into one line, escaping anything that would break the format.
     * Every model's toLine uses this instead of joining on '|' itself, so a
     * value may safely contain '|' or a line break.
     * @param values The column values, in column order.
     * @return The line to write, with the values separated by '|'.
     */
    public static String joinLine(String... values) {
        StringBuilder line = new StringBuilder();

        for (int i = 0; i < values.length; i++) {
            if (i > 0) line.append('|');
            line.append(encode(values[i]));
        }
        return line.toString();
    }

    /**
     * Replaces the characters that would break a line with percent codes.
     * '%' is escaped first so the codes added afterwards are not escaped again.
     * @param value The value to escape.
     * @return The escaped value, or an empty string if the value was null.
     */
    private static String encode(String value) {
        if (value == null) return "";

        return value.replace("%", "%25")
                    .replace("|", "%7C")
                    .replace("\r", "%0D")
                    .replace("\n", "%0A");
    }

    /**
     * Turns the percent codes from {@link #encode} back into their characters.
     * '%' is restored last, the reverse of the order it was escaped in.
     * @param value The value to unescape.
     * @return The original value.
     */
    private static String decode(String value) {
        return value.replace("%0A", "\n")
                    .replace("%0D", "\r")
                    .replace("%7C", "|")
                    .replace("%25", "%");
    }
}
