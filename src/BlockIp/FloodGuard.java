package BlockIp;

import arc.util.Log;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The connect filter. Arc's network thread calls it for every TCP connection before the server
 * allocates the connection's buffers, so refusing a flood here costs neither memory nor main-thread
 * time. It answers two questions, both by address alone: is this address serving a block, and has
 * it opened more connections than the window allows.
 */
final class FloodGuard {
    /** See {@link Tuning.FloodGuard#MAX_TRACKED}. */
    static final int MAX_TRACKED = Tuning.FloodGuard.MAX_TRACKED;

    /**
     * address -> blocked until (ms). Written by the main thread as well, when a join is refused.
     */
    private static final ConcurrentHashMap<String, Long> blocked = new ConcurrentHashMap<>();

    /** address -> its current windows. Network thread only. */
    private static final HashMap<String, Window> windows = new HashMap<>();

    private static long nextSweep;

    /** Connections refused here since the last summary; read and reset by the main thread. */
    static final AtomicInteger refused = new AtomicInteger();

    private static final class Window {
        long start, longStart;
        int count, longCount;
    }

    private FloodGuard() {}

    /**
     * What limits are counted by: an IPv4 address as it is, an IPv6 one by its first four groups. A
     * single host usually owns a whole /64, so by exact address it would never meet a limit. Java
     * writes IPv6 out in full, without "::", so the fourth colon ends the /64.
     */
    static String key(String address) {
        int at = -1;
        for (int i = 0; i < 4; i++) {
            at = address.indexOf(':', at + 1);
            if (at < 0) return address;
        }
        return address.substring(0, at);
    }

    /**
     * @param maxPerWindow connections one address may open per window; 0 or less turns rate
     *     limiting off
     */
    static boolean accept(String address, long now, int maxPerWindow, long windowMs, long blockMs) {
        address = key(address);
        Long until = blocked.get(address);
        if (until != null) {
            if (now < until) {
                refused.incrementAndGet();
                return false;
            }
            blocked.remove(address, until);
        }
        // Before the limit check: blocks placed by the main thread expire even with rate limiting
        // off
        if (now >= nextSweep) sweep(now, windowMs);
        if (maxPerWindow <= 0) return true;

        Window window = windows.get(address);
        if (window == null) {
            // Checked here too: thousands of new addresses can arrive between two sweeps
            if (windows.size() >= MAX_TRACKED) sweep(now, windowMs);
            window = new Window();
            window.start = window.longStart = now;
            windows.put(address, window);
        }
        if (now - window.start >= windowMs) {
            window.start = now;
            window.count = 0;
        }
        if (now - window.longStart >= Tuning.FloodGuard.LONG_WINDOW_MS) {
            window.longStart = now;
            window.longCount = 0;
        }
        long longLimit = (long) maxPerWindow * Tuning.FloodGuard.LONG_WINDOW_FACTOR;
        boolean burst = ++window.count > maxPerWindow;
        if (++window.longCount <= longLimit && !burst) return true;

        windows.remove(address);
        if (block(address, now + blockMs)) {
            Log.info(
                    "BlockIp: @ opened more than @ connections in @s, blocked for @s",
                    address,
                    burst ? maxPerWindow : longLimit,
                    (burst ? windowMs : Tuning.FloodGuard.LONG_WINDOW_MS) / 1000,
                    blockMs / 1000);
        }
        refused.incrementAndGet();
        return false;
    }

    /**
     * Refuses the address at accept until {@code until}. Returns false when it was blocked already
     * or the list is full.
     */
    static boolean block(String address, long until) {
        address = key(address);
        if (blocked.size() >= Tuning.FloodGuard.MAX_BLOCKED && !blocked.containsKey(address))
            return false;
        Long previous = blocked.put(address, until);
        return previous == null;
    }

    static int blockedCount() {
        return blocked.size();
    }

    static int trackedCount() {
        return windows.size();
    }

    private static void sweep(long now, long windowMs) {
        nextSweep = now + Math.max(windowMs, Tuning.FloodGuard.MIN_SWEEP_INTERVAL_MS);
        long keep = Math.max(windowMs, Tuning.FloodGuard.LONG_WINDOW_MS);
        windows.values().removeIf(window -> now - window.longStart >= keep);
        if (windows.size() >= MAX_TRACKED) windows.clear();
        for (Iterator<Map.Entry<String, Long>> it = blocked.entrySet().iterator(); it.hasNext(); ) {
            if (it.next().getValue() <= now) it.remove();
        }
    }

    /** Tests only: forget everything. */
    static void reset() {
        blocked.clear();
        windows.clear();
        nextSweep = 0;
        refused.set(0);
    }
}
