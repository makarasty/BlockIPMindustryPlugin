# How a connection is checked

BlockIP looks at every connection twice: once when it opens, and once when the player asks to join. This page lists what is checked, in which order, who skips which check and how long a refusal lasts. The settings named here are explained in [configuration.md](configuration.md).

A **uuid** is the id a Mindustry client sends when it joins. One player keeps the same uuid between visits, even when their address changes.

## The two checks

| When | What is checked | Why there |
| :--- | :--- | :--- |
| When the connection opens ("accept" in the log) | Is the address blocked right now? Has it opened too many connections? | The server has not set anything up for the connection yet, so a flood costs it almost nothing. |
| When the player asks to join | Whitelists, players per address, VPN list, country, in that order | The client has now sent its uuid, and it is kicked before the server creates a player. |

Mindustry's own checks (bans, recent kicks, player limit, game version, mods) run after BlockIP's.

## At accept: connection floods

- An address that opens more than `maxConnectionsPerIp` connections (4) within `connectionWindowMs` (1000 ms) is blocked.
- So is one that opens more than eight times that number (32) within a minute.
- An address may have 4 open connections that have not asked to join yet. More are closed at once, and one that says nothing for 15 seconds is closed too. Otherwise a single address could take every player slot.
- An IPv6 address counts together with its whole /64 network, because one machine usually owns all of it. The same goes for the limit below.
- The block lasts `blockSeconds` (60).
- While it is blocked, every new connection from it is closed at once.
- Trying again during a block does not make the block longer.
- Blocks are kept in memory. A server restart clears them.
- If another plugin has its own connection filter, BlockIP asks that filter too. A connection has to pass both.

## Players per address

- One address may have `maxPlayersPerIp` players (2) on the server at a time.
- Players who are still loading the map count.
- The next one is kicked with `duplicateKickText`. BlockIP does not block the address.

## Hosting and VPN addresses

BlockIP uses the [X4BNet](https://github.com/X4BNet/lists_vpn) lists of hosting (datacenter) and VPN networks, and a [FireHOL](https://github.com/firehol/blocklist-ipsets) list of public SOCKS proxies.

- The lists are saved in `config/mods/blockip/vpn-ipv4.txt` and read from there after a restart.
- When the server starts, a copy older than `vpnListRefreshHours` (24) is downloaded again. A server that keeps running downloads it every `vpnListRefreshHours`, and `blockipreload` does it at any time.
- If one list cannot be downloaded, its last good copy stays in use and the others are updated.
- If every download fails, takes over two minutes, is not a list or covers more than a quarter of all addresses, the last good copy stays in use.
- The lists hold IPv4 networks only, so an IPv6 address is never treated as a VPN.

### VPN modes

| `vpnMode` | What happens to an address on the list |
| :--- | :--- |
| `off` | Nothing. The list is not loaded. |
| `auto` (default) | It may join a quiet server. It is stopped while the server is busy or under a burst of VPN joins. |
| `always` | It is always stopped. |

"Stopped" means the [button challenge](#the-button-challenge) when `vpnChallenge` is on (the default), and a kick when it is off. Attack mode is the exception: it kicks everyone but admins and [trusted](raids.md) players, who get the button.

### Busy server

In `auto`, the server counts as busy while at least `vpnMinPlayers` players (10) are in game.

### Bursts and attack mode

Attack mode exists only in `auto`.

- It starts when VPN joins from `vpnBurstJoins` different addresses (8) arrive within `vpnBurstSeconds` (60).
- It lasts `vpnBurstHoldMinutes` (10). Then the normal rules return, and a new burst can start it again.
- While it is on, a VPN address is kicked and blocked, even one that passed the button challenge before. Letting a flood in would send the map to every bot. Admins and trusted players get the button instead, unless `vpnChallenge` is off.
- When it starts, VPN players already in game who connected during the burst are kicked too. Admins, trusted and whitelisted players and players who passed a challenge stay.
- A VPN player who is still loading the map at that moment is not kicked.
- One address counts once, however often it reconnects.
- Joins stopped on a busy server count toward a burst, so a flood at a full server is still noticed.
- Joins refused by attack mode itself do not count, so retrying cannot keep it on.
- A player who passed the challenge from the same address does not count.

## The button challenge

A person passes this check in a second. A simple join bot does not answer menus, so it fails.

### What the player sees

- The player joins and gets a menu with four buttons. The text asks for one word, and one button has that word.
- They have `challengeSeconds` (30) to press it, and never less than 5 seconds.
- Closing the menu opens it again. The clock keeps running.
- Until they pass, they cannot build, chat or run commands. A command is answered with the instructions again.
- Moving and respawning are allowed.

### Who is challenged

- A player on a VPN address, when the server is busy or the mode is `always`.
- A player whose uuid is flagged after an earlier failure. They are challenged on every join, from any address, until they pass once.
- A low-trust player during raid mode. They also have to walk first, see [raids.md](raids.md#the-raid-challenge).

### Passing

- A player who passed is not asked for the VPN check again from the same address for `challengePassHours` (24).
- Passes are kept in memory, so a restart forgets them.
- A pass lifts the flag.
- A pass does not help during attack mode. Raid mode asks again, once per raid.

### Failing

These count as a failure:

- pressing a wrong button;
- not answering in time;
- leaving, being kicked or losing the connection before answering;
- closing the connection while the map loads;
- not finishing the join within 180 seconds.

A failure has these results:

- The player is kicked with `challengeFailText`.
- The uuid is **flagged**: it is challenged on every later join and gets 50 suspicion points.
- An address on the VPN list is also blocked for `blockSeconds`.
- A uuid with 30 active minutes (`voteMinActiveMinutes`) that never finished joining is not flagged. It may be a stranger who sent a regular's uuid.
- Any other address is not blocked. It may be a mobile or home address that a provider shares between many people.

A player whose game crashed during the challenge is flagged too. They get one challenge on their next join, and passing it clears the flag.

### Limits that protect the challenge itself

- One uuid can have one join waiting at a time. The same uuid connecting from elsewhere before the first has joined is kicked, without a flag or a block.
- At most 200 challenged clients may be loading the map. The next one pushes out the one that has waited longest, so clients that never join cannot lock newcomers out.
- The client pushed out is only kicked, without a flag or a block. In such a flood it is most often a real newcomer with a slow map download.
- Players challenged while already in game do not take one of the 200 places.

### What it does not stop

The challenge stops general join bots. It does not stop a bot written for your server, because a Mindustry menu has to send the word together with the buttons. That is why a pass is worth nothing during attack mode.

## Countries

This part is optional and needs a free database file that turns addresses into countries.

1. Get one of these:
   - [DB-IP Country Lite](https://db-ip.com/db/download/ip-to-country-lite), MMDB format. No account needed. Unpack the `.gz` file.
   - [GeoLite2 Country](https://dev.maxmind.com/geoip/geolite2-free-geolocation-data) from MaxMind. Needs a free account.
2. Rename the `.mmdb` file to `ip.mmdb` and put it into `config/mods/blockip/`.
3. Type `blockipreload`, then `addcountry <code>` for each country, for example `addcountry US`.

I do not attach the database to releases: MaxMind wants old copies deleted within 30 days of an update, and a file in a release stays there for good.

- With the database in place, players from countries in `blockedCountries` are kicked with `kickText` and the address is blocked for `blockSeconds`.
- This works for IPv4 and IPv6.
- A VPN address is checked too, even when the VPN rules let it in.
- Without the database this check does nothing. See [troubleshooting.md](troubleshooting.md#country-blocking-does-nothing-no-ipmmdb).

## Whitelists: who skips what

| Check | Address in `ipWhiteList` | Uuid in `uuidWhiteList` | Server admin |
| :--- | :--- | :--- | :--- |
| Connection flood and blocked address | skips | checked | checked |
| Players per address | skips | skips | checked |
| VPN list | skips | skips | checked |
| Country | skips | skips | checked |
| Raid mode and flag challenge at join | skips | skips | skips |
| Raid mode challenge while in game | checked | skips | skips |
| Vote gate | checked | skips | skips |
| Chat rules | checked | skips | skips |

- Use the address list for one address many people share.
- Use the uuid list for a player whose address changes.
- A uuid is not a password. The owner of any other server the player visits can see it, and someone who sends it gets the same rights here. Admin rights do not come with it: Mindustry checks a second id for those.
- A whitelisted uuid cannot get through a block on its address, because the uuid is not known yet when the connection opens.
- An admin on a VPN address gets the same button as anyone else. While it is open, they cannot run commands either.

## What is blocked and for how long

| What happened | Kick | Address blocked at accept | Uuid flagged |
| :--- | :--- | :--- | :--- |
| Too many connections | closed, no message | `blockSeconds` | no |
| Too many players from one address | yes | no | no |
| VPN, busy server, `vpnChallenge` off | yes | no | no |
| VPN, mode `always`, `vpnChallenge` off | yes | `blockSeconds` | no |
| VPN, attack mode, not an admin or trusted | yes | `blockSeconds` | no |
| VPN player in game when attack mode starts | yes | only if a challenge was open | only if a challenge was open |
| Blocked country | yes | `blockSeconds` | no |
| Failed challenge, VPN address | yes | `blockSeconds` | yes |
| Failed challenge, other address | yes | no | yes |
| Same uuid already waiting, or pushed out by the 200 limit | yes | no | no |

A block means retries are closed before they cost anything. A busy-server kick has no block, because a full server says nothing bad about the address.

Mindustry itself also refuses an address for 30 seconds after a normal kick. BlockIP switches that off for its own kicks, because a shared address should not suffer for one player. Only a wrong button from a VPN address keeps it.

## What the checks cost

- The flood check runs on the network thread. A flood never reaches the main thread, which runs the game.
- The join checks run on the main thread, once per join attempt, and are too small to slow the game.
- The VPN list is about 35,000 merged ranges (December 2026), under 300 KB in memory. A lookup is a short binary search.
- The country database is read through the operating system's file cache, not loaded into Java's memory. A small cache keeps recent answers.
- No DNS lookups are made, so a check never waits for the network.
