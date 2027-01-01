# Troubleshooting

Find the problem in the headings below. Start with `blockipstats`, which shows the state of the plugin, and `blockipinfo <name>`, which shows how BlockIP sees one player. Both are explained in [commands.md](commands.md).

## A regular gets the button challenge

Type `blockipinfo` with their name or uuid and compare:

| What you see | Why they are asked | What to do |
| :--- | :--- | :--- |
| `flagged` | They failed a challenge before. A game crash or a kick during a challenge counts too. | Passing once clears it. Or run `blockipunflag <uuid>`. |
| `VPN/hosting` in the score | Their address is on the VPN list, and the server is busy or `vpnMode` is `always`. | They are asked once per `challengePassHours` from one address. A new address or a server restart means a new question. |
| `low trust`, and raid mode is on | They have under `voteMinActiveMinutes` (30) active minutes. | They pass once per raid. |

To let one person skip all of this, use `adduuid <uuid>`.

## A player is kicked when joining

| The player reads | Reason | What to do |
| :--- | :--- | :--- |
| "Your country is blocked on this server." | Country in `blockedCountries` | `removecountry`, or `adduuid` for one player |
| "VPN and hosting connections are not allowed on this server." | VPN address in attack mode, or with `vpnChallenge` off. Also the same uuid joining twice at once | Wait for attack mode to end, or `adduuid` |
| "Too many players are connected from your address." | More than `maxPlayersPerIp` players from one address | Raise `maxPlayersPerIp`, or `addwhitelist` the shared address |
| "Wrong button, or no answer in time." | Failed challenge. Also the same uuid joining twice at once | Join again and press the right button |
| "Too many players are joining at once. Try again in a minute." | A raid is on and `raidMaxUnchecked` players are being checked already, or too many maps were sent just now, and their game has tried for a while | Try again |
| No message, the connection just closes | The address is blocked at accept | Wait `blockSeconds` (60), or `addwhitelist` the address, which works at once |

These are the English default texts. Ukrainian and Russian players see them [translated](configuration.md#texts-and-languages).

## A VPN player is kicked although BlockIP lets VPNs in

If you use Essentials: it has a VPN rule of its own. If you turned it on, set `rules.vpn` to `false` in `config/mods/Essentials/config/config_protect.yaml`. Otherwise Essentials kicks the VPN players BlockIP lets in or challenges.

## Can I run BotEradicator too?

Better not. It is a plugin by another author that filters the same connections, and the two get in each other's way. BlockIP does its job, so remove `BotEradicator.jar`.

## Nobody can vote on a new install

BlockIP counts active minutes from the day it is installed, so at first every player has none.

- Casting a vote takes `voteCastMinutes` (10) active minutes and starting a kick takes `voteStartMinutes` (20). Idling does not count.
- Admins can always vote.
- Put your known regulars on the whitelist with `adduuid <uuid>`. They can vote at once and count as trusted.
- If you want other limits, change the two settings in [configuration.md](configuration.md#votes).

### Players can vote, but kicks never pass

After the first `trustedDays` days (2) every kick needs a yes vote from a trusted player or an admin. Before that only a kick of a trusted player does. The counter shows at most 1 until then.

- Check with `blockipinfo` whether any regular is `trusted`.
- On a server where players stay for short sessions, 120 active minutes can take a while. Lower `trustedMinutes` or use `adduuid`.
- With my fork of Essentials the same holds for its votes: a trusted player has to start them. See [votes.md](votes.md#essentials-votes).

### A regular cannot vote

`blockipinfo` shows the reason after `vote: refused,`.

| Reason | Meaning |
| :--- | :--- |
| `challenge pending` | They have to pass the button challenge first. |
| `no client snapshot` | Their client has not sent any game updates yet. Wait a few seconds. |
| `not trusted (raid mode)` | A raid has locked votes. `blockipraid off` ends it. |
| `4 of 10 active min` | They have not played enough yet. |
| `suspicion 60` | Their score is too high. The parts are listed beside it, often `flagged`. |

If it says `allowed`, one of these may be the reason:

- Starting a kick takes more minutes than casting a vote.
- A player who joined after a vote began cannot vote in it.
- Votes of my Essentials fork need a trusted player to start them.

## Raid mode started and there is no raid

- `blockipstats` shows the reason. End it with `blockipraid off`.
- `new uuid burst` can be real: a post that brings a dozen new players within `raidJoinSeconds` looks the same. Raise `raidNewJoins` before you advertise.
- `join burst` can happen when friends with identical clients join together. Raise `raidJoins`.

## Country blocking does nothing: no ip.mmdb

The log says `MaxMind DB file not found at: ...` and `blockipstats` says `GeoIP database missing`. The rest of the plugin works without the database.

- The file must be named exactly `ip.mmdb`.
- It must be in `config/mods/blockip/`. The log line shows the full path.
- Run `blockipreload` after placing it.
- How to get the file: [Countries](joining.md#countries).

If the file is there and `blockipreload` prints `Error reloading config` with `InvalidDatabaseException`, the file is damaged or is not a MaxMind database. Your settings are loaded, but the VPN list was not refreshed. Replace the file and reload again.

## VPN list download failed

The log says `BlockIp: VPN list download failed, keeping the cached copy` and the cause.

- If an older copy exists, it stays in use and nothing else changes.
- If this was the first download, there is no list and no address counts as a VPN. `blockipstats` then shows `0 ranges`.
- BlockIP tries again after `vpnListRefreshHours` (24). To try sooner, run `blockipreload` when the network works, or restart the server.
- If the server cannot reach GitHub, download the lists elsewhere and point `vpnLists` to the files with `file:` addresses.
- `sent no IPv4 networks` means the source answered with something that is not a list. Check the addresses in `vpnLists` and reload.
- `the list covers <n>% of all addresses` means the list is broken: more than a quarter of all addresses would count as a VPN.

## Changes to config.json do nothing

- Run `blockipreload` or restart the server after each edit.
- If your edit disappeared, a command such as `addcountry` or `adduuid` was used before the reload and wrote the old settings back. Edit the file again and reload first.

## My settings are gone: config.json was reset

If `config.json` cannot be read, for example because of a missing bracket or a word where a number belongs, BlockIP does this:

1. It writes `Failed to parse config, creating backup and resetting` to the log, with the cause.
2. It moves your file to `config_backup_<time>.json` in the same folder.
3. It starts with the default settings and writes a new `config.json`.

To get your settings back, fix the mistake in the backup, copy it over `config.json` and run `blockipreload`. Until then the whitelists and blocked countries are empty.

A completely empty `config.json` is handled the same way.

## Trust is gone after a restart

If the trust file cannot be read, the log says `the trust file did not read back` and names the copy, `trust.txt.bad-<time>`. The server starts with no trust, as after a first install.

To restore it, stop the server, repair the copy or take one from your own backup, save it as `trust.txt` in `config/mods/blockip/` and start the server. Doing this while the server runs has no effect, because the server writes its own data over it at shutdown.

## IPv6

- Country blocking works for IPv6.
- The VPN list has IPv4 networks only, so IPv6 addresses are never treated as a VPN.
- The flood and player limits count a whole /64 network as one address.
- `addwhitelist` accepts IPv4 only. Add an IPv6 address to `ipWhiteList` in `config.json` by hand and run `blockipreload`.
- Write an IPv6 address exactly as the server log shows it. The server writes all eight groups and does not shorten zeros to `::`, and a shortened address does not match.

## Log lines and what they mean

`<...>` stands for a value.

### Normal messages

| Log line | Meaning |
| :--- | :--- |
| `BlockIp loaded.` | The settings were loaded at startup. |
| `BlockIp: VPN list holds <n> ranges` | The VPN list is ready. |
| `BlockIp: <address> opened more than <n> connections in <n>s, blocked for <n>s` | Connection flood from one address. |
| `BlockIp: kicked <address> (country), blocked for <n>s` | Blocked country. |
| `BlockIp: kicked <address> (VPN, always), blocked for <n>s` | VPN address, `vpnMode` is `always` and `vpnChallenge` is off. |
| `BlockIp: kicked <address> (VPN, attack), blocked for <n>s` | VPN address during attack mode. |
| `BlockIp: <n> VPN joins within <n>s, refusing VPN connections for <n> min; kicked <n> who had just joined` | Attack mode started. |
| `BlockIp: no VPN burst for <n> min, VPN connections follow the normal rules again` | Attack mode ended. |
| `BlockIp: raid mode on (<reason>) ...` | Raid mode started. The line says for how long, who may vote and how many players in game were challenged. |
| `BlockIp: join burst during raid mode (<reason>): only trusted players vote now` | A scripted join burst locked votes in a running raid. |
| `BlockIp: raid mode off` | Raid mode ended. |
| `BlockIp: last minute refused <n> connections at accept, kicked ...` | Summary of the last minute: refused connections, kicks by country, VPN and duplicate address, and challenges. Not printed for a quiet minute. |
| `BlockIp: door closed for <n> min ...` | Many new players connected at once, see [the door](raids.md#the-door). |
| `BlockIp: last minute at the door: ...` | How many were told to reconnect, refused as proxies, or refused because too many were being checked. |
| `BlockIp: last minute refused <n> votes, dropped ...` | Summary of refused votes and dropped chat lines. |

Single challenge failures and single refused votes have no line of their own, only the summary.

### Warnings and errors

| Log line | Meaning | What to do |
| :--- | :--- | :--- |
| `NoClassDefFoundError` with `com/maxmind` | A jar built without the bundled library | Use the jar from the release or from `gradlew jar`, not a bare class build |
| `MaxMind DB file not found at: <path>` | No country database | See [above](#country-blocking-does-nothing-no-ipmmdb) |
| `BlockIp: GeoIP lookup failed for <address>` | One address could not be looked up. It was let through | If it repeats, replace `ip.mmdb` |
| `BlockIp: VPN list download failed, keeping the cached copy: <cause>` | No new VPN list | See [above](#vpn-list-download-failed) |
| `BlockIp: could not load the VPN list` | The saved list could not be read | Run `blockipreload` |
| `Failed to parse config, creating backup and resetting` | `config.json` is broken | See [above](#my-settings-are-gone-configjson-was-reset) |
| `Failed to save config` | `config.json` could not be written | Check disk space and file permissions |
| `BlockIp: Critical error loading config`, `Error reloading config` | Something else went wrong while loading. The cause follows | Often a damaged `ip.mmdb` |
| `BlockIp: the trust file did not read back ...` | Trust was reset | See [above](#trust-is-gone-after-a-restart) |
| `BlockIp: could not save the trust file` | Trust could not be written. It is tried again at the next save | Check disk space and file permissions |
| `BlockIp: connect filter failed, letting <address> through` | The flood check had an error, so the connection was let in | Report it with the full log |
| `BlockIp: vanilla's vote session is not readable ...` | This Mindustry version is not fully supported. A vanilla kick needs a trusted player to start it (in the first `trustedDays` days only a kick of a trusted player does) | Use a server build the plugin supports |
| `BlockIp: cannot reach command runners ...`, `BlockIp: could not guard commands` | The vote gate and the command lock during a challenge do not work | Use a server build the plugin supports |
| `BlockIp: could not hold a kick vote` | One kick vote was counted by the vanilla rules | Report it with the full log |
