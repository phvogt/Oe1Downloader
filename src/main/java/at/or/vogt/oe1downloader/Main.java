package at.or.vogt.oe1downloader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.apache.commons.cli.ParseException;
import org.apache.commons.cli.help.HelpFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import at.or.vogt.oe1downloader.cli.CliOption;
import at.or.vogt.oe1downloader.cli.CommandLineParser;
import at.or.vogt.oe1downloader.config.AppConfig;
import at.or.vogt.oe1downloader.config.AppConfigLoader;
import at.or.vogt.oe1downloader.download.DownloadService;
import at.or.vogt.oe1downloader.download.HttpClientFactory;
import at.or.vogt.oe1downloader.download.RecordVO;
import at.or.vogt.oe1downloader.json.JsonGetter;
import at.or.vogt.oe1downloader.json.bean.ProgramDay;
import at.or.vogt.oe1downloader.rules.RuleIndexCounter;
import at.or.vogt.oe1downloader.rules.RuleSetLoader;
import at.or.vogt.oe1downloader.rules.RulesVO;
import ch.qos.logback.classic.ClassicConstants;

/**
 * Main class for Oe1 downloader.
 */
public class Main {

    static {
        System.setProperty(ClassicConstants.CONFIG_FILE_PROPERTY, "conf/logback.xml");
    }

    /** event LOGGER. */
    private static final Logger EVENTLOGGER = EventLogger.getLogger();

    /** Logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    /**
     * Main method.
     * @param args arguments
     */
    public static void main(final String[] args) {

        final Main main = new Main();
        try {
            final CommandLineParser cmd = main.processCommandline(args);
            main.doRun(cmd);
        } catch (final SystemExitException e) {
            if (e.getExitCode() != 0) {
                LOGGER.error(e.getMessage(), e);
            }
            System.exit(e.getExitCode());
        } catch (final Oe1Exception e) {
            LOGGER.error(e.getMessage(), e);
            EVENTLOGGER.error(e.getMessage());
            System.exit(1);
        }

    }

    /**
     * Run the program.
     * @param cmd command line
     * @throws Oe1Exception if configuration or rules cannot be loaded
     */
    private void doRun(final CommandLineParser cmd) throws Oe1Exception {

        // Load the configuration once; every component gets the same
        // immutable instance by constructor injection.
        final AppConfig config = AppConfigLoader.load();
        final DownloadService downloadService = getDownloadService(config);
        final String jsonBroadcastsUrl = config.jsonUrl().toString();
        final Path targetDirectory = getTargetDirectory(cmd.getTargetDirectory(), config);

        doDownloads(downloadService, jsonBroadcastsUrl, targetDirectory, config);
    }

    /**
     * Processes the download.
     * @param args command line arguments
     * @return exit code
     * @throws SystemExitException if an error occurs
     */
    CommandLineParser processCommandline(final String[] args) throws SystemExitException {

        final CommandLineParser cmd;
        try {
            cmd = new CommandLineParser().parseCommandLine(args);
        } catch (final ParseException e) {
            // if the command line was not parsable, show usage and exit
            showUsage(e.getMessage());
            throw new SystemExitException(2, e.getMessage());
        }

        if (cmd.isHelp()) {
            // show help
            showUsage(null);
            throw new SystemExitException(0, null);
        }

        return cmd;

    }

    /**
     * Shows the usage.
     * @param message the message to show, if it is not null
     */
    void showUsage(final String message) {

        final HelpFormatter formatter = HelpFormatter.builder().setShowSince(false).get();

        if (message != null) {
            System.out.println(message);
        }

        try {
            formatter.printHelp("Oe1Downloader", "", CliOption.getOptions(), "", true);
        } catch (final IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Does the downloads.
     * @param downloadService   download service to use
     * @param jsonBroadcastsUrl broadcasts URL for JSON
     * @param targetDirectory   target directory for MP3s
     * @param config            application configuration
     * @throws Oe1Exception if the program JSON cannot be fetched or the rules
     *                      cannot be loaded
     */
    public void doDownloads(final DownloadService downloadService, final String jsonBroadcastsUrl,
            final Path targetDirectory, final AppConfig config) throws Oe1Exception {

        final String methodname = "run(): ";
        LOGGER.info(methodname);

        EVENTLOGGER.info("starting");

        final JsonGetter jsonGetter = new JsonGetter(downloadService, config);

        final List<ProgramDay> programs = jsonGetter.getProgram(jsonBroadcastsUrl);

        // determine which records to download
        final RulesVO rules = RuleSetLoader.load(AppConfigLoader.DEFAULT_CONFIG_FILE);
        final RuleIndexCounter counter = new RuleIndexCounter();
        final List<RecordVO> records = rules.checkForRecords(programs, counter);

        // download the records
        try {
            downloadService.downloadRecords(targetDirectory, records);
        } catch (final IOException e) {
            throw new Oe1Exception("error downloading records to " + targetDirectory, e);
        }

        EVENTLOGGER.info("end");

    }

    /**
     * Get the download service.
     * @param config application configuration
     * @return DownloadService
     */
    DownloadService getDownloadService(final AppConfig config) {
        return new DownloadService(new HttpClientFactory(), config);
    }

    /**
     * Gets the target directory for the MP3s.
     * @param cliTargetDirectory target directory from the command line
     * @param config             application configuration
     * @return target directory
     */
    Path getTargetDirectory(final String cliTargetDirectory, final AppConfig config) {

        if (cliTargetDirectory != null) {
            return Path.of(cliTargetDirectory);
        }

        return config.targetDir();

    }

}
