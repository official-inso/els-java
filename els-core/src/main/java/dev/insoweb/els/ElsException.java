package dev.insoweb.els;

/** Base type for all ELS SDK exceptions. */
public class ElsException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /** Creates the exception with a message. */
    public ElsException(String message) {
        super(message);
    }

    /** Creates the exception with a message and an inner cause. */
    public ElsException(String message, Throwable cause) {
        super(message, cause);
    }
}
