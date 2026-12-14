package dev.cosmos.bettercombat.swingguard.mixin;

import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.logic.PlayerAttackHelper;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = PlayerAttackHelper.class, remap = false)
public interface PlayerAttackHelperInvoker {
    @Invoker(value = "evaluateConditions", remap = false)
    static boolean swingGuard$evaluateConditions(
            WeaponAttributes.Condition[] conditions,
            PlayerEntity player,
            boolean offHand
    ) {
        throw new AssertionError();
    }
}
