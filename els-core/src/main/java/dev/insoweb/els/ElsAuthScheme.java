package dev.insoweb.els;

/** How the API key is sent to the ELS API. */
public enum ElsAuthScheme {
    /** Send as {@code Authorization: Bearer <key>}. Default. */
    BEARER,
    /** Send as {@code X-API-Key: <key>}. */
    API_KEY_HEADER
}
