# Commands and events

BlockIP is controlled from the server console. This page lists its commands, explains what the two status commands print, and shows the raid events other plugins can listen to. Players have no BlockIP commands.

## Status and control

| Command | What it does |
| :--- | :--- |
| `blockipreload` | Loads `config.json` and `ip.mmdb` again. Downloads the VPN list again unless `vpnMode` is `off`. It does not read this server's trust file, only those of the others when `trustFolder` is set, and blocks and a running raid stay. |
| `blockipstats` | Shows what BlockIP is doing now, see [below](#what-blockipstats-shows). |
| `blockipinfo <name\|uuid>` | Shows one player's trust, suspicion score and vote status, see [below](#what-blockipinfo-shows). |
| `blockipunflag <uuid>` | Removes the flag a failed challenge put on a uuid. |
| `blockipraid on` | Turns raid mode on until `blockipraid off`, and locks votes to trusted players. If a raid is running, it now stays on until you turn it off. |
| `blockipraid off` | Ends raid mode now. A new trigger can start it again. |

## Lists

These change `config.json` and work at once, without a reload.

| Command | What it does |
| :--- | :--- |
| `addcountry <country_code>` | Blocks a country by its two-letter code, for example `addcountry US`. Small letters are accepted. |
| `removecountry <country_code>` | Unblocks a country. |
| `addwhitelist <ip>` | Adds an IPv4 address to the whitelist, for example `addwhitelist 203.0.113.7`. For IPv6 see [troubleshooting.md](troubleshooting.md#ipv6). |
| `removewhitelist <ip>` | Removes an address from the whitelist. |
| `adduuid <uuid>` | Adds a uuid to the whitelist. |
| `removeuuid <uuid>` | Removes a uuid from the whitelist. |

- What a whitelisted address or uuid skips is listed in [joining.md](joining.md#whitelists-who-skips-what).
- A command answers with an error if the entry is already there, is not in the list or is not valid.
- If you edited `config.json` by hand, run `blockipreload` first. Otherwise these commands overwrite your edit.

## What blockipstats shows

```text
BlockIp: VPN mode auto (35131 ranges), GeoIP database loaded, 3 addresses blocked at accept, connect filter installed
BlockIp: raid mode on (join burst, trusted-only votes, 8 min left), door closed, 412 trust records (5 flagged), 2 challenges waiting, 14 players tracked
```

| Part | Meaning |
| :--- | :--- |
| `VPN mode auto` | The mode in use. `VPN burst in progress` follows it during attack mode. |
| `35131 ranges` | Size of the VPN list. 0 means it is not loaded. |
| `GeoIP database` | `loaded` or `missing`. |
| `addresses blocked at accept` | Addresses on the block list. |
| `connect filter` | `installed` means flood protection is on. |
| `raid mode` | `off`, or `on` with the reason, whether votes are locked (`trusted-only votes`) or not (`votes open`), and the time left. |
| `trust records` | Uuids with at least one active minute, and how many uuids are flagged. |
| `challenges waiting` | Players who still have to pass a challenge. |
| `players tracked` | Players in game. |

## What blockipinfo shows

```text
BlockIp: Ironclad (Qm9ndXNVdWlkMQ==): 45 active min on 2 days, 0 on another server, first seen 4320 min ago, last seen 1 min ago, known
BlockIp: suspicion 0 (+10 not trusted yet, -15 2 days), vote: allowed
```

- You can give a uuid, a full name without colours, or a part of the name of an online player.
- For a name with spaces, type one word of it. The command takes a single word.
- A player who is offline can only be found by uuid, and only if they have a trust record, here or on another server in `trustFolder`, or a flag.
- The first line shows active minutes, days, the most minutes on another server in `trustFolder`, first and last seen, `flagged` if the uuid is flagged, and the trust level: `low trust`, `known` or `trusted`. See [raids.md](raids.md#trust-levels).
- The second line shows the [suspicion score](raids.md#suspicion-score) with its parts.
- `vote:` is shown for online players. It says whether the player may cast a vote now, or why not. Starting a kick takes more minutes, and that is not shown.

## Raid events for other plugins

When raid mode starts and ends, BlockIP fires a plain `String` through Arc's `Events`. Another plugin, for example one that posts alerts to a chat, can listen without either plugin depending on the other.

| Event | When |
| :--- | :--- |
| `BlockIp:raid:start:<reason>` | Raid mode started. |
| `BlockIp:raid:end` | Raid mode ended, exactly once after each start. |

- `<reason>` is one of `join burst`, `new uuid burst`, `coordinated votes`, `chat flood` or `manual`. What they mean is in [raids.md](raids.md#what-turns-raid-mode-on).
- The text never contains a name, address or uuid.
- When the time runs out, the end event can come up to a minute late, because BlockIP checks once a minute. After `blockipraid off` it comes at once.
- A trigger or `blockipraid on` during a running raid fires no second start event.
- No end event is fired when the server shuts down during a raid.

```java
Events.on(String.class, text -> {
    if (text.startsWith("BlockIp:raid:start:")) {
        String reason = text.substring("BlockIp:raid:start:".length());
        Log.info("Raid started: @", reason);
    } else if (text.equals("BlockIp:raid:end")) {
        Log.info("Raid ended");
    }
});
```

A vote plugin can also ask BlockIP whether a player may vote. See [votes.md](votes.md#for-plugin-authors-voterefusal).
