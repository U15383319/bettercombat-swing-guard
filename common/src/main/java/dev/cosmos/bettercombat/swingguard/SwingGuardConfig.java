package dev.cosmos.bettercombat.swingguard;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.nio.file.StandardOpenOption.CREATE_NEW;

public final class SwingGuardConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    @SerializedName("guard_break_cooldown_ticks")
    private int guardBreakCooldownTicks = 100;

    @SerializedName("show_cooldown_bar")
    private boolean showCooldownBar = true;

    public int guardBreakCooldownTicks() {
        return guardBreakCooldownTicks;
    }

    public boolean showCooldownBar() {
        return showCooldownBar;
    }

    public static SwingGuardConfig load(Path configDirectory) {
        Path path = configDirectory.resolve(SwingGuard.MOD_ID + ".json");
        SwingGuardConfig defaults = new SwingGuardConfig();

        try {
            if (Files.notExists(path)) {
                Files.createDirectories(configDirectory);
                Files.writeString(path, GSON.toJson(defaults) + System.lineSeparator(), CREATE_NEW);
                return defaults;
            }

            SwingGuardConfig config = GSON.fromJson(Files.readString(path), SwingGuardConfig.class);
            if (config == null) {
                throw new JsonParseException("Expected a configuration object");
            }
            if (config.guardBreakCooldownTicks < 0) {
                SwingGuard.LOGGER.warn("Negative guard_break_cooldown_ticks in {}. Using the default cooldown.", path);
                config.guardBreakCooldownTicks = defaults.guardBreakCooldownTicks;
            }
            return config;
        } catch (IOException | JsonParseException exception) {
            SwingGuard.LOGGER.warn("Could not load {}. Using default Swing Guard settings.", path, exception);
            return defaults;
        }
    }
}
