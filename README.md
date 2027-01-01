<h1>
<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/readme/hero.dark.svg">
  <img alt="BlockIP. Bots stay out, players stay in. Anti-raid plugin for Mindustry servers, with the menu that asks a newcomer to press a word." src="docs/readme/hero.light.svg" width="838">
</picture>
</h1>

Keeps join bots, VPN floods and vote-kick raids off your Mindustry server. One jar, works from the first start, and real players hardly notice it.

**To install:** [download the jar](https://github.com/makarasty/BlockIPMindustryPlugin/releases/latest), put it into `config/mods` and restart the server. [Step by step](#install)

[Commands](docs/commands.md) · [Settings](docs/configuration.md) · [Troubleshooting](docs/troubleshooting.md) · [Updating](docs/updating.md)

<img alt="A Mindustry base. Twelve players named vx and a number join, raid mode turns on, and 90 seconds later all twelve are disconnected." src="docs/readme/raid.webp" width="838">

Twelve bots join, raid mode turns on by itself, and 90 seconds later all twelve are out. The regular on the screen just keeps playing.

| What comes at your server | What BlockIP does |
| :--- | :--- |
| A flood of connections from one address | Closes them before the game does any work for them |
| Bots on VPN and hosting addresses | Shows a menu with a word to press. A person passes in a second, a join bot does not |
| A raid from home addresses no list knows | Sees the burst, turns raid mode on, and every newcomer has to walk and press a button |
| A flood of bots with new names and addresses | Checks them before the map is sent. A game client reconnects once by itself, a bot does not |
| Bots that vote-kick your players | Lets only people who really played here vote |
| The same spam line from many newcomers | Drops it from the third one on |
| Players from countries you block | Kicks them before they join |

## What a newcomer sees

Walk a few steps, press the right word, play on. Once per raid.

<img alt="A newcomer reads the anti-bot message, walks a few steps, presses the button that says tiger and plays on." src="docs/readme/check.webp" width="838">

## Chat spam

The same line from several newcomers stops at the second one, and five of them turn raid mode on. Regulars keep chatting.

<img alt="Five bots join and post the same line. Two lines appear, the other three do not, and a regular player's message still goes through." src="docs/readme/spam.webp" width="838">

All three clips are real footage from a local test server with made-up players.

## Install

You need a Mindustry **v8** server (build 149 or newer) on Java 17 or newer. A **v7** server (builds 145 and 146) does not load it, so stay with [v0.2](https://github.com/makarasty/BlockIPMindustryPlugin/releases/tag/v0.2) there. BlockIP needs no other plugin.

1. Download `BlockIPMindustryPlugin.jar` from the [latest release](https://github.com/makarasty/BlockIPMindustryPlugin/releases/latest) and put it into the server's `config/mods` folder.
2. Restart the server. The log says `BlockIp loaded.`
3. Type `blockipstats` in the server console to see that it works.

That is enough, the defaults protect the server from the first start. A warning about a missing `MaxMind DB file` is fine: that file is only for [blocking countries](docs/joining.md#countries), which is optional.

Two things to know on the first day:

- Nobody has playtime on record yet, and voting takes 10 active minutes, starting a kick 20. `adduuid <uuid>` lets a regular vote at once.
- At most two players may play from one address. `addwhitelist <ip>` lifts that for a family or a dorm.

Updating from an older version, or already using BotEradicator? See [updating.md](docs/updating.md).

## Everyday commands

Typed in the server console. [Full list](docs/commands.md).

| Command | What it does |
| :--- | :--- |
| `blockipstats` | What the plugin is doing now |
| `blockipinfo <name>` | What it knows about a player, and why they can or cannot vote |
| `blockipraid on` / `off` | Raid mode by hand |
| `blockipunflag <uuid>` | Forgives a player who failed a check |
| `adduuid <uuid>` / `addwhitelist <ip>` | Lets a player or an address past the checks |
| `blockipreload` | Reads `config.json` again after you edit it |

The same raid in the server console:

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/readme/console.dark.svg">
  <img alt="Server console: raid mode on, the output of blockipstats with 12 challenges waiting, and blockipinfo with a suspicion score of 65 for one bot." src="docs/readme/console.light.svg" width="838">
</picture>

## How it works

**Every connection:**

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/readme/join.dark.svg">
  <img alt="Flood limit, players per address, VPN list, country, then the player is in game and can vote after 10 minutes of play." src="docs/readme/join.light.svg" width="838">
</picture>

**A raid:**

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/readme/raid.dark.svg">
  <img alt="Six look-alike joins in 30 seconds turn raid mode on. Newcomers walk and press a button. Who does not answer in 90 seconds is kicked. After 10 calm minutes raid mode ends." src="docs/readme/raid.light.svg" width="838">
</picture>

Every rule and number: [connections](docs/joining.md) · [trust and raid mode](docs/raids.md) · [votes](docs/votes.md) · [settings](docs/configuration.md)

No bot check is perfect: a bot written for your server can read the word from the menu. So BlockIP also looks at who really plays.

## Works with

| | How |
| :--- | :--- |
| Mindustry | v8. Started on builds 149, 155.4, 159.7 and 160.9 |
| No other plugins | Everything on this page works, including votes with the game's own `/votekick` and `/vote` |
| [Essentials](https://github.com/Kieaer/Essentials) by Kieaer | Runs beside it. Its own votes get only a part of the protection, see [Essentials votes](docs/votes.md#essentials-votes). If you turned on its VPN rule (`rules.vpn`), turn it off, or it kicks the VPN players BlockIP lets in |
| [My fork of Essentials](https://github.com/makarasty/Essentials) | Optional. Adds `/votemap` and `/rtv`, and asks BlockIP who may vote |
| [BotEradicator](https://github.com/TheRadioactiveBanana/BotEradicator) | A plugin by another author against bots and floods. BlockIP does that job too, so use one of them, not both |
| Player languages | English, Ukrainian and Russian, picked by the player's client |

## Build it yourself

You need JDK 17 or 21.

```bash
./gradlew test jar
```

The plugin is then in `build/libs/BlockIPMindustryPlugin.jar`.

## License and data

The code is under the [MIT license](LICENSE).

- VPN and hosting lists: [X4BNet/lists_vpn](https://github.com/X4BNet/lists_vpn).
- Public SOCKS proxies: [FireHOL blocklist-ipsets](https://github.com/firehol/blocklist-ipsets).
- If you use GeoLite2: this product includes GeoLite Data created by MaxMind, available from https://www.maxmind.com.
- If you use DB-IP: [IP Geolocation by DB-IP](https://db-ip.com), CC BY 4.0.
