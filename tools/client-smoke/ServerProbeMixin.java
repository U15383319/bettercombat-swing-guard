package dev.cosmos.bettercombat.swingguard.mixin;

import dev.cosmos.bettercombat.swingguard.ClientProbe;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class ServerProbeMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void probePlayer(CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayerEntity player) ClientProbe.serverTick(player);
    }
}
