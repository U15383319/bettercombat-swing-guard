package dev.cosmos.bettercombat.swingguard;

import com.mojang.logging.LogUtils;
import dev.cosmos.bettercombat.swingguard.api.SwingGuardState;
import dev.cosmos.bettercombat.swingguard.network.GuardCooldownPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;

import java.nio.file.Path;
import java.util.function.BiConsumer;

public final class SwingGuard {
    public static final String MOD_ID = "bettercombat_swing_guard";
    public static final String MOD_NAME = "Better Combat Swing Guard";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static SwingGuardConfig config;
    private static BiConsumer<ServerPlayerEntity, GuardCooldownPayload> cooldownSender;

    private SwingGuard() {
    }

    public static void init(Path configDirectory, BiConsumer<ServerPlayerEntity, GuardCooldownPayload> sender) {
        config = SwingGuardConfig.load(configDirectory);
        cooldownSender = sender;
        LOGGER.info("{} initialized", MOD_NAME);
    }

    public static SwingGuardConfig config() {
        return config;
    }

    public static void syncGuardCooldown(ServerPlayerEntity player) {
        SwingGuardState state = (SwingGuardState) player;
        int remainingTicks = state.swingGuard$getCooldownTicks();
        if (remainingTicks > 0) {
            cooldownSender.accept(player, new GuardCooldownPayload(remainingTicks, state.swingGuard$getCooldownDurationTicks()));
        }
    }
}

