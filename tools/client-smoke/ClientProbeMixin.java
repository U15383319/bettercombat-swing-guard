package dev.cosmos.bettercombat.swingguard.mixin;

import dev.cosmos.bettercombat.swingguard.ClientProbe;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class ClientProbeMixin {
    @Shadow private boolean doAttack() { throw new AssertionError(); }

    @Inject(method = "render", at = @At("RETURN"))
    private void probeFrame(boolean tick, CallbackInfo ci) {
        ClientProbe.frame((MinecraftClient) (Object) this, this::doAttack);
    }
}
