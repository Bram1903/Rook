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

Rook simulates what a vanilla client could have done in the player's situation, latency included, and compares that with
what the client did. Anything impossible is cancelled or set back before the server handles it.

## What it stops

| | Cheats |
|:---|:---|
| **Movement** | Fly, speed, step, phase, velocity, NoSlow, NoFall, timer |
| **Combat** | Reach, killaura, hits through walls, backtrack, fake lag |
| **Blocks** | Scaffold, nuker, fast break |
| **Inventory** | Auto totem, chest stealer, inventory move |
| **Mods** | Freecam and any other mod you want to block |

Players who keep flagging also deal less damage, take more and lose reach for a while, without a ban. Rook records
everyone, so your staff can watch back in the game what somebody did.

Rook only detects what is impossible in vanilla. Triggerbots, aim assist and auto clickers mostly stay within what a
real player can do. If those are a problem on your server, run [Polar](https://polar.top) alongside Rook. Polar is a paid
anticheat that detects them, and Rook's author is also one of its developers.

## Installation

You need Paper or Folia 1.21.11 or newer and Java 25. Players can join with Minecraft 1.21.4 or newer. ViaVersion and
ViaBackwards are supported, and Bedrock players who join through Geyser are not checked.

1. Download Rook from [Modrinth](https://modrinth.com/plugin/rook) or
   [GitHub](https://github.com/Bram1903/Rook/releases), or install
   [RookLoader](https://github.com/Bram1903/Rook/releases/download/loader-1.0.0/Rook-Loader-1.0.0.jar) instead to get
   updates automatically.
2. Put the jar in the `plugins` folder and restart the server.
3. Rook now stops cheats, but bans nobody. To turn on bans, set `checks.punish` to `true` in `config.yml`.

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
