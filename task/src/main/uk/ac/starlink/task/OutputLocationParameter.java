package uk.ac.starlink.task;

/**
 * Marker interface for a {@link Parameter} whose string value names
 * a location, such as a file, to which a task writes output.
 * By convention the value "<code>-</code>" means the environment's
 * output stream ({@link Environment#getOutputStream}).
 *
 * <p>An environment that takes parameter values from untrusted clients
 * can use this to refuse values that would make a task write
 * anywhere other than its own output stream.
 *
 * @author   Tim Jenness
 * @since    17 Dec 2026
 */
public interface OutputLocationParameter {
}
