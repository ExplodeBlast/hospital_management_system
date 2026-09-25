package shared.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import common.constants.FileConstants;
import common.utils.FileManager;

class CreateNewIDFunctionalTest {

    private static final String WARDS = FileConstants.WARDS_FILE;

    @BeforeEach
    void resetFiles() throws IOException {
        Files.createDirectories(Path.of(WARDS).getParent());
        Files.deleteIfExists(Path.of(WARDS));
        Files.deleteIfExists(Path.of(FileConstants.ID_COUNTERS_FILE));
    }

    @Test
    void aFreshFileStartsAtOne() {
        assertEquals("W001", CreateNewID.newID(WARDS, "W"));
    }

    @Test
    void deletingTheNewestRowDoesNotFreeItsIdAgain() {
        FileManager.addLine(WARDS, "W001|Ward A|10|0");
        FileManager.addLine(WARDS, "W002|Ward B|10|0");
        String third = CreateNewID.newID(WARDS, "W");
        FileManager.addLine(WARDS, third + "|Ward C|10|0");
        assertEquals("W003", third);

        FileManager.deleteLine(WARDS, "W003|Ward C|10|0");

        assertEquals("W004", CreateNewID.newID(WARDS, "W"), "W003 was handed out once and must never come back");
    }

    @Test
    void anIdThatWasHandedOutButNeverSavedIsStillNotReused() {
        FileManager.addLine(WARDS, "W001|Ward A|10|0");

        assertEquals("W002", CreateNewID.newID(WARDS, "W"));
        assertEquals("W003", CreateNewID.newID(WARDS, "W"));
    }

    @Test
    void aHugeOrUnreadableIdDoesNotStopNewIds() {
        FileManager.addLine(WARDS, "W001|Ward A|10|0");
        FileManager.addLine(WARDS, "W99999999999|Typed By Hand|10|0");
        FileManager.addLine(WARDS, "Wabc|Broken|10|0");
        FileManager.addLine(WARDS, "W-5|Negative|10|0");

        assertEquals("W002", CreateNewID.newID(WARDS, "W"));
    }

    @Test
    void aCorruptCounterRowIsIgnored() {
        FileManager.addLine(WARDS, "W004|Ward D|10|0");
        FileManager.addLine(FileConstants.ID_COUNTERS_FILE, WARDS + "|W|not-a-number");

        assertEquals("W005", CreateNewID.newID(WARDS, "W"));
        assertEquals("W006", CreateNewID.newID(WARDS, "W"));
    }

    @Test
    void eachPrefixInTheSameFileHasItsOwnCounter() throws IOException {
        String facilities = FileConstants.FACILITIES_FILE;
        Files.deleteIfExists(Path.of(facilities));
        FileManager.addLine(facilities, "CR001|CONSULTATION_ROOM|Room 1|AVAILABLE");

        assertEquals("CR002", CreateNewID.newID(facilities, "CR"));
        assertEquals("L001", CreateNewID.newID(facilities, "L"));
    }
}
