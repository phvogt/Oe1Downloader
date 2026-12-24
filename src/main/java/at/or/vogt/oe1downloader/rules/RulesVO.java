package at.or.vogt.oe1downloader.rules;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import at.or.vogt.oe1downloader.EventLogger;
import at.or.vogt.oe1downloader.download.RecordVO;
import at.or.vogt.oe1downloader.json.bean.BroadcastSummary;
import at.or.vogt.oe1downloader.json.bean.ProgramDay;
import at.or.vogt.oe1downloader.json.bean.Show;

/**
 * Contains the rules.
 */
public class RulesVO {

    /** event logger. */
    private static final Logger EVENTLOGGER = EventLogger.getLogger();

    /** Logger. */
    private final Logger logger = LoggerFactory.getLogger(RulesVO.class);

    /** rules. */
    private final List<RuleVO> rules;

    /**
     * Constructor.
     *
     * @param rules rules to use, loaded once by {@link RuleSetLoader}
     */
    public RulesVO(final List<RuleVO> rules) {
        this.rules = List.copyOf(rules);
    }

    /**
     * Gets the rules.
     *
     * @return the rules
     */
    public List<RuleVO> getRules() {
        return rules;
    }

    /**
     * Checks the programs for matching {@link BroadcastSummary} and returns them as a list
     * of RecordVO.
     *
     * @param programs     {@link ProgramDay} to check
     * @param indexCounter filename index counter
     * @return list of {@link RecordVO}
     */
    public List<RecordVO> checkForRecords(final List<ProgramDay> programs, final RuleIndexCounter indexCounter) {

        final List<RecordVO> result = programs
                .stream()
                .map(program -> checkForRecords(program, indexCounter))
                .flatMap(List::stream)
                .collect(Collectors.toList());

        return result;
    }

    /**
     * Checks the {@link ProgramDay} for matching Shows and returns them as a list of
     * RecordVO.
     *
     * @param program      Day to check
     * @param indexCounter filename index counter
     * @return list of RecordVO
     */
    List<RecordVO> checkForRecords(final ProgramDay program, final RuleIndexCounter indexCounter) {

        final String methodname = "checkForRecords(): ";

        final List<RecordVO> result = new ArrayList<RecordVO>();

        final List<BroadcastSummary> broadcasts = program.broadcasts();
        if (broadcasts == null) {
            return result;
        }

        final List<Show> shows = broadcasts.stream().map(Show::from).flatMap(Optional::stream)
                .collect(Collectors.toList());
        for (final Show show : shows) {
            logger.debug(methodname + "show = {}", show);

            rules.stream().filter((r) -> matches(r, show)).findFirst().ifPresent(rule -> {
                EVENTLOGGER
                        .info("will get on {} the broadcast \"{} - {}\"",
                                show.getScheduledEnd().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")),
                                show.getProgramTitle(), show.getTitle());
                final String index = String.format("%02d", indexCounter.getNextIndex(rule));
                final RecordVO record = new RecordVO(show.getDay(), show.getProgramTitle(), show.getTitle(),
                        show.getSubtitle(), show.getScheduledStart(), index, rule.getMp3Postfix(), show.getHref());
                result.add(record);
            });
        }

        return result;
    }

    /**
     * Checks if the rule matches.
     *
     * @param rule the rule to match with
     * @param show the Show to match
     * @return true if it matched, otherwise false
     */
    static boolean matches(final RuleVO rule, final Show show) {

        if (StringUtils.isNotEmpty(rule.getTitle())
                && !(StringUtils.contains(show.getTitle(), rule.getTitle())
                        || StringUtils.contains(show.getProgramTitle(), rule.getTitle()))) {
            return false;
        }
        if (StringUtils.isNotEmpty(rule.getTime())) {
            if (show.getNiceTime() == null
                    || !show.getNiceTime().format(DateTimeFormatter.ofPattern("HH:mm")).equals(rule.getTime())) {
                return false;
            }
        }

        return true;
    }

}
