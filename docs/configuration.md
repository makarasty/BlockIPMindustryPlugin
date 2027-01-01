# Configuration

All settings are in one file, `config/mods/blockip/config.json`. BlockIP creates it with the defaults below on the first start. This page shows the whole file and explains every setting.

## Changing a setting

1. Edit `config.json`.
2. Type `blockipreload` in the server console, or restart the server. Until then the old values stay in use.

Reload before you use a console command that changes a list, such as `addcountry` or `adduuid`. These commands write the settings the server has in memory to the file, so an edit you have not reloaded is lost.

## The default file

```json
{
  "blockedCountries": [],
  "ipWhiteList": [],
  "uuidWhiteList": [],
  "kickText": "Your country is blocked on this server.",
  "vpnMode": "auto",
  "vpnMinPlayers": 10,
  "vpnBurstJoins": 8,
  "vpnBurstSeconds": 60,
  "vpnBurstHoldMinutes": 10,
  "vpnChallenge": true,
  "challengeSeconds": 30,
  "challengePassHours": 24,
  "challengeTitle": "Quick check",
  "challengeText": "Press the button that says [accent]{word}[] to play.",
  "challengeFailText": "Wrong button, or no answer in time.",
  "vpnLists": [
    "https://raw.githubusercontent.com/X4BNet/lists_vpn/main/output/datacenter/ipv4.txt",
    "https://raw.githubusercontent.com/X4BNet/lists_vpn/main/output/vpn/ipv4.txt",
    "https://raw.githubusercontent.com/firehol/blocklist-ipsets/master/socks_proxy_30d.ipset"
  ],
  "vpnListRefreshHours": 24,
  "vpnKickText": "VPN and hosting connections are not allowed on this server.",
  "maxPlayersPerIp": 2,
  "duplicateKickText": "Too many players are connected from your address.",
  "maxConnectionsPerIp": 4,
  "connectionWindowMs": 1000,
  "blockSeconds": 60,
  "voteCommands": ["votekick", "vote", "evotekick", "evote", "rtv", "votemap"],
  "voteStartMinutes": 20,
  "voteCastMinutes": 10,
  "voteMinActiveMinutes": 30,
  "voteMaxSuspicion": 50,
  "trustedTargetShare": 0.4,
  "voteRefusedText": "[scarlet]You cannot vote yet:[] play a while on this server first.",
  "trustedMinutes": 120,
  "trustedDays": 2,
  "trustFolder": "",
  "coordinatedCommands": 3,
  "coordinatedSeconds": 3,
  "raidJoins": 6,
  "raidJoinSeconds": 30,
  "raidNewJoins": 12,
  "raidHoldMinutes": 10,
  "raidChallengeSeconds": 90,
  "doorCheck": true,
  "raidMaxUnchecked": 10,
  "raidMoveText": "[scarlet]Anti-bot check:[] walk a few steps with your unit, and a button will appear. Press the one it asks for.",
  "chatFloodSenders": 3,
  "chatFloodRaidSenders": 5,
  "chatFloodSeconds": 10
}
```

## Countries and whitelists

How these work: [joining.md](joining.md#countries).

| Setting | Default | Meaning |
| :--- | :--- | :--- |
| `blockedCountries` | empty | Two-letter ISO 3166 country codes to block, for example `["CN", "RU"]`. Small letters work too. |
| `ipWhiteList` | empty | Addresses that skip the flood limit and all join checks, for example `["203.0.113.7"]`. Exact addresses only, no ranges. The vote gate and chat rules still apply to their players. |
| `uuidWhiteList` | empty | Uuids that skip the country, VPN and players-per-address checks, raid mode, the vote gate and the chat rules. The flood limit and blocks on their address still apply. |
| `kickText` | see above | Shown to a player from a blocked country. |

## VPN

How these work: [joining.md](joining.md#hosting-and-vpn-addresses).

| Setting | Default | Meaning |
| :--- | :--- | :--- |
| `vpnMode` | `auto` | `off`, `auto` or `always`. `no` and `false` also mean `off`. `on`, `yes` and `true` also mean `always`. Any other value means `auto`. |
| `vpnMinPlayers` | 10 | In `auto`: VPN players are stopped while at least this many players are in game. |
| `vpnBurstJoins` | 8 | In `auto`: VPN joins from this many different addresses within `vpnBurstSeconds` start attack mode. |
| `vpnBurstSeconds` | 60 | The time in which a burst is counted, in seconds. |
| `vpnBurstHoldMinutes` | 10 | How long attack mode lasts, in minutes. |
| `vpnLists` | two X4BNet lists and a FireHOL list of public SOCKS proxies | Where the VPN list comes from: `http://`, `https://` or `file:` addresses of text files with one `a.b.c.d/nn` network per line. Text after `#` is ignored. |
| `vpnListRefreshHours` | 24 | The list is downloaded again when it is older than this many hours. |
| `vpnKickText` | see above | Shown to a player refused for a VPN or hosting address. |

## Challenge

How these work: [joining.md](joining.md#the-button-challenge).

| Setting | Default | Meaning |
| :--- | :--- | :--- |
| `vpnChallenge` | `true` | Ask a VPN player to press a button instead of refusing them. In attack mode only admins and trusted players get the button. Flagged uuids and raid mode use the challenge even when this is `false`. |
| `challengeSeconds` | 30 | Time to press the button. Less than 5 counts as 5. |
| `challengePassHours` | 24 | How long a player who passed is not asked again from the same address. |
| `challengeTitle` | see above | The title of the menu. |
| `challengeText` | see above | The text of the menu. `{word}` is replaced by the word to press, so keep it in your own text. |
| `challengeFailText` | see above | Shown to a player who failed. |

Keep `challengeSeconds` and `raidChallengeSeconds` at 120 or less. A challenge still open 5 minutes after it began is dropped without a result, and the player stays in game unchecked. For a player challenged at join, the time spent loading the map (up to 3 minutes) is part of these 5 minutes.

## Limits per address

How these work: [joining.md](joining.md#at-accept-connection-floods).

| Setting | Default | Meaning |
| :--- | :--- | :--- |
| `maxPlayersPerIp` | 2 | Players one address may have on the server at a time. |
| `duplicateKickText` | see above | Shown to a player over that limit. |
| `maxConnectionsPerIp` | 4 | Connections one address may open within `connectionWindowMs`. One more blocks it, and so do more than eight times as many in a minute. |
| `connectionWindowMs` | 1000 | The time in which connections are counted, in milliseconds. |
| `blockSeconds` | 60 | How long a blocked address is refused, in seconds. Used for floods, countries, refused VPN addresses and failed challenges from VPN addresses. |

## Votes

How these work: [votes.md](votes.md).

| Setting | Default | Meaning |
| :--- | :--- | :--- |
| `voteCommands` | six commands | The commands the vote gate covers, without the slash. Names that are not registered are ignored. |
| `voteStartMinutes` | 20 | Active minutes needed to start a kick. |
| `voteCastMinutes` | 10 | Active minutes needed to cast a vote or start any other vote. |
| `voteMaxSuspicion` | 50 | A [suspicion score](raids.md#suspicion-score) this high or higher keeps a player out of votes. |
| `trustedTargetShare` | 0.4 | A kick of a trusted player needs this share of the active players voting yes, and three votes at least. |
| `voteRefusedText` | see above | Shown to a player whose vote is refused. |
| `coordinatedCommands` | 3 | The same vote command from this many suspicious players within `coordinatedSeconds` starts raid mode. |
| `coordinatedSeconds` | 3 | The time for that, in seconds. |

## Trust

How these work: [raids.md](raids.md#trust-levels).

| Setting | Default | Meaning |
| :--- | :--- | :--- |
| `voteMinActiveMinutes` | 30 | Under this many active minutes a player is low trust: challenged by raid mode and counted for chat floods. It does not decide who may vote. |
| `trustedMinutes` | 120 | Active minutes a player needs to be trusted. |
| `trustedDays` | 2 | Days those minutes must be spread over. Also how many days the softer rules after a first install last. |
| `trustFolder` | empty | For several servers on one machine: the folder that holds them, for example `/srv/mindustry` for `/srv/mindustry/pvp/config/...` and `/srv/mindustry/hub/config/...`. Someone with `voteMinActiveMinutes` on one of them is then low trust on none. Read at the start, every few minutes and by `blockipreload`. |

## Raid mode

How these work: [raids.md](raids.md#what-turns-raid-mode-on).

| Setting | Default | Meaning |
| :--- | :--- | :--- |
| `raidJoins` | 6 | Joins of players not yet trusted, from this many addresses within `raidJoinSeconds`, start raid mode if they look scripted. |
| `raidJoinSeconds` | 30 | The time for both kinds of join burst, in seconds. |
| `raidNewJoins` | 12 | Joins of uuids with no trust record, from this many addresses within `raidJoinSeconds`, start raid mode without looking scripted. |
| `raidHoldMinutes` | 10 | How long raid mode stays on after its last trigger, in minutes. |
| `raidChallengeSeconds` | 90 | Time to walk and press the button. Less than 15 counts as 15. See the note under [Challenge](#challenge). |
| `doorCheck` | `true` | During a burst of connections or raid mode, low-trust players reconnect once, by themselves, before they get the map. See [the door](raids.md#the-door). |
| `raidMaxUnchecked` | 10 | Players being checked at once in raid mode. Half of it for those who look like the burst. |
| `raidMoveText` | see above | Tells a player to walk first. Shown in chat and on screen. |

## Chat

How these work: [raids.md](raids.md#chat-floods).

| Setting | Default | Meaning |
| :--- | :--- | :--- |
| `chatFloodSenders` | 3 | The same line from this many low-trust players who do not play is dropped. |
| `chatFloodRaidSenders` | 5 | From this many, raid mode starts. |
| `chatFloodSeconds` | 10 | The time for both, in seconds. |

Lines of up to three characters need twice as many senders.

## What 0 means

| Setting at 0 | Effect |
| :--- | :--- |
| `vpnMinPlayers` | The busy-server rule is off. |
| `vpnBurstJoins` | Attack mode is off. |
| `vpnListRefreshHours` | The list is downloaded at every start and not again while the server runs. |
| `challengePassHours` | A pass is not remembered. |
| `maxPlayersPerIp` | No limit. |
| `maxConnectionsPerIp` | The flood limit is off. Blocks for other reasons still work. |
| `blockSeconds` | No blocks. Connections over the limit are still closed one by one. |
| `voteStartMinutes`, `voteCastMinutes` | No active minutes are needed. |
| `voteMinActiveMinutes` | Only flagged uuids are low trust. |
| `voteMaxSuspicion` | Nobody but admins and whitelisted uuids can vote. To switch this rule off, use 101. |
| `trustedTargetShare` | Three yes votes are still needed. |
| `coordinatedCommands` | Coordinated votes do not start raid mode. |
| `raidJoins` | Scripted join bursts do not start raid mode, and nobody gets suspicion points for a burst. `raidNewJoins` still works. |
| `raidNewJoins` | Bursts of new uuids do not start raid mode. |
| `raidMaxUnchecked` | No limit. |
| `raidHoldMinutes` | Raid mode ends as soon as it starts, unless you turned it on by hand. Use at least 1. |
| `chatFloodSenders` | All chat flood rules are off, `chatFloodRaidSenders` too. |
| `chatFloodRaidSenders` | Chat floods are dropped but do not start raid mode. |

## Texts and languages

- Every text a player reads (the settings that end in `Text`, and `challengeTitle`) is shown in Ukrainian or Russian if the player's game uses that language, and in English to everyone else.
- Only the default texts are translated. A text you change is shown as you wrote it, to everyone.
- The words on the challenge buttons are always English.
- Colour tags such as `[scarlet]` work as usual in Mindustry.

## Files from older versions

- When a setting is missing from the file, BlockIP adds it with its default the next time it loads the file. Your own values stay.
- The whole file is written again at that moment, so comments and settings BlockIP does not know are removed.
- A setting written as `null` gets its default.
- A file that cannot be read is kept as a backup and replaced by the defaults. See [troubleshooting.md](troubleshooting.md#my-settings-are-gone-configjson-was-reset).
