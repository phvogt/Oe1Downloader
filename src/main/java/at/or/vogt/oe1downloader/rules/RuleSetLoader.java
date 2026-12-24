package at.or.vogt.oe1downloader.rules;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import at.or.vogt.oe1downloader.EventLogger;
import at.or.vogt.oe1downloader.Oe1Exception;

/**
 * Loads the {@code rules.*} entries from a {@code .properties} file into a
 * {@link RulesVO}.
 *
 * <p>
 * Replaces the former {@code RulesVO.getRulesVO()} static factory and
 * {@code RulesVO.loadRules()} (which re-read the whole configuration file on
 * every call). The file is read once here; {@link #fromProperties(Properties)}
 * is kept separate from file I/O so rule parsing can be unit-tested without
 * touching the filesystem. Every rule is validated once at load time, so a
 * malformed rule aborts startup with a clear message instead of crashing
 * later during matching or file naming.
 * </p>
 */
public final class RuleSetLoader {

    /** Prefix of rule entries in the configuration file. */
    public static final String RULES_PREFIX = "rules.";

    /** Logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(RuleSetLoader.class);

    /** Event logger. */
    private static final Logger EVENTLOGGER = EventLogger.getLogger();

    private RuleSetLoader() {
    }

    /**
     * Loads the rules from the given file.
     * @param configFile configuration file containing the {@code rules.*} entries
     * @return the loaded rules
     * @throws Oe1Exception if the file cannot be read or a rule is malformed
     */
    public static RulesVO load(final Path configFile) throws Oe1Exception {
        LOGGER.info("loading rules from {}.", configFile);
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(configFile)) {
            properties.load(in);
        } catch (final IOException e) {
            final String message = "could not load " + configFile;
            LOGGER.error(message, e);
            EVENTLOGGER.error(message);
            throw new Oe1Exception(message, e);
        }
        return fromProperties(properties);
    }

    /**
     * Builds a {@link RulesVO} from already-loaded properties.
     * @param properties raw properties, may be empty (yields no rules)
     * @return the rules
     * @throws Oe1Exception if a rule entry is malformed
     */
    public static RulesVO fromProperties(final Properties properties) throws Oe1Exception {
        EVENTLOGGER.info("loading rules.");
        final Map<String, String> parsedRules = propertyMap(properties, RULES_PREFIX);
        return new RulesVO(convert(parseMap(parsedRules)));
    }

    /**
     * Extracts the entries starting with {@code prefix} (prefix stripped), sorted
     * by key.
     * @param properties properties to extract from
     * @param prefix     key prefix to match
     * @return the matching entries, prefix stripped
     */
    static Map<String, String> propertyMap(final Properties properties, final String prefix) {
        final List<String> keys = new ArrayList<>(properties.stringPropertyNames());
        keys.sort(String::compareTo);
        final Map<String, String> result = new LinkedHashMap<>();
        for (final String key : keys) {
            if (key.startsWith(prefix)) {
                result.put(key.substring(prefix.length()), properties.getProperty(key));
            }
        }
        return result;
    }

    /**
     * Groups flat {@code <name>.<key>} entries into one map per rule name.
     * @param map flat entries, e.g. {@code 01.shortTitle}
     * @return map with rule names and their values
     * @throws Oe1Exception if an entry has no {@code <name>.<key>} shape
     */
    static Map<String, Map<String, String>> parseMap(final Map<String, String> map) throws Oe1Exception {
        final Map<String, Map<String, String>> result = new TreeMap<>();
        for (final Map.Entry<String, String> entry : map.entrySet()) {
            final String[] keyparts = entry.getKey().split("\\.", 2);
            if (keyparts.length != 2 || keyparts[0].isBlank() || keyparts[1].isBlank()) {
                throw new Oe1Exception("malformed rule entry: '" + entry.getKey()
                        + "' (expected rules.<name>.<key>, e.g. rules.01.shortTitle)");
            }
            result.computeIfAbsent(keyparts[0], name -> new TreeMap<>()).put(keyparts[1], entry.getValue());
        }
        return result;
    }

    /**
     * Converts grouped rule maps to {@link RuleVO}s, validating each rule.
     * @param rulesMap rules grouped by name
     * @return list of rules
     * @throws Oe1Exception if a rule is missing a required value,
     *                      {@code mp3StartIndex} is not an integer, {@code time}
     *                      is not {@code HH:mm}, or {@code mp3postfix} is blank
     */
    static List<RuleVO> convert(final Map<String, Map<String, String>> rulesMap) throws Oe1Exception {
        final List<RuleVO> result = new ArrayList<>();
        for (final Map.Entry<String, Map<String, String>> entry : rulesMap.entrySet()) {
            final String name = entry.getKey();
            final Map<String, String> rulesProps = entry.getValue();
            final String startIndex = rulesProps.get("mp3StartIndex");
            if (startIndex == null || startIndex.isBlank()) {
                throw new Oe1Exception("rule '" + name + "' is missing mp3StartIndex");
            }
            final int mp3StartIndex;
            try {
                mp3StartIndex = Integer.parseInt(startIndex.trim());
            } catch (final NumberFormatException e) {
                throw new Oe1Exception("rule '" + name + "' has invalid mp3StartIndex: '" + startIndex + "'", e);
            }
            final String time = rulesProps.get("time");
            if (StringUtils.isNotBlank(time)) {
                try {
                    DateTimeFormatter.ofPattern("HH:mm").parse(time.trim());
                } catch (final DateTimeParseException e) {
                    throw new Oe1Exception("rule '" + name + "' has invalid time: '" + time + "' (expected HH:mm)", e);
                }
            }
            final String mp3Postfix = rulesProps.get("mp3postfix");
            if (StringUtils.isBlank(mp3Postfix)) {
                throw new Oe1Exception("rule '" + name + "' is missing mp3postfix");
            }
            try {
                result.add(new RuleVO(name, rulesProps.get("shortTitle"), time, mp3StartIndex, mp3Postfix));
            } catch (final IllegalArgumentException e) {
                throw new Oe1Exception("rule '" + name + "' is invalid: " + e.getMessage(), e);
            }
        }
        return result;
    }

}
