package at.or.vogt.oe1downloader.json.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Minimal view of a broadcast stream: only the {@code loopStreamId} is ever
 * used (to build the MP3 download URL). All other stream fields are ignored.
 *
 * @param loopStreamId loopStreamId
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StreamRef(String loopStreamId) {
}
