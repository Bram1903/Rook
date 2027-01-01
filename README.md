<div align="center">

<h1>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/rook-dark.png">
    <source media="(prefers-color-scheme: light)" srcset=".github/assets/rook-light.png">
    <img src=".github/assets/rook-light.png" width="44" height="44" align="absmiddle" alt="">
  </picture> Rook
</h1>

**A free anticheat for Paper and Folia. If a vanilla client couldn't have done it, Rook stops it.**

[Website](https://rook.ac) | [Wiki](https://github.com/Bram1903/Rook/wiki) | [Discord](https://discord.rook.ac) |
[Modrinth](https://modrinth.com/plugin/rook) | [Releases](https://github.com/Bram1903/Rook/releases)

[![Release](https://img.shields.io/github/v/release/Bram1903/Rook?label=release&color=e39a2d)](https://github.com/Bram1903/Rook/releases)
[![Maven Central](https://img.shields.io/maven-central/v/ac.rook/rook-api?label=rook-api&color=e39a2d)](https://central.sonatype.com/artifact/ac.rook/rook-api)
[![Servers](https://img.shields.io/bstats/servers/34439?label=servers&color=e39a2d)](https://bstats.org/plugin/bukkit/Rook/34439)

<img src=".github/assets/alerts.webp" width="820" alt="A player turns on fly and speed, gets set back, and Rook's alerts fill the chat">

</div>

Rook simulates Minecraft's movement for every player, including elytra, boats, horses and knockback. If someone moves in
a way the game can't, Rook sets them back.

The other checks also look for things the game can't do, like hitting someone from too far away, breaking a block too
fast or walking with your inventory open. How someone aims or clicks doesn't matter.

Everyone is checked against what was on their own screen at that moment, so high ping doesn't get anyone flagged.

## Features

- Full movement simulation
- Reach, fast break, inventory, timer and packet checks
- Lag compensation, with limits so nobody can abuse it
- Players who keep flagging deal less damage and lose reach, even if you don't ban
- Recordings of every player, which you can watch back in the game
- Alerts, a staff GUI, Discord webhooks and an API

## Rook and Polar

Rook is a solid base for any server. If yours is competitive, add [Polar](https://polar.top) to catch triggerbots, aim
assist and good scaffolds. Rook can't see those, because they don't do anything a real player couldn't.

Polar is a paid anticheat, and Rook was built to run alongside it. Rook's author is also one of Polar's developers.

## Installation

You need Paper or Folia 1.21.11 or newer and Java 25. Players can join on Minecraft 1.21.4 or newer.

1. Download Rook from [Modrinth](https://modrinth.com/plugin/rook) or
   [GitHub](https://github.com/Bram1903/Rook/releases).
2. Put the jar in your `plugins` folder and restart the server.

Rook works right away, but it doesn't ban anyone until you set `checks.punish` to `true` in `config.yml`.

If you don't want to update Rook yourself, install
[RookLoader](https://github.com/Bram1903/Rook/releases/download/loader-1.0.0/Rook-Loader-1.0.0.jar) instead. It downloads
the latest version every time your server starts.

ViaVersion and ViaBackwards work. Bedrock players who join through Geyser aren't checked.

The [wiki](https://github.com/Bram1903/Rook/wiki) has every [setting](https://github.com/Bram1903/Rook/wiki/Settings),
[check](https://github.com/Bram1903/Rook/wiki/Checks) and
[command](https://github.com/Bram1903/Rook/wiki/Commands-and-Permissions), and the
[API](https://github.com/Bram1903/Rook/wiki/API) for your own plugins.

<details>
<summary>Ready-made configs</summary>

| Config | Description |
|---|---|
| Default | Built in, nothing to install |
| [Aggressive](configs/aggressive/checks.yml) | Bans sooner and for more checks |

To use Aggressive, replace `plugins/Rook/checks.yml` with it, set `checks.punish` to `true` in `config.yml` and run
`/rook reload`.

</details>

## Support

Look in the [FAQ](https://github.com/Bram1903/Rook/wiki/FAQ) first, or ask in **#community-help** on
[Discord](https://discord.rook.ac).

Report bugs and [false flags](https://github.com/Bram1903/Rook/wiki/Reporting-a-False-Flag) in the
[issue tracker](https://github.com/Bram1903/Rook/issues). The form says how to add a recording, and how to keep it
private.

Report bypasses and exploits privately, as described in [SECURITY.md](SECURITY.md).

Rook is developed in spare time, so a response can take a while.

## Contributing

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) first, and open an issue before you work on anything
larger than a small fix.

## License

Rook is source available, not open source. It is licensed under the [PolyForm Internal Use License 1.0.0](LICENSE) with
[additional permissions](LICENSE-ADDITIONAL.md). You may run and modify it on your own servers, including commercial
ones. You may not sell it or publish a modified version. The API is [MIT licensed](rook-api/LICENSE).

Rook sends anonymous usage statistics to [bStats](https://bstats.org/plugin/bukkit/Rook/34439). You can turn this off in
`plugins/bStats/config.yml`.

<sub>Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.</sub>
