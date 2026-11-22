package dev.cosmos.bettercombat.swingguard.mixin;

import dev.cosmos.bettercombat.swingguard.SwingGuard;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerManager.class)
public abstract class PlayerManagerMixin {
    @Inject(method = "sendWorldInfo", at = @At("TAIL"))
    private void swingGuard$syncCooldownAfterWorldChange(ServerPlayerEntity player, ServerWorld world, CallbackInfo ci) {
        SwingGuard.syncGuardCooldown(player);
    }
}
