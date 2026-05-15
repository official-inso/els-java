package dev.insoweb.els.slf4j;

import ch.qos.logback.classic.Level;
import dev.insoweb.els.ElsLevel;

/** Maps Logback (SLF4J) levels to {@link ElsLevel}. */
public final class LogLevelMapper {

    private LogLevelMapper() {
    }

    /** Returns the matching {@link ElsLevel} for a Logback level. Defaults to INFO for unknown. */
    public static ElsLevel toEls(Level level) {
        if (level == null) return ElsLevel.INFO;
        int i = level.toInt();
        if (i >= Level.ERROR_INT) return ElsLevel.ERROR;
        if (i >= Level.WARN_INT) return ElsLevel.WARNING;
        if (i >= Level.INFO_INT) return ElsLevel.INFO;
        return ElsLevel.DEBUG;
    }
}
