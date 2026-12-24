package at.or.vogt.oe1downloader.download;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link RecordVO}.
 */
class RecordVOTest {

    private static RecordVO record(final Path targetDir) {
        return new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch", "<p>subtitle</p>",
                LocalDateTime.of(2017, 4, 29, 8, 15), "41", "matrix", "http://oe1.orf.at/pasticcio", targetDir);
    }

    @Test
    void testFilenameComputedAtConstruction() {
        final RecordVO record = record(null);
        Assertions.assertEquals("41_matrix_29.04.2017.mp3", record.getFilename());
        Assertions.assertEquals(Path.of("41_matrix_29.04.2017.mp3"), record.getTargetFile());
        Assertions.assertEquals("41_matrix_29.04.2017.mp3", record.getTargetFilename());
    }

    @Test
    void testTargetFileInTargetDir() {
        final RecordVO record = record(Path.of("./mp3s"));
        Assertions.assertEquals(Path.of("./mp3s/41_matrix_29.04.2017.mp3"), record.getTargetFile());
    }

    @Test
    void testWithTargetDirReturnsNewRecord() {
        final RecordVO original = record(null);
        final RecordVO targeted = original.withTargetDir(Path.of("./downloads"));
        Assertions.assertNotSame(original, targeted);
        Assertions.assertEquals(Path.of("./downloads/41_matrix_29.04.2017.mp3"), targeted.getTargetFile());
        Assertions.assertEquals(Path.of("41_matrix_29.04.2017.mp3"), original.getTargetFile());
        Assertions.assertEquals(original.getFilename(), targeted.getFilename());
        Assertions.assertEquals(original.getHref(), targeted.getHref());
    }

    @Test
    void testCheckTargetFileExists() throws Exception {
        final Path targetDir = Files.createTempDirectory("oe1downloader-test");
        final RecordVO record = record(targetDir);
        Assertions.assertFalse(record.checkTargetFileExists());
        Files.writeString(record.getTargetFile(), "mp3");
        Assertions.assertTrue(record.checkTargetFileExists());
        Files.delete(record.getTargetFile());
        Files.delete(targetDir);
    }

    @Test
    void testGetters() {
        final RecordVO record = record(null);
        Assertions.assertEquals("20170429", record.getDay());
        Assertions.assertEquals("Pasticcio", record.getProgramTitle());
        Assertions.assertEquals("Mit den Händen kann ich es auch", record.getTitle());
        Assertions.assertEquals("<p>subtitle</p>", record.getSubtitle());
        Assertions.assertEquals(LocalDateTime.of(2017, 4, 29, 8, 15), record.getScheduledStart());
        Assertions.assertEquals("http://oe1.orf.at/pasticcio", record.getHref());
        Assertions.assertEquals("41", record.getIndex());
        Assertions.assertNotNull(record.toString());
    }

    @Test
    void testNullScheduledStartRejected() {
        Assertions.assertThrows(NullPointerException.class, () -> new RecordVO("20170429", "Pasticcio", "title",
                null, null, "41", "matrix", "http://oe1.orf.at/pasticcio"));
    }

    @Test
    void testNullIndexRejected() {
        Assertions.assertThrows(NullPointerException.class, () -> new RecordVO("20170429", "Pasticcio", "title",
                null, LocalDateTime.of(2017, 4, 29, 8, 15), null, "matrix", "http://oe1.orf.at/pasticcio"));
    }

    @Test
    void testNullPostfixRejected() {
        Assertions.assertThrows(NullPointerException.class, () -> new RecordVO("20170429", "Pasticcio", "title",
                null, LocalDateTime.of(2017, 4, 29, 8, 15), "41", null, "http://oe1.orf.at/pasticcio"));
    }

    @Test
    void testWithTargetDirNullRejected() {
        Assertions.assertThrows(NullPointerException.class, () -> record(null).withTargetDir(null));
    }

}
