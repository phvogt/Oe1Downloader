package at.or.vogt.oe1downloader.json.bean;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Minimal view of a broadcast: only the fields consumed by {@link Show} and
 * {@link at.or.vogt.oe1downloader.download.DownloadService} are kept. The
 * remaining ~30 fields of the API payload (images, marks, offsets, ...) are
 * ignored instead of being modelled.
 *
 * <p>All components are nullable: the API omits or nulls fields, and
 * {@link Show#from(BroadcastSummary)} decides which broadcasts are usable.
 * {@code streams} may be {@code null} or contain {@code null} entries.
 *
 * @param href             href
 * @param id               id
 * @param broadcastDay     broadcastDay
 * @param programTitle     programTitle
 * @param title            title
 * @param subtitle         subtitle
 * @param scheduledStartISO scheduledStartISO
 * @param scheduledEndISO   scheduledEndISO
 * @param startISO          startISO
 * @param endISO            endISO
 * @param niceTimeISO       niceTimeISO
 * @param streams           streams
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BroadcastSummary(String href, Long id, Long broadcastDay, String programTitle, String title,
        String subtitle, String scheduledStartISO, String scheduledEndISO, String startISO, String endISO,
        String niceTimeISO, List<StreamRef> streams) {
}
