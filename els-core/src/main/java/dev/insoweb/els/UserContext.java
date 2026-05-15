package dev.insoweb.els;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Information about the current user. When attached to an {@link ElsClient} via
 * {@code client.setUser(...)}, the SDK enriches every captured entry with
 * {@code user.id}, {@code user.email}, {@code user.name}, and each
 * {@link #extra()} key under {@code user.<key>}.
 *
 * <p>Immutable. Use {@link #builder()} to construct instances.</p>
 */
public final class UserContext {
    private final String id;
    private final String email;
    private final String name;
    private final Map<String, Object> extra;

    private UserContext(Builder b) {
        this.id = b.id;
        this.email = b.email;
        this.name = b.name;
        this.extra = b.extra == null ? null : Collections.unmodifiableMap(new LinkedHashMap<>(b.extra));
    }

    public String id() { return id; }
    public String email() { return email; }
    public String name() { return name; }
    /** Additional user fields. Each pair is added to {@code meta} as {@code user.<key>}. */
    public Map<String, Object> extra() { return extra; }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        return new Builder()
                .id(id)
                .email(email)
                .name(name)
                .extra(extra);
    }

    public static final class Builder {
        private String id;
        private String email;
        private String name;
        private Map<String, Object> extra;

        public Builder id(String id) { this.id = id; return this; }
        public Builder email(String email) { this.email = email; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder extra(Map<String, Object> extra) { this.extra = extra; return this; }
        public Builder putExtra(String key, Object value) {
            Objects.requireNonNull(key, "key");
            if (this.extra == null) this.extra = new LinkedHashMap<>();
            this.extra.put(key, value);
            return this;
        }
        public UserContext build() { return new UserContext(this); }
    }
}
