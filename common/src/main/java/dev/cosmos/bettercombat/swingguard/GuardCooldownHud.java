package dev.cosmos.bettercombat.swingguard;

import dev.cosmos.bettercombat.swingguard.api.SwingGuardState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.network.ClientPlayerEntity;

public final class GuardCooldownHud {
    private GuardCooldownHud() {
    }

    public static void render(MatrixStack context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (!SwingGuard.config().showCooldownBar() || client.options.hudHidden
                || player == null || !player.isAlive() || player.isSpectator()
                || client.getCameraEntity() != player) {
            return;
        }

        SwingGuardState state = (SwingGuardState) player;
        int remainingTicks = state.swingGuard$getCooldownTicks();
        if (remainingTicks <= 0) {
            return;
        }

        int width = 48;
        int left = (client.getWindow().getScaledWidth() - width) / 2;
        // The XP and mount jump bars end at height - 25. The hotbar selection starts at height - 23.
        int top = client.getWindow().getScaledHeight() - 24;
        int durationTicks = state.swingGuard$getCooldownDurationTicks();
        int filledWidth = (int) ((width * (long) remainingTicks + durationTicks - 1) / durationTicks);
        DrawableHelper.fill(context, left, top, left + width, top + 1, 0xD0322525);
        DrawableHelper.fill(context, left, top, left + filledWidth, top + 1, 0xFFF68959);
    }
}
