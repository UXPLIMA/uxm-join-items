<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmJoinItems: the lobby hotbar, handed out on join" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-join-items/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-join-items%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-join-items/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-join-items/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia 26.2+" src="https://img.shields.io/badge/Paper%20%7C%20Folia-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmJoinItems** hands players the items a lobby hotbar needs, such as a server selector or a cosmetics opener,
when they join, join for the first time, respawn or change world. Each item can be locked in place, limited to
regions, held back while another plugin says the player is busy, and runs actions on a left or right click. Every
item and line a player reads is a plain file, in seven languages.

One jar, nothing else required. WorldGuard, the uxmEssentials guard and PlaceholderAPI are used when present.

**[Download](https://github.com/UXPLIMA/uxm-join-items/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmjoinitems)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-join-items/issues)**

## What it does

### One file per item

<img src="docs/images/selector.jpg" alt="The inventory with the server selector compass hovered, describing every game the network runs" width="100%">

`items/<id>.conf` holds one item: its material, slot, name, lore and look, the events that hand it out and what a
click does. A server selector, a cosmetics opener and a lobby clock ship as examples. An item whose slot is taken
is not forced in.

### Stays where it is

A locked item cannot be moved, dragged, swapped, dropped or placed, and stays out of death drops. A cooldown keeps a
held button from firing every tick.

### Does what a lobby needs

A click runs action lines such as a message, a title, a sound or a command, plus `[server] <name>`, which sends the
player through BungeeCord, Waterfall or Velocity, and `[menu] <command>`, which opens another plugin's window. Each
event file runs its own actions after the items are placed.

### Only where it belongs

An item can be given only inside named WorldGuard or uxmEssentials regions, and held back while a PlaceholderAPI text
says the player is busy, such as in a minigame.

## Install

Download `uxmJoinItems-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-join-items/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/` and start the server. Paper or Folia 26.2 or later, Java 25.
More in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmjoinitems).

## Build

```sh
./gradlew build       # format check, static analysis, the shaded jar and its check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0
