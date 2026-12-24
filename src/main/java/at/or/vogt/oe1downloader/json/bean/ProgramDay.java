package at.or.vogt.oe1downloader.json.bean;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * One day of the program guide: the broadcasts scheduled for that day.
 * {@code broadcasts} may be {@code null} or contain {@code null} entries.
 *
 * @param day        day
 * @param broadcasts broadcasts
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProgramDay(Long day, List<BroadcastSummary> broadcasts) {
}
