package BlockIp;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The check before the map is sent. The raid challenge starts in game: by then a bot has cost the
 * server a whole map and holds a player slot for up to raidChallengeSeconds, and enough of them
 * shut the regulars out. Under a burst of low-trust connections, or in raid mode, a low-trust uuid
 * has to come back once before it gets the map: it is told the server is restarting, on which every
 * game client reconnects by itself about a second later with the same uuid. A script that makes up
 * a uuid per connection never gets past it, at the cost of one small packet each (in the raid of
 * 2027-01-01 no bot uuid ever came back). Holds only the state; BlockPlugin kicks. Main thread
 * only.
 */
final class Door {
    enum Answer {
        in,
        /** Has to reconnect first. */
        comeBack,
        /** One of several addresses whose game UDP comes from one and the same other address. */
        proxied,
        /** Enough newcomers are being checked; one fewer and this one gets in. */
        noRoom,
        /** Too many are being checked, or got the map just now. See {@link #mayWait}. */
        full
    }

    /** Low-trust connections that had no ticket, oldest first, one per address. */
    private final ArrayDeque<Raid.Join> knocks = new ArrayDeque<>();

    /** uuid -> when it was told to come back. Insertion order is age order. */
    private final LinkedHashMap<String, Long> tickets = new LinkedHashMap<>();

    /** UDP address -> the other addresses its TCP connections came from, and the last of each. */
    private final LinkedHashMap<String, HashMap<String, Seen>> fronts = new LinkedHashMap<>();

    private record Seen(String uuid, long time) {}

    /** When the last few maps were sent through a closed door. */
    private final ArrayDeque<Long> sent = new ArrayDeque<>();

    /** Address -> how often it was told to come back for want of a place, and when last. */
    private final LinkedHashMap<String, Wait> waits = new LinkedHashMap<>();

    private record Wait(int times, long last) {}

    private long closedUntil;

    /**
     * A low-trust connection, in the order the checks cost. {@code udp} is the address its UDP
     * comes from, null when unknown; {@code settled}: false right after the server started, when
     * everyone comes back at once and a burst means nothing; {@code raid}: raid mode is on, which
     * closes the door too; {@code unchecked}: players with a challenge open, loading or in game.
     */
    Answer knock(
            String uuid,
            Raid.Join join,
            String udp,
            boolean settled,
            boolean raid,
            int unchecked,
            ConfigManager.ConfigData config) {
        long now = join.time;
        Long told = tickets.get(uuid);
        if (told != null && now - told > Tuning.Door.TICKET_MS) {
            tickets.remove(uuid);
            told = null;
        }
        boolean burst =
                told == null
                        && Raid.add(knocks, join, config.raidJoins, config.raidJoinSeconds * 1000L);
        boolean proxied =
                settled && udp != null && !udp.equals(join.address) && shared(udp, uuid, join);
        if (burst && settled || proxied)
            closedUntil = Math.max(closedUntil, now + config.raidHoldMinutes * 60_000L);
        if (!raid && !closed(now)) return Answer.in;
        if (proxied) return Answer.proxied;

        if (told == null) {
            tickets.put(uuid, now);
            if (tickets.size() > Tuning.Door.MAX_TICKETS) dropOldest(tickets);
            return Answer.comeBack;
        }
        // Keeps the time it was first told, so hammering does not push its turn away
        if (now - told < Tuning.Door.MIN_RETURN_MS) return Answer.comeBack;

        while (!sent.isEmpty() && now - sent.peekFirst() > Tuning.Door.PACE_MS) sent.pollFirst();
        // Bots that do reconnect share one client or name pattern: half the places are kept from
        // those who do, or a real newcomer finds none free
        int half = alike(join, config) ? 2 : 1;
        boolean paced = sent.size() * half >= Tuning.Door.MAPS_PER_PACE;
        // Nobody loses a place to one who looks like the burst
        if (raid && config.raidMaxUnchecked > 0 && unchecked * half >= config.raidMaxUnchecked)
            return !paced && half == 1 && unchecked == config.raidMaxUnchecked
                    ? Answer.noRoom
                    : Answer.full;
        if (paced) return Answer.full;
        // One ticket, one map: a uuid that returns from a hundred addresses gets in once
        tickets.remove(uuid);
        return Answer.in;
    }

    /**
     * For one there is no place for now: whether to have its client try again by itself. A text
     * kick ends the tries, and someone who came over from another server is then out of both.
     */
    boolean mayWait(String address, long now, ConfigManager.ConfigData config) {
        Wait before = waits.remove(address);
        int times = before == null || now - before.last > Tuning.Door.WAIT_MS ? 0 : before.times;
        int allowed =
                (config.maxConnectionsPerIp > 0 ? config.maxConnectionsPerIp : 4)
                                * Tuning.FloodGuard.LONG_WINDOW_FACTOR
                        - Tuning.Door.SPARE_CONNECTIONS;
        boolean may = times < allowed;
        waits.put(address, new Wait(may ? times + 1 : times, now));
        if (waits.size() > Tuning.Door.MAX_TICKETS) dropOldest(waits);
        return may;
    }

    /** Vanilla's own checks let it in as well, and it gets the map. */
    void mapSent(long now) {
        sent.addLast(now);
        if (sent.size() > Tuning.Door.MAPS_PER_PACE) sent.pollFirst();
    }

    /**
     * Looks like most of a full burst of recent connections: same client, or a name like theirs.
     */
    boolean alike(Raid.Join join, ConfigManager.ConfigData config) {
        return config.raidJoins > 0
                && knocks.size() >= config.raidJoins
                && join.time - knocks.peekLast().time <= config.raidJoinSeconds * 1000L
                && Raid.alike(join, knocks);
    }

    /**
     * The game's UDP goes straight to the server while its TCP goes through a proxy, as most public
     * proxies carry TCP only. One player behind a carrier whose two exits differ looks the same,
     * however often they retry, so it takes several uuids from several addresses.
     */
    private boolean shared(String udp, String uuid, Raid.Join join) {
        HashMap<String, Seen> behind = fronts.computeIfAbsent(udp, k -> new HashMap<>());
        behind.values().removeIf(last -> join.time - last.time > Tuning.Door.SHARED_MS);
        // Known as a proxy: not renewed by those it refuses, or people behind one carrier who keep
        // retrying would never get in
        if (uuids(behind) >= Tuning.Door.SHARED_ADDRESSES) return true;
        // One uuid from many exits must not fill the places the others would be counted in
        behind.values().removeIf(seen -> seen.uuid.equals(uuid));
        behind.put(join.address, new Seen(uuid, join.time));
        if (fronts.size() > Tuning.Door.MAX_FRONTS) dropOldest(fronts);
        return uuids(behind) >= Tuning.Door.SHARED_ADDRESSES;
    }

    private static long uuids(HashMap<String, Seen> behind) {
        return behind.values().stream().map(Seen::uuid).distinct().count();
    }

    private static void dropOldest(Map<?, ?> map) {
        Iterator<?> it = map.keySet().iterator();
        it.next();
        it.remove();
    }

    /** By a burst or by proxies; raid mode closes it as well, which the caller knows. */
    boolean closed(long now) {
        return now < closedUntil;
    }

    void open() {
        closedUntil = 0;
        knocks.clear();
    }
}
