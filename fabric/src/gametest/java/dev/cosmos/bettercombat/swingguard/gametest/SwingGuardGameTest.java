package dev.cosmos.bettercombat.swingguard.gametest;

import dev.cosmos.bettercombat.swingguard.SwingGuard;
import com.mojang.authlib.GameProfile;
import dev.cosmos.bettercombat.swingguard.api.SwingGuardState;
import io.netty.channel.embedded.EmbeddedChannel;
import net.bettercombat.api.CombatFlags;
import net.bettercombat.api.component.BetterCombatDataComponents;
import net.bettercombat.logic.AnimatedHand;
import net.bettercombat.logic.PlayerAttackHelper;
import net.bettercombat.mixin.player.LivingEntityAccessor;
import net.bettercombat.network.Packets;
import net.bettercombat.network.ServerNetwork;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameMode;

import java.util.UUID;

public class SwingGuardGameTest implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void animationPacketStartsGuardForSendingPlayer(TestContext context) {
        ServerPlayerEntity player = player(context);
        start(player, AnimatedHand.MAIN_HAND);
        context.assertTrue(state(player).swingGuard$isGuarding(), "Animation payload must start a guard");
        context.assertEquals(state(player).swingGuard$getGuardingStack(), player.getMainHandStack(), "Guard must use the sender's weapon");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void cancellationEndsGuard(TestContext context) {
        ServerPlayerEntity player = player(context);
        start(player, AnimatedHand.MAIN_HAND);
        receive(player, Packets.AttackAnimation.stop(-1, 0));
        context.assertFalse(state(player).swingGuard$isGuarding(), "Stop payload must end the guard");
        start(player, AnimatedHand.MAIN_HAND);
        context.assertFalse(state(player).swingGuard$isGuarding(), "A guard must not restart in the same tick");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void invalidAnimationAndDurationsAreRejected(TestContext context) {
        ServerPlayerEntity player = player(context);
        Packets.AttackAnimation valid = packet(player, 0);
        for (float length : new float[]{Float.NaN, Float.POSITIVE_INFINITY, -10.0F, valid.length() + 100.0F}) {
            receive(player, new Packets.AttackAnimation(-1, valid.animatedHand(), valid.animationName(), length, valid.upswing(), 0, 0, Packets.SwingParticles.EMPTY));
            context.assertFalse(state(player).swingGuard$isGuarding(), "Invalid duration must not grant a guard");
        }
        receive(player, new Packets.AttackAnimation(-1, valid.animatedHand(), "swingguard:unknown", valid.length(), valid.upswing(), 0, 0, Packets.SwingParticles.EMPTY));
        context.assertFalse(state(player).swingGuard$isGuarding(), "Unknown animation must not grant a guard");
        receive(player, valid);
        context.assertTrue(state(player).swingGuard$isGuarding(), "A valid payload must still be accepted");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void offHandRequiresDualWielding(TestContext context) {
        ServerPlayerEntity player = player(context);
        Packets.AttackAnimation valid = packet(player, 0);
        receive(player, new Packets.AttackAnimation(-1, AnimatedHand.OFF_HAND, valid.animationName(), valid.length(), valid.upswing(), 0, 0, Packets.SwingParticles.EMPTY));
        context.assertFalse(state(player).swingGuard$isGuarding(), "An empty off-hand must not grant a guard");
        player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.IRON_SWORD));
        start(player, AnimatedHand.OFF_HAND);
        context.assertTrue(state(player).swingGuard$isGuarding(), "Dual-wielded off-hand attack must guard");
        context.assertEquals(state(player).swingGuard$getGuardingHand(), Hand.OFF_HAND, "Guard must track the attacking hand");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void twoHandedPresetRequiresTwoHandedAnimation(TestContext context) {
        ServerPlayerEntity player = player(context);
        player.getMainHandStack().set(BetterCombatDataComponents.WEAPON_PRESET_ID, Identifier.of("bettercombat", "claymore"));
        var valid = packet(player, 0);
        context.assertEquals(valid.animatedHand(), AnimatedHand.TWO_HANDED, "Expected a two-handed preset");
        receive(player, new Packets.AttackAnimation(-1, AnimatedHand.MAIN_HAND, valid.animationName(), valid.length(),
                valid.upswing(), 0, valid.upswingTicks(), Packets.SwingParticles.EMPTY));
        context.assertFalse(state(player).swingGuard$isGuarding(), "One-handed animation must be rejected");
        receive(player, valid);
        context.assertEquals(state(player).swingGuard$getGuardingHand(), Hand.MAIN_HAND, "Two-handed swings guard with the main hand");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sharedAnimationUsesTheSelectedComboUpswing(TestContext context) {
        ServerPlayerEntity player = player(context);
        player.setStackInHand(Hand.MAIN_HAND, sharedAnimationSword());
        var light = packet(player, 0);
        var heavy = packet(player, 1);
        context.assertEquals(light.animationName(), heavy.animationName(), "Both swings must share an animation");
        context.assertTrue(light.upswing() < heavy.upswing(), "The second swing must have a longer upswing");
        // At 3/5 ticks the heavy swing is ready, but the light swing is below even the guard tolerance.
        ((LivingEntityAccessor) player).setLastAttackedTicks(3);
        receive(player, light);
        context.assertFalse(state(player).swingGuard$isGuarding(), "Light swing must use its own cooldown");
        receive(player, heavy);
        context.assertTrue(state(player).swingGuard$isGuarding(), "The later same-name swing must guard");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sharedAnimationRespectsAttackConditions(TestContext context) {
        ServerPlayerEntity player = player(context);
        player.setStackInHand(Hand.MAIN_HAND, sharedAnimationSword());
        var singleHanded = packet(player, 1);
        player.setStackInHand(Hand.OFF_HAND, sharedAnimationSword());
        receive(player, singleHanded);
        context.assertFalse(state(player).swingGuard$isGuarding(), "Single-wield attack must be rejected while dual wielding");
        var offHand = packet(player, 1);
        context.assertEquals(offHand.animatedHand(), AnimatedHand.OFF_HAND, "Expected an off-hand swing");
        ((LivingEntityAccessor) player).setLastAttackedTicks(3);
        receive(player, offHand);
        context.assertEquals(state(player).swingGuard$getGuardingStack(), player.getOffHandStack(),
                "Off-hand attack must use its own upswing and weapon");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void disabledCombatRejectsGuardStarts(TestContext context) {
        ServerPlayerEntity player = player(context);
        CombatFlags.setAttacksDisabled(player, true);
        start(player, AnimatedHand.MAIN_HAND);
        context.assertFalse(state(player).swingGuard$isGuarding(), "Disabled attacks must not grant a guard");
        CombatFlags.setAttacksDisabled(player, false);
        context.assertFalse(state(player).swingGuard$isGuarding(), "Rejected swing must not activate after re-enabling");
        start(player, AnimatedHand.MAIN_HAND);
        context.assertTrue(state(player).swingGuard$isGuarding(), "A new swing must guard after re-enabling");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void disablingCombatEndsActiveGuard(TestContext context) {
        ServerPlayerEntity player = player(context);
        start(player, AnimatedHand.MAIN_HAND);
        context.assertTrue(state(player).swingGuard$isGuarding(), "Expected an active guard");
        CombatFlags.setAttacksDisabled(player, true);
        context.assertFalse(player.blockedByShield(player.getDamageSources().playerAttack(attacker(context, player))),
                "A frontal hit must pass through immediately after disabling combat");
        CombatFlags.setAttacksDisabled(player, false);
        context.assertFalse(state(player).swingGuard$isGuarding(), "An interrupted guard must not resume");
        context.assertEquals(state(player).swingGuard$getCooldownTicks(), 0, "Disabling combat must not cause a guard break");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void commandTagInterruptsGuardWithoutAnotherPacket(TestContext context) {
        ServerPlayerEntity player = player(context);
        start(player, AnimatedHand.MAIN_HAND);
        context.assertTrue(state(player).swingGuard$isGuarding(), "Expected an active guard");
        player.addCommandTag(CombatFlags.DISABLED_TAG);
        // The embedded connection has no network loop to call playerTick().
        player.playerTick(); // Better Combat mirrors command tags at the end of this tick.
        context.assertTrue(CombatFlags.isAttackDisabled(player), "Better Combat must apply the command tag");
        player.playerTick(); // Swing Guard validates the active window at the start of the next tick.
        context.assertTrue(state(player).swingGuard$getGuardingHand() == null, "The interrupted swing must be cleared");
        context.assertFalse(state(player).swingGuard$isGuarding(), "The tag must interrupt an active guard");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void onlyFrontalAttacksAreBlocked(TestContext context) {
        ServerPlayerEntity player = player(context);
        start(player, AnimatedHand.MAIN_HAND);
        PlayerEntity attacker = attacker(context, player);
        context.assertTrue(player.blockedByShield(player.getDamageSources().playerAttack(attacker)), "Frontal attack must be blocked");
        attacker.setPosition(player.getX(), player.getY(), player.getZ() - 2.0D);
        context.assertFalse(player.blockedByShield(player.getDamageSources().playerAttack(attacker)), "Attack from behind must pass through");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void blockingDamagesOnlyTheAttackingWeapon(TestContext context) {
        ServerPlayerEntity player = player(context);
        player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.IRON_SWORD));
        // Vanilla grants new server players 60 ticks of spawn protection.
        context.waitAndRun(65, () -> {
            start(player, AnimatedHand.OFF_HAND);
            float health = player.getHealth();
            player.damage(player.getDamageSources().playerAttack(attacker(context, player)), 5.0F);
            context.assertEquals(player.getHealth(), health, "Guard must negate frontal damage");
            context.assertEquals(player.getOffHandStack().getDamage(), 6, "Off-hand weapon must lose shield-formula durability");
            context.assertEquals(player.getMainHandStack().getDamage(), 0, "Main-hand weapon must retain its durability");
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 180)
    public void axeHitDisablesGuardAndStartsShieldCooldown(TestContext context) {
        ServerPlayerEntity player = player(context);
        int cooldownTicks = SwingGuard.config().guardBreakCooldownTicks();
        int checkedTicks = Math.min(cooldownTicks, 100);
        context.waitAndRun(65, () -> {
            start(player, AnimatedHand.MAIN_HAND);
            PlayerEntity attacker = attacker(context, player);
            attacker.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
            player.damage(player.getDamageSources().playerAttack(attacker), 5.0F);
            context.assertFalse(state(player).swingGuard$isGuarding(), "Axe shield disable must end the guard");
            context.assertTrue(player.getItemCooldownManager().isCoolingDown(Items.SHIELD), "Axe shield disable must apply the vanilla cooldown");
            context.assertFalse(player.getItemCooldownManager().isCoolingDown(Items.IRON_SWORD), "The guarding weapon must remain usable");
            context.assertEquals(state(player).swingGuard$getCooldownTicks(), cooldownTicks,
                    "Shield disable must apply the configured guard cooldown");
            if (checkedTicks < cooldownTicks) {
                state(player).swingGuard$setCooldown(checkedTicks, cooldownTicks);
            }
            player.getInventory().selectedSlot = 1;
            player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.STONE_SWORD));
        });
        if (checkedTicks > 1) {
            context.waitAndRun(65 + checkedTicks - 1, () -> {
                ((LivingEntityAccessor) player).setLastAttackedTicks(100);
                context.assertEquals(state(player).swingGuard$getCooldownTicks(), 1, "One cooldown tick must remain");
                start(player, AnimatedHand.MAIN_HAND);
                context.assertFalse(state(player).swingGuard$isGuarding(), "Changing weapons must not bypass the cooldown");
                context.assertFalse(player.blockedByShield(player.getDamageSources().playerAttack(attacker(context, player))),
                        "A frontal hit must pass through during cooldown");
            });
        }
        context.waitAndRun(65 + Math.max(1, checkedTicks), () -> {
            context.assertEquals(state(player).swingGuard$getCooldownTicks(), 0, "Guard cooldown must expire");
            context.assertFalse(state(player).swingGuard$isGuarding(), "The interrupted guard must not resume on its own");
            ((LivingEntityAccessor) player).setLastAttackedTicks(100);
            start(player, AnimatedHand.MAIN_HAND);
            context.assertTrue(state(player).swingGuard$isGuarding(), "The first valid swing after cooldown must guard");
            context.assertTrue(player.blockedByShield(player.getDamageSources().playerAttack(attacker(context, player))),
                    "A frontal hit must be blocked after cooldown");
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void changingTheWeaponEndsGuard(TestContext context) {
        ServerPlayerEntity player = player(context);
        start(player, AnimatedHand.MAIN_HAND);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        context.assertFalse(state(player).swingGuard$isGuarding(), "Replacing the weapon stack must end guarding");
        context.complete();
    }

    private static ServerPlayerEntity player(TestContext context) {
        var world = context.getWorld();
        var server = world.getServer();
        server.setPvpEnabled(true);
        var client = ConnectedClientData.createDefault(
                new GameProfile(UUID.randomUUID(), "swingguard-test"), false
        );
        // The vanilla creative mock overrides isCreative(), even after changing mode.
        ServerPlayerEntity player = new ServerPlayerEntity(server, world, client.gameProfile(), client.syncedOptions());
        ClientConnection connection = new ClientConnection(NetworkSide.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerManager().onPlayerConnect(connection, player, client);
        player.changeGameMode(GameMode.SURVIVAL);
        player.onTeleportationDone();
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        player.setYaw(0.0F);
        player.setHeadYaw(0.0F);
        ((LivingEntityAccessor) player).setLastAttackedTicks(100);
        return player;
    }

    private static PlayerEntity attacker(TestContext context, ServerPlayerEntity defender) {
        PlayerEntity attacker = context.createMockPlayer(GameMode.SURVIVAL);
        attacker.setPosition(defender.getX(), defender.getY(), defender.getZ() + 2.0D);
        return attacker;
    }

    private static SwingGuardState state(ServerPlayerEntity player) {
        return (SwingGuardState) player;
    }

    private static ItemStack sharedAnimationSword() {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        stack.set(BetterCombatDataComponents.WEAPON_PRESET_ID, Identifier.of("swingguard_gametest", "shared_animation"));
        return stack;
    }

    private static Packets.AttackAnimation packet(ServerPlayerEntity player, int combo) {
        var attack = PlayerAttackHelper.getCurrentAttack(player, combo);
        if (attack == null) {
            throw new IllegalStateException("Better Combat must resolve the test weapon's attack");
        }
        var hand = AnimatedHand.from(attack.isOffHand(), attack.attributes().isTwoHanded());
        float length = PlayerAttackHelper.getAttackCooldownTicksCapped(player);
        float upswing = (float) attack.upswingRate();
        return new Packets.AttackAnimation(-1, hand, attack.attack().animation(), length, upswing, 0,
                Math.max(1, Math.round(length * upswing)), Packets.SwingParticles.EMPTY);
    }

    private static void start(ServerPlayerEntity player, AnimatedHand hand) {
        receive(player, packet(player, hand.isOffHand() ? 1 : 0));
    }

    private static void receive(ServerPlayerEntity player, Packets.AttackAnimation packet) {
        ServerNetwork.handleAttackAnimation(packet, player.server, player);
    }
}
