# Updating

Your settings, whitelists and blocked countries survive an update. New settings are added to `config.json` with their defaults the first time the new version starts.

## From v0.2 or v0.1

You need a Mindustry **v8** server (build 149 or newer). On v7 (builds 145 and 146) stay with v0.2: the server does not load the new version and runs without BlockIP.

1. Stop the server.
2. Copy `config/mods/blockip/` somewhere, in case you want to go back.
3. Replace `BlockIPMindustryPlugin.jar` in `config/mods` with the new one.
4. If you use the BotEradicator plugin, delete `BotEradicator.jar`. BlockIP does its job now.
5. If you use Essentials and turned on its VPN rule, set `rules.vpn: false` in `config/mods/Essentials/config/config_protect.yaml`.
6. Start the server and type `blockipstats`.

`ip.mmdb` stays where it is and keeps working. The copy that came with v0.2 is from February 2025, so a [fresh one](../README.md#country-blocking) is a good idea.

### What changes for your players

v0.2 only blocked countries. These are new and on by default:

| New | Default | To turn it off |
| :--- | :--- | :--- |
| Connections from one address | more than 4 in a second: closed for 60 seconds | `maxConnectionsPerIp: 0` |
| Players from one address | 2 | `maxPlayersPerIp: 0` |
| VPN and hosting addresses | asked to press a button while 10 or more players are online, kicked during a VPN flood | `vpnMode: "off"` |
| Votes | 10 active minutes to cast one, 20 to start a kick, and a kick needs a yes from a trusted player | `voteCommands: []` |
| Raid mode | turns on by itself, newcomers walk and press a button | `raidJoins: 0`, `raidNewJoins: 0`, `coordinatedCommands: 0`, `chatFloodSenders: 0` |

Nobody has any active minutes on the first day. Add your regulars with `adduuid <uuid>` if they should be able to vote at once. See [the first days after install](raids.md#the-first-days-after-install).

### New files

They appear in `config/mods/blockip/`:

- `vpn-ipv4.txt`: the VPN list, downloaded from GitHub when the server starts.
- `trust.txt`: who really played on your server, and for how long. Keep it in your backups.

## Going back to v0.2

Stop the server, put the old jar back and start it. v0.2 reads the new `config.json` and ignores the settings it does not know. It drops them the next time you change a list with a command, so keep the copy from step 2.
