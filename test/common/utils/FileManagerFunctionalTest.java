package common.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Functional tests: drive the real FileManager against a scratch data file the
 * way every repository does. No mocks - runs against a scratch file under
 * test-sandbox/data/.
 */
class FileManagerFunctionalTest {

    private static final String SCRATCH_FILE = "data/test_file_manager_scratch.txt";
    private static final Path SCRATCH_PATH = Path.of(SCRATCH_FILE);

    @BeforeEach
    void resetScratchFile() throws IOException {
        Files.deleteIfExists(SCRATCH_PATH);
    }

    @Test
    void readLinesOnAMissingFileReturnsAnEmptyListInsteadOfThrowing() {
        assertTrue(FileManager.readLines(SCRATCH_FILE).isEmpty());
    }

    @Test
    void aLineAddedCanBeReadBackAfterwards() {
        FileManager.addLine(SCRATCH_FILE, "D001|150.0");
        FileManager.addLine(SCRATCH_FILE, "D002|200.0");

        assertEquals(List.of("D001|150.0", "D002|200.0"), FileManager.readLines(SCRATCH_FILE));
    }

    @Test
    void joinLineEscapesSeparatorsSoSplitLineRecoversTheOriginalValues() {
        String line = FileManager.joinLine("Jane|Doe", "note\nwith\r\nbreaks", "100%");

        String[] recovered = FileManager.splitLine(line, 3);

        assertEquals("Jane|Doe", recovered[0]);
        assertEquals("note\nwith\r\nbreaks", recovered[1]);
        assertEquals("100%", recovered[2]);
    }

    @Test
    void splitLineReturnsNullWhenTheColumnCountDoesNotMatch() {
        assertNull(FileManager.splitLine("D001|150.0", 3));
    }

    @Test
    void editLineReplacesOnlyTheMatchingLine() {
        FileManager.addLine(SCRATCH_FILE, "D001|150.0");
        FileManager.addLine(SCRATCH_FILE, "D002|200.0");

        boolean edited = FileManager.editLine(SCRATCH_FILE, "D001|150.0", "D001|175.0");

        assertTrue(edited);
        assertEquals(List.of("D001|175.0", "D002|200.0"), FileManager.readLines(SCRATCH_FILE));
    }

    @Test
    void editLineReturnsFalseWhenTheOldLineIsNotFound() {
        FileManager.addLine(SCRATCH_FILE, "D001|150.0");

        boolean edited = FileManager.editLine(SCRATCH_FILE, "D999|0.0", "D999|1.0");

        assertFalse(edited);
        assertEquals(List.of("D001|150.0"), FileManager.readLines(SCRATCH_FILE));
    }

    @Test
    void deleteLineRemovesOnlyTheMatchingLine() {
        FileManager.addLine(SCRATCH_FILE, "D001|150.0");
        FileManager.addLine(SCRATCH_FILE, "D002|200.0");

        boolean deleted = FileManager.deleteLine(SCRATCH_FILE, "D001|150.0");

        assertTrue(deleted);
        assertEquals(List.of("D002|200.0"), FileManager.readLines(SCRATCH_FILE));
    }

    @Test
    void deleteLineReturnsFalseWhenTheLineIsNotFound() {
        FileManager.addLine(SCRATCH_FILE, "D001|150.0");

        boolean deleted = FileManager.deleteLine(SCRATCH_FILE, "D999|0.0");

        assertFalse(deleted);
        assertEquals(List.of("D001|150.0"), FileManager.readLines(SCRATCH_FILE));
    }

    @Test
    void getLineFindsTheRowByItsKeyColumnAndReturnsARequestedColumn() {
        FileManager.addLine(SCRATCH_FILE, "D001|150.0");
        FileManager.addLine(SCRATCH_FILE, "D002|200.0");

        String rate = FileManager.getLine(SCRATCH_FILE, "D002", 0, 1);

        assertEquals("200.0", rate, "Searching column 0 for the doctor ID should return that row's rate from column 1");
    }

    @Test
    void getLineCanSearchAndReturnAnyColumnCombinationNotJustColumnZero() {
        FileManager.addLine(SCRATCH_FILE, "D001|150.0");
        FileManager.addLine(SCRATCH_FILE, "D002|200.0");

        String doctorId = FileManager.getLine(SCRATCH_FILE, "200.0", 1, 0);

        assertEquals("D002", doctorId, "getLine must not assume the key is always column 0");
    }

    @Test
    void getLineReturnsNullWhenTheKeyIsNotInAnyRow() {
        FileManager.addLine(SCRATCH_FILE, "D001|150.0");

        assertNull(FileManager.getLine(SCRATCH_FILE, "D999", 0, 1));
    }

    @Test
    void getLineReturnsNullWhenTheFileDoesNotExist() {
        assertNull(FileManager.getLine(SCRATCH_FILE, "D001", 0, 1));
    }

    @Test
    void getLineDecodesValuesThatWereEscapedByJoinLine() {
        FileManager.addLine(SCRATCH_FILE, FileManager.joinLine("D001", "Note | with a pipe"));

        String note = FileManager.getLine(SCRATCH_FILE, "D001", 0, 1);

        assertEquals("Note | with a pipe", note);
    }
}
