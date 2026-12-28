# Votes

Vanilla `/votekick` needs only two or three yes votes, so a group of bots can kick anyone. BlockIP puts a gate in front of the vote commands: it decides who may start a vote, who may cast one, and when a kick may pass. Settings are in [configuration.md](configuration.md#votes).

## Which commands are covered

The commands in `voteCommands`:

- from vanilla: `votekick` and `vote`;
- from [my fork of Essentials](#essentials-votes): `evotekick`, `evote`, `rtv` and `votemap`.

A name that no plugin registered is ignored. Vote commands that appear or are registered again later, for example when Essentials reloads, are covered before anyone can use them.

## Who may vote

An admin may always vote, and may cancel a kick with `/vote c`. A whitelisted uuid may always vote too. The only exception is an admin who still has a [button challenge](joining.md#the-button-challenge) open.

Everyone else must meet all of these:

| Rule | Setting |
| :--- | :--- |
| No challenge is open | |
| The player's game has sent position updates (snapshots) since joining. A bot without a game never does | |
| Trusted, during a raid that [locks votes](raids.md#what-turns-raid-mode-on) | `trustedMinutes`, `trustedDays` |
| Enough active minutes, see the next table | `voteStartMinutes`, `voteCastMinutes` |
| Suspicion score below the limit (50) | `voteMaxSuspicion` |
| For casting into a running vote: connected before that vote began | |

A refused player sees `voteRefusedText`, whatever the reason was. A player with an open challenge sees the challenge text instead. `blockipinfo` shows the reason for most refusals.

## Active minutes for each vote

| Vote | Active minutes needed |
| :--- | :--- |
| Start a kick: `/votekick`, `/evotekick`, `/evote kick` | `voteStartMinutes` (20) |
| Cast a vote: `/vote`, Essentials' chat words | `voteCastMinutes` (10) |
| Any other vote command, `/rtv` included | `voteCastMinutes` (10) |
| Change the map or skip waves while alone on the server | none, see [Alone on the server](#alone-on-the-server) |

What counts as an active minute is in [raids.md](raids.md#what-counts-as-an-active-minute).

## When a vanilla kick passes

A vanilla kick passes only when a trusted player or an admin is among the yes votes. The player who started it counts as a yes vote. Bots that played long enough to vote may outnumber your regulars, but they are not trusted.

- Until a trusted player votes yes, BlockIP holds the counter back, and players see at most 1.
- When one does, the held votes are given back and the kick can pass.
- If the time runs out first, the kick fails.
- With nobody trusted online, a kick needs an admin's yes vote.

## Kicks of trusted players

A kick of a trusted player also needs more yes votes:

- At least `trustedTargetShare` (0.4, so 40%) of the active players must vote yes, rounded up.
- It is never fewer than three yes votes, so on a server with three players a trusted player cannot be voted out.
- "Active" means an active minute within the last 5 minutes. The target is not counted.

Example: with 12 active players besides the target, 5 yes votes are needed, one of them from a trusted player or an admin.

## Essentials votes

You do not need Essentials. This part is only for servers that have it, and there are two versions:

| | [Original by Kieaer](https://github.com/Kieaer/Essentials) | [My fork](https://github.com/makarasty/Essentials) |
| :--- | :--- | :--- |
| Vote commands | `/vote kick`, `/vote map` and so on. They replace the game's own `/vote`. `/votekick` only if `enableVotekick` is on | `/evote`, `/evotekick`, `/votemap`, `/rtv` |
| `voteStartMinutes` to start a kick | `/votekick` only. `/vote kick` counts as casting a vote | yes |
| A trusted player has to start it | no | yes |
| Chat votes of refused players are dropped | `y` | all vote words |
| Asks BlockIP who may vote ([voteRefusal](#for-plugin-authors-voterefusal)) | no | yes |

With the original, `/vote kick` is the weak spot: starting one takes only `voteCastMinutes`, and nobody trusted has to agree. The rest of this section is about the fork.

Essentials counts yes votes itself, so BlockIP cannot hold its counter back. Instead, a trusted player has to **start** the vote.

- This covers `/evotekick`, `/votemap` and every `/evote`: `kick`, `map`, `gg`, `skip`, `back`, `random` and `draw`.
- An admin or a whitelisted uuid may start one too.
- A player alone on the server may start `/votemap`, `/evote map` and `/evote skip` without being trusted.
- Alone or not, a rollback (`back`), game over (`gg`), `draw` and `random` need a trusted player. They could undo the work of people who just left.
- Vanilla `/votekick` follows the same rule on a Mindustry version where BlockIP cannot read the vote count. The log says so.

### Voting by chat words

Essentials counts these chat words as votes: `y`, `yes`, `так`, `+`, `n`, `no`, `ні`, `-`. While an Essentials vote runs, such a word from a player the gate would refuse is dropped before Essentials sees it. The player gets `voteRefusedText`.

## /rtv

- Every `/rtv` is a cast vote, so it takes `voteCastMinutes`.
- It does not need a trusted player to start it.
- During a raid that locks votes, only trusted players may use it.

## Alone on the server

A newcomer alone on the server may change the map without any active minutes, because there is nobody else to ask.

- It works for `/votemap`, `/rtv`, `/evote map` and `/evote skip`.
- It works once per 5 minutes for the whole server, because each map change loads a world and wipes the map's history.
- The free pass is used up only when a map really ends or loads. A mistyped map name costs nothing, and neither does a skipped wave.
- A player who has the minutes does not use it up.
- An open challenge, a client without snapshots, a raid that locks votes and a high suspicion score still refuse them.

## The first days after install

For the first `trustedDays` days (2) hardly anyone can be trusted yet. In that time:

- A vanilla kick needs a trusted yes vote only if the target is trusted, for example a whitelisted uuid.
- An Essentials vote needs a trusted starter only if it is a kick that names a trusted player. Essentials accepts part of a name, so any trusted player whose name contains the text counts. An id counts whenever any other trusted player is online.
- The active minutes are still needed.

After these days the full rules apply. If nobody is trusted by then, only an admin or a whitelisted uuid can make a kick pass or start an Essentials vote. See [troubleshooting.md](troubleshooting.md#nobody-can-vote-on-a-new-install).

## Coordinated votes

The same vote command from `coordinatedCommands` (3) players within `coordinatedSeconds` (3) starts [raid mode](raids.md#what-turns-raid-mode-on). Only the command counts, not its target or its y or n.

A player counts only if they are not trusted and already look like a raider:

- They joined in a burst that is still online.
- They took part in a coordinated vote or chat flood earlier this session.
- They are flagged.
- Their client sent no snapshots, or their suspicion score is too high to vote. In the first `trustedDays` days this one counts only for a uuid without any active minute.

These do not count:

- players refused only because they are short of active minutes;
- regulars who vote a griefer out or call `/rtv` together.

Everyone who took part is marked as coordinated, except the first one. Bots that copy a real player's vote do not make that player a raider.

## For plugin authors: voteRefusal

A vote plugin can ask the gate itself. An Essentials build that supports it does so for every vote it runs, `/rtv` included. A refused player then neither votes nor counts toward the number of votes needed. Trusted players can still pass a kick of the raiders while votes are locked, and newcomers short of minutes do not hold up `/rtv`.

```java
// class BlockIp.BlockPlugin
public static String voteRefusal(String uuid, boolean starts, boolean untrusted)
```

| Parameter | Meaning |
| :--- | :--- |
| `uuid` | The player. They must be online, otherwise the answer is `not online`. |
| `starts` | `true` if this player starts a kick (`voteStartMinutes`), `false` for everything else (`voteCastMinutes`). |
| `untrusted` | `true` if the session may be someone using another player's uuid. It then gets no trust, whitelist or admin exemption. Essentials uses it for a privileged uuid on a device it is not bound to. |

- The answer is `null` if the player may vote, otherwise a short reason in English.
- It applies the raid lock, active minutes, open challenge, snapshot and suspicion rules, and the free pass of a player alone on the server.
- It does not check when the player joined, or whether the vote needs a trusted player.
- Call it on the game thread only.
- It returns `null` before BlockIP has started.

Without BlockIP, Essentials uses its own rules. With an Essentials build that does not ask, the [chat word rule](#voting-by-chat-words) still applies.
