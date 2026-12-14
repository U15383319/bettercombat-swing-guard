package dev.cosmos.bettercombat.swingguard.gametest;

import com.mojang.authlib.GameProfile;
import dev.cosmos.bettercombat.swingguard.api.SwingGuardState;
import dev.cosmos.bettercombat.swingguard.logic.GuardController;
import net.bettercombat.api.AttributesContainer;
import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.api.WeaponAttributes.Attack;
import net.bettercombat.api.WeaponAttributes.Condition;
import net.bettercombat.api.WeaponAttributesHelper;
import net.bettercombat.logic.AnimatedHand;
import net.bettercombat.logic.PlayerAttackHelper;
import net.bettercombat.mixin.LivingEntityAccessor;
import net.bettercombat.network.Packets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;

import java.util.UUID;

public class SwingGuardGameTest implements FabricGameTest {
    private static final String SLASH = "bettercombat:one_handed_slash_horizontal_right";

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sharedAnimationUsesSelectedUpswing(TestContext context) {
        var player = player(context);
        player.setStackInHand(Hand.MAIN_HAND, weapon(attack(0.1), attack(0.9)));
        var light = packet(player, 0);
        var heavy = packet(player, 1);
        // At 3/5 ticks only the longer upswing can begin.
        ((LivingEntityAccessor) player).setLastAttackedTicks(3);
        check(player, light, false);
        check(player, heavy, true);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sharedAnimationChecksHandAndEquipment(TestContext context) {
        var player = player(context);
        var weapon = weapon(attack(0.1, Condition.MAIN_HAND_ONLY),
                attack(0.9, Condition.OFF_HAND_ONLY), attack(0.9, Condition.NOT_DUAL_WIELDING));
        player.setStackInHand(Hand.MAIN_HAND, weapon);
        var singleWield = packet(player, 1);
        player.setStackInHand(Hand.OFF_HAND, weapon.copy());
        check(player, singleWield, false);
        ((LivingEntityAccessor) player).setLastAttackedTicks(3);
        check(player, packet(player, 1), true);
        if (((SwingGuardState) player).swingGuard$getGuardingHand() != Hand.OFF_HAND) {
            throw new IllegalStateException("Expected an off-hand guard");
        }
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void noEligibleAttackRejectsGuard(TestContext context) {
        var player = player(context);
        player.setStackInHand(Hand.MAIN_HAND, weapon(attack(0.5, Condition.NOT_DUAL_WIELDING)));
        var packet = packet(player, 0);
        player.setStackInHand(Hand.OFF_HAND, weapon(attack(0.5)));
        check(player, packet, false);
        context.complete();
    }

    private static ServerPlayerEntity player(TestContext context) {
        var world = context.getWorld();
        var profile = new GameProfile(UUID.randomUUID(), "swingguard-test");
        var player = new ServerPlayerEntity(world.getServer(), world, profile, null);
        ((LivingEntityAccessor) player).setLastAttackedTicks(100);
        return player;
    }

    private static ItemStack weapon(Attack... attacks) {
        var stack = new ItemStack(Items.IRON_SWORD);
        var attributes = new WeaponAttributes(2.5, null, null, false, "sword", attacks);
        WeaponAttributesHelper.writeToNBT(stack, new AttributesContainer(null, attributes));
        return stack;
    }

    private static Attack attack(double upswing, Condition... conditions) {
        return new Attack(conditions, WeaponAttributes.HitBoxShape.HORIZONTAL_PLANE,
                1, 120, upswing, SLASH, null, null);
    }

    private static Packets.AttackAnimation packet(ServerPlayerEntity player, int combo) {
        var attack = PlayerAttackHelper.getCurrentAttack(player, combo);
        var hand = AnimatedHand.from(attack.isOffHand(), attack.attributes().isTwoHanded());
        return new Packets.AttackAnimation(player.getId(), hand, attack.attack().animation(),
                PlayerAttackHelper.getAttackCooldownTicksCapped(player), (float) attack.upswingRate());
    }

    private static void check(ServerPlayerEntity player, Packets.AttackAnimation packet, boolean expected) {
        GuardController.acceptAttackAnimation(player, packet);
        if (((SwingGuardState) player).swingGuard$isGuarding() != expected) {
            throw new IllegalStateException("Expected guarding=" + expected + " for " + packet);
        }
    }
}
