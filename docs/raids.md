# Trust and raid mode

Some raids come from home addresses that no VPN list knows. BlockIP answers with two things: it remembers which players really play here (trust), and it checks newcomers harder while a raid is going on (raid mode). This page explains both, and the suspicion score and chat rules that go with them. Settings are in [configuration.md](configuration.md#trust).

## Trust levels

Trust is counted per uuid and per server.

| Level | Who (defaults) | What it means |
| :--- | :--- | :--- |
| Low trust | under `voteMinActiveMinutes` (30) active minutes, or flagged | challenged in raid mode, watched for chat floods |
| Known | 30 active minutes or more, not trusted yet | not challenged, but cannot vote in a raid that locks votes |
| Trusted | `trustedMinutes` (120) on at least `trustedDays` days (2), and not flagged | never challenged by raid mode, may vote in any raid, hard to vote out |

A uuid in `uuidWhiteList` is trusted from the start.

With several servers on one machine, set [`trustFolder`](configuration.md#trust): a player known on one of them is then known on all. To be trusted they still need the minutes on that very server.

## What counts as an active minute

Every minute BlockIP looks at what each player did. The minute counts if one of these is true:

- The player's unit got at least five tiles away from where the minute began. Stepping back and forth does not add up.
- The player acted on a block and their unit moved at least one tile.
- The player acted on at least 20 different tiles. This is for a builder who stands still and builds at range.

"Acted" means built, broke, rotated or configured a block, or moved items in or out of one. The game client must also have sent its regular updates (snapshots) in that minute.

These count nothing:

- Idling. Bots with fixed uuids often idle for hours to get past a playtime rule.
- Commanding units, dropping plans and taking control. A script can send these empty.
- Respawns, teleports and impossible speeds.
- A unit pushed around while its client sends nothing.

## How days are counted

- Two active minutes on different dates (UTC) are not enough for a second day. A full 24 hours must also have passed since the first active minute.
- A third day needs 48 hours since the first active minute, and so on.
- So one minute before midnight and an hour after it are one day, not two.

## The trust file

Trust is stored in `config/mods/blockip/trust.txt`.

- A record is created by the first active minute. A flood of new uuids that never play costs no memory.
- The file is saved every 10 minutes if something changed, and when the server shuts down.
- It is written in the background to a temporary file, which then replaces the old one. A crash while saving leaves the old file whole.
- A file that cannot be read is kept as `trust.txt.bad-<time>`, and the server starts with no trust.
- The file is read only when the server starts. Stop the server before you restore or edit it, because shutdown writes it again.

Limits:

- At most 100,000 records are kept.
- When the store is full, a record under 30 active minutes goes first, the one not seen for longest. A regular is removed only when no such record is left, so new fake uuids push out other new uuids.
- A record under 30 active minutes that was not seen for 30 days is dropped at the next start. Its flag is kept.
- Up to 20,000 flagged uuids without a record are remembered. Past that the oldest is forgotten.

## The first days after install

The trust store starts empty, so every regular looks new.

- A regular can cast votes after `voteCastMinutes` (10) active minutes and start a kick after `voteStartMinutes` (20). Both fit in a first session.
- Nobody can earn trust in the first 24 hours with the default `trustedDays` of 2. In general it takes at least one full day less than `trustedDays`.
- During a raid that locks votes, only admins and whitelisted uuids can vote until someone is trusted.

For the first `trustedDays` days BlockIP is more careful about calling something a raid:

- A coordinated vote or a chat flood counts a player only if they already look like a raider or have no active minute at all. Every regular has one after a minute of play.
- Kicks and Essentials votes do not need a trusted player, unless the kick names one. See [votes.md](votes.md#the-first-days-after-install).
- Join bursts count as always.

"Already looks like a raider" means one of three things: the player joined in a [burst](#suspicion-score) that is still online, took part in an earlier coordinated vote or chat flood this session, or is flagged.

These days are counted from the oldest record in the trust file. If you know your regulars, put their uuids in `uuidWhiteList` with `adduuid`.

## Suspicion score

The score goes from 0 to 100 and says how much an online player looks like a raid bot. Each signal is too weak to act on alone.

- The score never kicks anyone.
- A player at `voteMaxSuspicion` (50) or more cannot vote. Their vote commands can also count toward a [coordinated vote](votes.md#coordinated-votes).
- An admin always has 0.
- `blockipinfo` shows the score with its parts.

| Signal | Points | Shown as |
| :--- | ---: | :--- |
| No active minute at all | +25 | `no active time` |
| Under `voteMinActiveMinutes` (30) active minutes | +15 | `under 30 active min` |
| Under `trustedMinutes` (120) active minutes | +10 | `not trusted yet` |
| `trustedMinutes` or more | -30 | `120 active min` |
| Active on `trustedDays` days or more | -15 | `2 days` |
| Joined in a burst | +15 | `joined in a burst` |
| At least 2 others in that burst have a look-alike name | +10 | `3 look-alike names` |
| At least 2 others in that burst have an identical client | +10 | `3 identical clients` |
| No snapshot from the client 20 seconds after joining | +20 | `no client snapshot` |
| Has not walked five tiles 60 seconds after joining | +10 | `has not moved` |
| Name of 2 to 6 letters and digits, at least half digits | +5 | `bot-like name` |
| VPN or hosting address | +15 | `VPN/hosting` |
| Took part in a coordinated vote or chat flood | +15 each, 30 at most | `coordinated x1` |
| Passed a challenge since joining | -20 | `passed challenge` |
| Flagged after a failed challenge | +50 | `flagged` |

- Only one of the first four rows applies.
- "No snapshot" and "has not moved" are never added together.
- Example: a new uuid (25) in a scripted burst (15) with look-alike names (10) and identical clients (10) has 60 and cannot vote.

Terms used in the table:

- **Burst:** at least `raidJoins` (6) players still online, this one included, who joined within `raidJoinSeconds` (30) of this one. At least half must share this player's client or have a look-alike name. Which joins count is listed [below](#which-joins-count-toward-a-burst).
- **Identical client:** same language, game version and type, mods, player colour and device type (mobile or desktop).
- **Look-alike name:** the same pattern of letters and digits, with at least one digit (`004m` and `001s`). Or the same length of 2 to 8 characters with the same first two characters. Colours and capitals are ignored.

## The door

Most raid bots never reach the challenge. When many low-trust players connect at once, BlockIP closes the door: it checks them before the server sends the map, which is the expensive part of a join.

- The door closes when `raidJoins` (6) low-trust players connect from different addresses within `raidJoinSeconds` (30), and stays closed for `raidHoldMinutes` (10) after the last such burst. It is also closed while raid mode is on.
- **Come back once.** A low-trust player is told that the server is restarting. Every Mindustry client answers that by reconnecting on its own about a second later, so a person only sees "Reconnecting". A bot that makes up a new uuid for each connection never gets in.
- **Proxies.** Mindustry uses TCP and UDP. Most public proxies carry only TCP, so the UDP comes straight from whoever runs the bots. When three uuids from three addresses within a minute share one UDP address that is not their own, they are refused. One player whose carrier does this is not.
- **Room.** In raid mode at most `raidMaxUnchecked` (10) players are checked at a time, so bots cannot fill the server. Half of these places are closed to players who look like the burst.
- **Pace.** At most 10 maps are sent in 10 seconds, 5 of them to players who look like the burst.
- **No place free.** The player's game keeps reconnecting by itself, up to 20 times an address (about half a minute for one player), and gets in as soon as there is room. After that it shows "Too many players are joining at once". In a group of more than ten newcomers with identical clients the last ones can still end there if the others take long over the check.
- If the burst looks scripted and at least two of those bots got into the game before the door closed, raid mode starts with the reason `connect burst`, and votes stay open.
- A burst in the first two minutes after the server starts does not close the door and nobody is refused as a proxy, because everyone reconnects then.
- A player who has been loading the map for over 90 seconds gives up their place when no other is free. Never to someone who looks like the burst.

Known and trusted players, admins and whitelisted players do not notice the door. `"doorCheck": false` turns it off.

## What turns raid mode on

| Trigger | When | Reason shown | Extends a running raid | Locks votes to trusted players |
| :--- | :--- | :--- | :--- | :--- |
| Scripted join burst | `raidJoins` (6) joins from different addresses within `raidJoinSeconds` (30), at least half with one identical client or look-alike names | `join burst` | yes | yes |
| Burst of new uuids | `raidNewJoins` (12) joins from different addresses within `raidJoinSeconds` of uuids with no trust record, however different they look | `new uuid burst` | yes | no |
| Scripted connections | [the door](#the-door) is closed, and 2 players in game came with the burst and look like it | `connect burst` | no | no |
| Coordinated vote | the same vote command from `coordinatedCommands` (3) suspicious players within `coordinatedSeconds` (3), see [votes.md](votes.md#coordinated-votes) | `coordinated votes` | no | no |
| Chat flood | the same line from `chatFloodRaidSenders` (5) players, see [below](#chat-floods) | `chat flood` | no | no |
| By hand | `blockipraid on` | `manual` | yes, until `blockipraid off` | yes |

- Raid mode lasts `raidHoldMinutes` (10) after the last trigger that starts or extends it.
- A coordinated vote or chat flood cannot extend it. Bots that already passed this raid's challenge could otherwise keep it on for good.
- When votes are not locked, regulars who are not trusted yet can still vote a griefer out.
- A scripted join burst during a raid with open votes locks them. `blockipraid on` does too.
- `blockipstats` shows the reason, the time left and whether votes are locked.

### Which joins count toward a burst

- Only finished joins count. Connections that close before the map is loaded and banned bots that retry count nothing.
- One address counts once.
- Trusted players, admins and whitelisted players do not count.
- Joins in the first 15 minutes after the server starts do not count, because everyone reconnects after a restart.
- A uuid with at least `voteMinActiveMinutes` (30) active minutes that was here in the last 15 minutes does not count. It is a regular coming back.
- A scripted burst needs identical clients or look-alike names. Regulars who move over from another server that crashed differ from each other, so they do not trigger it.

## What happens while raid mode is on

- Every low-trust player who joins gets the raid challenge.
- Low-trust players already in game get it when raid mode starts if they came with the burst or took part in a coordinated vote or chat flood.
- Someone who takes part in one later, while the raid is on, gets it then.
- A player who passes is not asked again during the same raid.
- If votes are locked, only trusted players, whitelisted uuids and admins can vote.
- Known players are not challenged, because walking proves nothing about someone who already walked for 30 minutes. A raid with locked votes keeps them out of votes instead.

### The raid challenge

1. The player reads `raidMoveText` in chat and on screen: walk a few steps.
2. Once their unit is three tiles from where the challenge found it, the four buttons appear.
3. They press the button with the given word.

- Both steps together must be done within `raidChallengeSeconds` (90). There are never less than 15 seconds.
- The buttons do not exist before the player has moved, so a script cannot answer early.
- A player who controls a turret can respawn to get a unit that walks.
- Until they pass, they cannot build, chat or run commands.

A failure is a kick and a flag. The address is blocked only if it is on the VPN list, because a home or mobile address may be shared with other players. The flag already brings that uuid a challenge on every later join.

BlockIP does not ban. A raider has thousands of addresses, so bans would only fill the ban list and any feed that reports bans. The other challenge rules are in [joining.md](joining.md#the-button-challenge).

## Chat floods

A chat flood is the same line from several players who are low trust and do not play.

- From `chatFloodSenders` (3) senders within `chatFloodSeconds` (10), the line is dropped and the senders are marked as coordinated.
- From `chatFloodRaidSenders` (5) senders, raid mode starts.
- The first player to say the line is never dropped or marked for it, even if they say it again. Bots that repeat a newcomer's line do not harm the newcomer.
- Saying it again counts a player once.

Who counts:

- A low-trust player whose client sends no snapshots, or whose unit has not walked five tiles since joining.
- Newcomers who walked about do not count, so five of them saying "good game" at the end of a map are no flood.
- Unflagged players with 30 active minutes or more are never dropped for a flood. Admins and whitelisted uuids are not either.

What counts as the same line:

- Colours, capitals, spaces, punctuation, icons and invisible characters are ignored.
- A character repeated in a row counts once, so `daaa` and `da` are the same.
- A line of only symbols (`+`) is compared by its symbols.
- Only the first 64 characters are compared.
- Lines of up to three characters after this clean-up ("gg", "da", "+") need twice as many senders.

## Chat from clients with no game behind them

A real game client sends snapshots from the moment it is in game. Until a client has sent one, its chat lines are dropped without a message. This covers team chat but not commands. A newcomer who has not walked five tiles yet cannot put pings with text on the map either. The [vote gate](votes.md) refuses such a client's votes. Admins and whitelisted uuids are not affected.
