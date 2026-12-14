package dev.cosmos.bettercombat.swingguard.mixin;

import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CreateWorldScreen.class)
public interface CreateWorldInvoker {
    @Invoker("createLevel") void probeCreate();
}
