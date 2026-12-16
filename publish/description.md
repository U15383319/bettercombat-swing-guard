# Better Combat Swing Guard

**Automatic guarding for Better Combat.** Better Combat Swing Guard raises a guard while you swing a Better Combat weapon, blocking incoming attacks from the front.

## Features

- **Guards while you swing** — A valid Better Combat attack opens a guard that lasts for the swing animation. Works with main-hand, off-hand, and two-handed attacks.
- **Frontal protection only** — Uses vanilla shield rules for direction and damage. Attacks that bypass shields, and piercing arrows, still get through.
- **Weapon wear** — Successful blocks can damage the weapon used for the swing; stronger hits cause more wear.
- **Guard breaks** — Shield-disabling attacks break your guard and start a player cooldown. The default is 5 seconds (100 ticks), and the cooldown stays with you when you switch weapons.
- **Cooldown bar** — An optional progress bar above the hotbar shows the remaining guard-break cooldown.
- **Configurable** — Change the guard-break cooldown and toggle the cooldown bar in `config/bettercombat_swing_guard.json`.
- **Better Combat stays intact** — Hit detection, combos, damage, and animations are unchanged. Only weapons and attacks that Better Combat recognizes can trigger a guard.
- **Multiplayer** — The server enforces guarding; clients with the add-on can display the cooldown bar.

## Requirements

Requires **Better Combat** for the same Minecraft version and loader, at or above the minimum version listed below.

| Minecraft | Java | Loader | Better Combat minimum |
| --- | --- | --- | --- |
| 1.18.2 | 17 | Fabric Loader 0.14.11+ or Forge 40.1+ | 1.6.2+1.18.2 |
| 1.19.2 | 17 | Fabric Loader 0.14.9+ or Forge 43.1+ | 1.7.1+1.19 |
| 1.20.1 | 17 | Fabric Loader 0.14.21+ or Forge 47.1+ | 1.9.0+1.20.1 |
| 1.21.1 | 21 | Fabric Loader 0.16.5+ or NeoForge 21.1.1+ | 2.4.0+1.21.1 |

## Configuration

Edit `config/bettercombat_swing_guard.json` and restart the game or server to apply changes.

- `guard_break_cooldown_ticks` sets the server cooldown in ticks. The default is `100` (5 seconds); set it to `0` to allow the next valid swing to guard immediately.
- `show_cooldown_bar` controls the local HUD. The default is `true`.

## Credits and License

Developed by **Gvxwsur**. Thanks to Daedelus, Malfu, KosmX, and Gecko for Better Combat. [Better Combat project](https://github.com/ZsoltMolnarrr/BetterCombat)

Licensed under the GNU Lesser General Public License v3.0 or later (`LGPL-3.0-or-later`). [Source code](https://github.com/U15383319/bettercombat-swing-guard) · [License](https://github.com/U15383319/bettercombat-swing-guard/blob/main/LICENSE) · [Report an issue](https://github.com/U15383319/bettercombat-swing-guard/issues)
