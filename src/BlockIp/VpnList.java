package BlockIp;

import arc.files.Fi;
import arc.util.Log;
import arc.util.Threads;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Hosting and VPN networks, held as {@link IpRanges}.
 *
 * <p>The lists are downloaded into one cache file beside the config and parsed from there, so a
 * restart reads the disk instead of the network, and a failed download keeps the last good copy.
 * Downloading and parsing run on a short-lived daemon thread; the finished ranges replace the old
 * ones in one volatile write, so a join never waits on either.
 */
final class VpnList {
    /**
     * Per source. The real lists are under 1 MB; anything past this is not a list of networks.
     * Tests lower it.
     */
    static long maxSourceChars = Tuning.VpnList.MAX_SOURCE_CHARS;

    private static volatile IpRanges ranges = IpRanges.EMPTY;
    private static final AtomicBoolean loading = new AtomicBoolean();

    /**
     * The latest request not begun yet: it waits for the one that runs, and replaces older ones.
     */
    private static final AtomicReference<Runnable> next = new AtomicReference<>();

    private VpnList() {}

    static boolean contains(String address) {
        return ranges.contains(address);
    }

    static int size() {
        return ranges.size();
    }

    /**
     * Loads the cache, then downloads when it is missing, unusable, older than {@code maxAgeMs}, or
     * {@code force} is set. The cache first: a slow or hostile server must not keep the check off
     * while it answers. Returns at once; during a load it runs after that one, which may be reading
     * lists the config no longer names.
     */
    static void refresh(List<String> urls, Fi cache, long maxAgeMs, boolean force) {
        enqueue(() -> load(urls, cache, maxAgeMs, force));
    }

    static boolean isLoading() {
        return loading.get() || next.get() != null;
    }

    /** At once, and again after a load that is running: it would bring its list back. */
    static void clear() {
        ranges = IpRanges.EMPTY;
        enqueue(() -> ranges = IpRanges.EMPTY);
    }

    private static void enqueue(Runnable request) {
        next.set(request);
        if (loading.compareAndSet(false, true)) Threads.daemon("BlockIp-vpn-list", VpnList::drain);
    }

    private static void drain() {
        // Asked again after the flag is down: a request set just before that started no thread
        do {
            try {
                for (Runnable request; (request = next.getAndSet(null)) != null; ) request.run();
            } catch (Throwable e) {
                Log.err("BlockIp: could not load the VPN list", e);
            } finally {
                loading.set(false);
            }
        } while (next.get() != null && loading.compareAndSet(false, true));
    }

    private static void load(List<String> urls, Fi cache, long maxAgeMs, boolean force) {
        boolean stale =
                !cache.exists() || System.currentTimeMillis() - cache.lastModified() > maxAgeMs;
        if (cache.exists()) {
            try {
                use(parse(cache));
            } catch (IOException e) {
                stale = true;
                Log.warn("BlockIp: ignoring the cached VPN list: @", e.toString());
            }
        }
        if ((force || stale) && !urls.isEmpty()) download(urls, cache);
    }

    /** Starts a source's part of the cache file. */
    private static final String SOURCE = "# source ";

    /**
     * Every source into a temp file, which replaces the cache only once all of it is good. A source
     * that fails keeps what the cache holds of it, so one dead address does not stop the others.
     */
    private static void download(List<String> urls, Fi cache) {
        Fi partial = cache.sibling(cache.name() + ".part");
        IpRanges fresh;
        try {
            long deadline = System.nanoTime() + Tuning.VpnList.TOTAL_TIMEOUT_MS * 1_000_000L;
            try (BufferedWriter out = new BufferedWriter(partial.writer(false, "UTF-8"))) {
                int failed = 0;
                var sources = new LinkedHashSet<>(urls);
                for (String url : sources) {
                    String list;
                    try {
                        list = fetch(url, deadline);
                    } catch (Exception e) {
                        // A cache from before it named its sources cannot give one back: kept whole
                        if (++failed == sources.size() || unnamed(cache)) throw e;
                        Log.warn("BlockIp: no VPN list from @: @", url, e.toString());
                        list = cached(cache, url);
                    }
                    out.write(SOURCE + url);
                    out.newLine();
                    out.write(list);
                    out.newLine();
                }
            }
            fresh = parse(partial);
        } catch (Exception e) {
            partial.delete();
            Log.warn("BlockIp: VPN list download failed, keeping the cached copy: @", e.toString());
            return;
        }
        partial.moveTo(cache);
        use(fresh);
    }

    private static boolean unnamed(Fi cache) {
        return cache.exists() && !cache.readString("UTF-8").contains(SOURCE);
    }

    /** What the cache holds of this source; empty when none. */
    private static String cached(Fi cache, String url) {
        StringBuilder part = new StringBuilder();
        boolean in = false;
        if (cache.exists())
            for (String line : cache.readString("UTF-8").split("\n")) {
                if (line.startsWith(SOURCE)) in = line.trim().equals(SOURCE + url);
                else if (in) part.append(line).append('\n');
            }
        return part.toString();
    }

    private static String fetch(String url, long deadline) throws IOException {
        URLConnection connection = new URL(url).openConnection();
        connection.setConnectTimeout(Tuning.VpnList.CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(Tuning.VpnList.READ_TIMEOUT_MS);
        connection.setRequestProperty("User-Agent", "BlockIp");
        if (connection instanceof HttpURLConnection http && http.getResponseCode() / 100 != 2) {
            throw new IOException(url + " answered " + http.getResponseCode());
        }
        StringBuilder text = new StringBuilder();
        try (Reader in =
                new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
            char[] buffer = new char[8192];
            for (int read; (read = in.read(buffer)) > 0; ) {
                text.append(buffer, 0, read);
                if (text.length() > maxSourceChars)
                    throw new IOException(
                            url + " sent more than " + maxSourceChars + " characters");
                if (System.nanoTime() - deadline > 0) throw new IOException(url + " is too slow");
            }
        }
        // An error page answered with 200 would replace a good list. An empty list is left alone:
        // that can be the operator's own
        String list = text.toString();
        IpRanges.Builder builder = new IpRanges.Builder();
        if (!list.isBlank() && list.lines().filter(builder::add).findAny().isEmpty())
            throw new IOException(url + " sent no IPv4 networks");
        return list;
    }

    /** Refuses a list that covers too much, whoever wrote it. */
    private static IpRanges parse(Fi file) throws IOException {
        IpRanges.Builder builder = new IpRanges.Builder();
        try (BufferedReader in = file.reader(64 * 1024, "UTF-8")) {
            for (String line = in.readLine(); line != null; line = in.readLine()) builder.add(line);
        }
        IpRanges parsed = builder.build();
        if (parsed.share() > Tuning.VpnList.MAX_SHARE)
            throw new IOException(
                    "the list covers " + Math.round(parsed.share() * 100) + "% of all addresses");
        return parsed;
    }

    private static void use(IpRanges parsed) {
        ranges = parsed;
        Log.info("BlockIp: VPN list holds @ ranges", parsed.size());
    }
}
