# Better Combat Swing Guard

Automatically block frontal attacks while swinging a Better Combat weapon. Guarding follows your attack animation, works with both hands, and needs no extra keybind.

## Features

- Successful blocks can wear down the weapon used for the swing.
- Guard breaks interrupt guarding and start a player cooldown that follows you when you switch weapons. The default is 5 seconds.
- An optional progress bar above the hotbar shows how much cooldown time remains.

## Installation

Use **Minecraft 1.21.1** and **Java 21** with Fabric Loader **0.16.5+** or NeoForge **21.1.1+**. Install **Better Combat 2.4.0+1.21.1** for the same loader. [Fabric build](https://modrinth.com/mod/better-combat/version/JJQpBecL) · [NeoForge build](https://modrinth.com/mod/better-combat/version/VhIOvcXP)

Install Cloth Config and playerAnimator for your loader. Fabric also requires Fabric API. [Cloth Config](https://modrinth.com/mod/cloth-config) · [playerAnimator](https://modrinth.com/mod/playeranimator) · [Fabric API](https://modrinth.com/mod/fabric-api)

In multiplayer, the server handles guarding and clients with the add-on can display the cooldown bar.

## Configuration

Edit `config/bettercombat_swing_guard.json` and restart the game or server to apply changes.

- `guard_break_cooldown_ticks` sets the server cooldown. The default is `100` ticks.
- `show_cooldown_bar` controls the local HUD. The default is `true`.

## Credits and License

Developed by **Gvxwsur**. Thanks to Daedelus, Malfu, KosmX, and Gecko for Better Combat. [Better Combat project](https://github.com/ZsoltMolnarrr/BetterCombat)

Licensed under the GNU Lesser General Public License v3.0 or later (`LGPL-3.0-or-later`). [Source code](https://github.com/U15383319/bettercombat-swing-guard) · [License](https://github.com/U15383319/bettercombat-swing-guard/blob/main/LICENSE) · [Report an issue](https://github.com/U15383319/bettercombat-swing-guard/issues)
