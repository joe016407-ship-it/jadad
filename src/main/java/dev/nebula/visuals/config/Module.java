package dev.nebula.visuals.config;

import java.util.List;

public final class Module {
    public final String id, name, description;
    public final Category category;
    public final List<Setting> settings;
    private final boolean defaultEnabled;
    public boolean enabled, favorite;

    Module(String id, Category category, String name, String description, boolean enabled, Setting... settings) {
        this.id = id; this.category = category; this.name = name; this.description = description;
        this.defaultEnabled = enabled; this.enabled = enabled; this.settings = List.of(settings);
    }

    public void reset() {
        enabled = defaultEnabled;
        settings.forEach(Setting::reset);
    }

    public boolean matches(String query) {
        String q = query.toLowerCase(java.util.Locale.ROOT);
        return (name + " " + description).toLowerCase(java.util.Locale.ROOT).contains(q);
    }
}
