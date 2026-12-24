package at.or.vogt.oe1downloader.cli;

import org.apache.commons.cli.Option;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Test for {@link at.or.vogt.oe1downloader.cli.CliOption}.
 */
class CliOptionTest {

    /** Logger. */
    private final Logger logger = LoggerFactory.getLogger(CliOptionTest.class);

    /**
     * Tests {@link CliOption#getOption()}.
     */
    @Test
    void testOption() {

        final String methodname = "testOption(): ";
        logger.info("{}start", methodname);

        final CliOption dut = CliOption.HELP;

        final Option helpOption = dut.getOption();
        Assertions.assertNotNull(helpOption);
        logger.info("{}helpOption = {}", methodname, helpOption);

        Assertions.assertEquals("h", helpOption.getOpt());
        Assertions.assertFalse(helpOption.hasArg());
        Assertions.assertEquals(dut.isHasArguments(), helpOption.hasArg());
        Assertions.assertNotNull(helpOption.getDescription());
        Assertions.assertEquals(dut.getDescription(), helpOption.getDescription());
    }

    /**
     * Tests the accessors of both options.
     */
    @Test
    void testAccessors() {

        Assertions.assertEquals("h", CliOption.HELP.getOptionName());
        Assertions.assertFalse(CliOption.HELP.isHasArguments());
        Assertions.assertEquals("shows help", CliOption.HELP.getDescription());

        Assertions.assertEquals("d", CliOption.TARGET_DIR.getOptionName());
        Assertions.assertTrue(CliOption.TARGET_DIR.isHasArguments());
        Assertions.assertEquals("target directory to store the downloaded files in", CliOption.TARGET_DIR.getDescription());
    }

    /**
     * Tests {@link CliOption#getOptions()}.
     */
    @Test
    void testGetOptionsContainsAllOptions() {

        final org.apache.commons.cli.Options options = CliOption.getOptions();
        Assertions.assertTrue(options.hasOption("h"));
        Assertions.assertTrue(options.hasOption("d"));
        Assertions.assertEquals(2, options.getOptions().size());
    }

}
