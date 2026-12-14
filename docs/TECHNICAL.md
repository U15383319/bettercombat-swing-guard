# Technical guide

[Back to README](../README.md)

This guide describes the `main` branch, targeting Minecraft 1.21.1 and Better Combat 2.4.0+1.21.1. The previous Minecraft 1.20.1 version is preserved on the `1.20.1` branch.

## Compatibility and installation

Use the Fabric or NeoForge build for Minecraft 1.21.1. Install the corresponding Better Combat build with Cloth Config and playerAnimator. Fabric also requires Fabric API. The README links to the matching downloads.

| Component | Build dependency |
| --- | --- |
| Minecraft | 1.21.1 |
| Java | 21 |
| Better Combat | 2.4.0+1.21.1 |
| Fabric Loader | 0.16.5 |
| Fabric API | 0.103.0+1.21.1 |
| NeoForge | 21.1.1 |
| Cloth Config | 15.0.130 |
| playerAnimator | 2.0.0-alpha1+1.21 |
| Tiny Config (development runtime) | 3.1.0 |

These are the versions pinned in [`gradle.properties`](../gradle.properties). The Fabric descriptor requires Fabric Loader 0.16.5 or newer. The NeoForge descriptor requires NeoForge 21.1.1 or newer. Both require Java 21 or newer and Minecraft 1.21.1. Use the Better Combat builds linked in the README because the integration targets their networking API.

Only items recognized by Better Combat's weapon registry, with at least one configured attack, can start a guard window. The integration depends on the attack and networking APIs of the targeted Better Combat release.

Better Combat bundles Tiny Config in its release JAR. The development builds add it explicitly because Loom removes embedded dependencies when remapping mods.

## Configuration

Fabric and NeoForge create `config/bettercombat_swing_guard.json` on first launch. Restart the game or server to apply changes.

| Option | Default | Effect |
| --- | --- | --- |
| `guard_break_cooldown_ticks` | `100` | Cooldown in ticks after a guard break. The server setting controls gameplay. Set it to `0` to allow the next valid swing to guard immediately. |
| `show_cooldown_bar` | `true` | Whether this client shows the cooldown bar above the hotbar. |

## Guard mechanics

- A valid attack animation starts a guard window for the full server-calculated swing duration. Cancelling the swing ends it immediately.
- Only attacks from the front are blocked, using vanilla shield direction checks. Damage that bypasses shields and piercing arrows still pass through.
- Successful blocks use vanilla shield damage negation, sounds, status feedback, and attacker reactions.
- If the incoming damage is at least 3 points, the swinging weapon takes `1 + floor(incoming damage)` durability damage through vanilla item durability handling.
- Dual-wielding charges durability to the hand that performs the attack. Two-handed attacks use the main-hand weapon.
- Shield disabling ends the current guard and starts the configured swing-guard cooldown on the player. Changing weapons does not clear it. The next valid swing can start a guard after the cooldown expires.
- Guarding ends when its timer expires or the player dies, becomes a spectator, uses an item, changes the selected hotbar slot, or no longer holds the same eligible weapon stack. Breaking that weapon also ends the guard.
- Disabling Better Combat attacks for a player through its API or the `bettercombat_disabled` tag interrupts guarding without starting a guard-break cooldown. Re-enabling attacks requires a fresh swing to guard again.
- An active guard cannot be extended by another start packet, and a second guard cannot start in the same server tick.

The feature activates automatically without an additional keybind. It leaves Better Combat's hit detection, combos, damage, and animations unchanged.

## Server-side implementation

Better Combat sends an `AttackAnimation` payload when a client starts an attack animation. Fabric and NeoForge route that payload through the shared `ServerNetwork.handleAttackAnimation` method. This add-on injects at the start of that method through [`ServerNetworkMixin`](../common/src/main/java/dev/cosmos/bettercombat/swingguard/mixin/ServerNetworkMixin.java), leaving Better Combat's original handling intact. Guard validation runs on the server thread and uses the authenticated sending player rather than the payload's entity ID.

[`GuardController`](../common/src/main/java/dev/cosmos/bettercombat/swingguard/logic/GuardController.java) handles the following checks:

1. A stop-animation packet ends the guard. Other packets require a living, non-spectator player with Better Combat attacks enabled and no swing-guard cooldown.
2. The server attack duration must be finite and positive. The packet duration must be finite and differ by no more than `max(2 ticks, 35% of the server duration)`.
3. Better Combat selects eligible attacks for the current equipment and player state. Off-hand attacks require dual-wielding, and two-handed animations require a two-handed weapon.
4. The animation packet arrives before the hit request carrying the combo index. Swing Guard checks one cycle of eligible attacks for the given hand, matching both the animation name and the effective upswing rate sent by Better Combat. Moves with identical hand, animation and rate have the same guard timing.
5. Attack cooldown progress must be at least `max(0, 1 - clamp(upswing, 0, 1) * upswingMultiplier - 0.20)`.
6. A valid guard uses the rounded server duration, clamped to 1-200 ticks, and records the attacking hand, weapon stack, selected slot, and start tick.

[`PlayerEntityMixin`](../common/src/main/java/dev/cosmos/bettercombat/swingguard/mixin/PlayerEntityMixin.java) maintains that state and handles durability and shield disable behavior. [`LivingEntityMixin`](../common/src/main/java/dev/cosmos/bettercombat/swingguard/mixin/LivingEntityMixin.java) lets an active swing guard satisfy the blocking check inside `LivingEntity.blockedByShield`; the remaining vanilla shield rules still apply.

The server sends the total and remaining swing-guard cooldown to the affected player. When enabled, the client draws a short progress bar in the gap between the experience bar and the hotbar while the cooldown is active.

## Project layout

- `common/`: guard state, validation, and vanilla entity mixins shared by both loaders.
- `fabric/`: Fabric entrypoint and mod metadata.
- `neoforge/`: NeoForge entrypoint and mod metadata.

The build uses Architectury, Loom, and Gradle 8.8, with Java compilation targeting version 21. Layered Yarn mappings include Architectury's NeoForge mapping patch so both loaders share the same sources.

## Building

Use JDK 21. From the repository root, run:

```powershell
.\gradlew.bat build
```

On Linux or macOS:

```sh
./gradlew build
```

The first build needs network access to download Gradle, Minecraft, plugins, and dependencies. The distributable JARs for this branch are:

```text
fabric/build/libs/bettercombat-swing-guard-fabric-1.0.0+1.21.1.jar
neoforge/build/libs/bettercombat-swing-guard-neoforge-1.0.0+1.21.1.jar
```

Choose the JAR for your loader. The `-dev`, `-dev-shadow`, and `-sources` JARs are development artifacts.

## Automated gameplay checks

Run the Fabric headless GameTest server with JDK 21:

```powershell
.\gradlew.bat :fabric:runGameTest
```

The tests exercise Better Combat's real animation handler and vanilla damage processing. They cover guard activation and cancellation, invalid payload rejection, conditional attacks sharing an animation, dual-wielding, disabled combat, front/back direction checks, weapon durability, axe disabling, and weapon replacement. The test mod is kept in a separate source set and is excluded from release JARs. Results are written to `fabric/build/gametest/results.xml`.

### Rendered client checks

Run [the client smoke test](../tools/client-smoke/Run-ClientSmoke.ps1) from PowerShell 7 on a Windows desktop. Set `JAVA_HOME` to JDK 21 for 1.21.1 or JDK 17 for earlier versions.

```powershell
./tools/client-smoke/Run-ClientSmoke.ps1 -Version 1.21.1 -Loader neoforge
./tools/client-smoke/Run-ClientSmoke.ps1 -Version 1.20.1 -Loader forge
```

Fabric is supported on all four branches. Use NeoForge on 1.21.1 and Forge on 1.20.1, 1.19.2 and 1.18.2. The default revision is `main` for 1.21.1 and the matching version branch otherwise. Use `-Revision <commit>` to pin the source. Uncommitted changes are excluded. With a populated Loom cache, `-CachedAssets` skips asset downloads and `-Offline` disables Gradle dependency downloads.

Each run uses a fresh Git archive under `.smoke/client-qa`. The script installs test mixins and a stick inheriting the Better Combat claymore preset in that archive only. It opens a real client, creates a survival world, invokes the client attack method and simulates incoming hits on the integrated server. Let it close automatically. For 1.20.1 Forge, the test archive loads the original MixinExtras runtime dependency to preserve its nested JAR metadata.

Check `probe.log` and `screenshots` in the printed run directory. The script requires both a successful Gradle exit and a final `PASS`. It checks the guarding hand, health and durability after frontal hits, guard break, cooldown expiry, and the orange bar width in the framebuffer at two GUI scales. It also hides the HUD and temporarily disables the bar setting in memory. Review the PNGs for animation poses and overlap with the XP bar and hotbar. These checks use the development classpath and integrated networking. Test packaged JARs and remote multiplayer separately before release.
