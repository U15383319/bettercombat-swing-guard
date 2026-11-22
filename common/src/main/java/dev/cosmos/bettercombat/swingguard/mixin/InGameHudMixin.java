package dev.cosmos.bettercombat.swingguard.mixin;

import dev.cosmos.bettercombat.swingguard.SwingGuard;
import dev.cosmos.bettercombat.swingguard.api.SwingGuardState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void swingGuard$renderCooldown(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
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
        int left = (context.getScaledWindowWidth() - width) / 2;
        // The XP and mount jump bars end at height - 25. The selection frame starts at height - 23.
        int top = context.getScaledWindowHeight() - 24;
        int filledWidth = (int) Math.ceilDiv((long) width * remainingTicks, state.swingGuard$getCooldownDurationTicks());
        context.fill(left, top, left + width, top + 1, 0xD0322525);
        context.fill(left, top, left + filledWidth, top + 1, 0xFFF68959);
    }
}
