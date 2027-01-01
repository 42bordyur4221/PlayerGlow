package com.orevision;

import net.minecraft.client.KeyMapping;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** A registered OreVision feature with its own state, category and optional hotkey. */
public final class OreVisionModule {
    public enum Category { COMBAT, VISUALS, WORLD, PLAYER, MOVEMENT, HUD, MISC }

    private final String id;
    private final String name;
    private final String description;
    private final Category category;
    private final Supplier<Boolean> enabled;
    private final Consumer<Boolean> setter;
    private final KeyMapping keyMapping;

    public OreVisionModule(String id, String name, String description, Category category,
                           Supplier<Boolean> enabled, Consumer<Boolean> setter, KeyMapping keyMapping) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.description = Objects.requireNonNull(description);
        this.category = Objects.requireNonNull(category);
        this.enabled = Objects.requireNonNull(enabled);
        this.setter = Objects.requireNonNull(setter);
        this.keyMapping = keyMapping;
    }

    public String id() { return id; }
    public String name() { return name; }
    public String description() { return description; }
    public Category category() { return category; }
    public boolean isEnabled() { return enabled.get(); }
    public void setEnabled(boolean value) { setter.accept(value); OreVisionConfig.save(); }
    public void toggle() { setEnabled(!isEnabled()); }
    public KeyMapping keyMapping() { return keyMapping; }
}
