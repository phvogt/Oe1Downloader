package at.or.vogt.oe1downloader;

/**
 * Domain exception for failures that abort the current operation: unreadable or
 * invalid configuration, malformed rules, failed JSON downloads and unparsable
 * JSON.
 *
 * <p>
 * Checked, so callers cannot silently ignore it the way they could a
 * {@code null} return or a {@code boolean} flag. {@link Main} catches it once
 * at the top level, logs the real message and exits with a non-zero code.
 * </p>
 */
public class Oe1Exception extends Exception {

    /** serial version UID. */
    private static final long serialVersionUID = 1L;

    /**
     * Constructor.
     * @param message message describing the failure
     */
    public Oe1Exception(final String message) {
        super(message);
    }

    /**
     * Constructor.
     * @param message message describing the failure
     * @param cause   underlying cause
     */
    public Oe1Exception(final String message, final Throwable cause) {
        super(message, cause);
    }

}
