package dev.insoweb.els;

/** Raised when {@link ElsOptions} validation fails or required fields are missing. */
public final class ElsConfigurationException extends ElsException {
    private static final long serialVersionUID = 1L;

    public ElsConfigurationException(String message) {
        super(message);
    }

    public ElsConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
