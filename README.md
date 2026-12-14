# Better Combat Swing Guard

A Better Combat add-on for Fabric and Forge that automatically blocks frontal attacks during weapon swings. No extra keybinds required.

- Guarding follows the attack animation for both main-hand and off-hand swings.
- Successful blocks can wear down the swinging weapon.
- Guard breaks interrupt guarding and start a configurable cooldown of 5 seconds by default. An optional bar above the hotbar shows the remaining time.

## Requirements

- **Minecraft 1.18.2** and **Java 17**.
- **Fabric Loader 0.14.11 or newer** with Fabric API, or **Forge 40.1 or newer**. [Fabric API](https://modrinth.com/mod/fabric-api)
- **Better Combat 1.6.2+1.18.2** for your loader. [Fabric build](https://modrinth.com/mod/better-combat/version/SmUe5knN) · [Forge build](https://modrinth.com/mod/better-combat/version/SsDWF33Q)
- Better Combat's dependencies for your loader. [Cloth Config](https://modrinth.com/mod/cloth-config) · [playerAnimator](https://modrinth.com/mod/playeranimator)

Install the matching Swing Guard JAR alongside these dependencies. In multiplayer, the server handles guarding and clients with the add-on can display the cooldown bar.

[Technical guide](docs/TECHNICAL.md) · [Changelog](CHANGELOG.md) · [Report an issue](https://github.com/U15383319/bettercombat-swing-guard/issues)

## Credits

Better Combat Swing Guard is developed by **Gvxwsur**. Thanks to **Daedelus**, **Malfu**, **KosmX**, and **Gecko** for Better Combat. [Better Combat project](https://github.com/ZsoltMolnarrr/BetterCombat)

## License

This add-on is licensed under the GNU Lesser General Public License v3.0 or later (`LGPL-3.0-or-later`). See the [LGPLv3 text](LICENSE) and the [GPLv3 terms it incorporates](docs/GPL-3.0.txt).
