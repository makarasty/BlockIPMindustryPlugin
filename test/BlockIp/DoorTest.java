package BlockIp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mindustry.net.NetConnection;
import org.junit.jupiter.api.Test;

class DoorTest {
    private final ConfigManager.ConfigData config = new ConfigManager.ConfigData();
    private final Door door = new Door();

    private Door.Answer knock(String uuid, String tcp, String udp, long now) {
        return door.knock(uuid, new Raid.Join(tcp, 7, "bot_1", now), udp, true, false, 0, config);
    }

    private Door.Answer inRaid(String uuid, String tcp, int unchecked, long now) {
        return door.knock(
                uuid, new Raid.Join(tcp, 7, "bot_1", now), tcp, true, true, unchecked, config);
    }

    /** Six connections from six addresses within a second. */
    private void close(long now) {
        for (int i = 0; i < 6; i++) knock("first" + i, "9.9.9." + i, "9.9.9." + i, now + i);
        assertTrue(door.closed(now + 10));
    }

    @Test
    void aQuietServerLetsEveryoneIn() {
        for (int i = 0; i < 100; i++)
            assertEquals(Door.Answer.in, knock("u" + i, "1.1.1." + i, "1.1.1." + i, i * 10_000L));
        for (int i = 0; i < 50; i++)
            assertEquals(Door.Answer.in, knock("v" + i, "2.2.2.2", "2.2.2.2", 2_000_000 + i));
        assertFalse(door.closed(2_000_100), "one address is no burst");
    }

    @Test
    void botsWithANewUuidEachTimeNeverGetTheMap() {
        int in = 0;
        for (int i = 0; i < 1_000; i++)
            if (knock("u" + i, "1.1." + i % 250 + ".1", "1.1." + i % 250 + ".1", i * 100L)
                    == Door.Answer.in) in++;
        assertEquals(5, in, "only those before the burst was one");
        Raid.Join another = new Raid.Join("8.8.8.8", 7, "bot_1", 100_000);
        assertTrue(door.alike(another, config));
        assertFalse(door.alike(new Raid.Join("8.8.8.8", 9, "Оксана", 100_000), config));
    }

    @Test
    void aGameClientReconnectsOnceAndIsIn() {
        close(0);
        assertEquals(Door.Answer.comeBack, knock("a", "3.3.3.3", "3.3.3.3", 1_000));
        assertEquals(Door.Answer.comeBack, knock("a", "3.3.3.3", "3.3.3.3", 1_100), "too soon");
        assertEquals(Door.Answer.in, knock("a", "4.4.4.4", "4.4.4.4", 1_600), "address may change");
        assertEquals(Door.Answer.comeBack, knock("a", "3.3.3.3", "3.3.3.3", 3_000), "one ticket");
        assertEquals(
                Door.Answer.comeBack,
                inRaid("a", "3.3.3.3", 0, 3_001 + Tuning.Door.TICKET_MS),
                "a stale ticket is none");
    }

    @Test
    void itOpensAgainWhenTheBurstIsOver() {
        close(0);
        assertFalse(door.closed(5 + 10 * 60_000L));
        assertEquals(Door.Answer.in, knock("a", "3.3.3.3", "3.3.3.3", 5 + 10 * 60_000L));
        close(700_000);
        door.open();
        assertFalse(door.closed(700_020));
    }

    @Test
    void severalAddressesBehindOneUdpAddressAreProxies() {
        // A carrier with two exits, alone or in a pair, is none
        assertEquals(Door.Answer.in, knock("a", "1.1.1.1", "5.5.5.5", 0));
        assertEquals(Door.Answer.in, knock("b", "1.1.1.1", "5.5.5.5", 1));
        assertEquals(Door.Answer.in, knock("c", "1.1.1.2", "5.5.5.5", 2));
        assertFalse(door.closed(3));
        assertEquals(Door.Answer.proxied, knock("d", "1.1.1.3", "5.5.5.5", 4));
        assertTrue(door.closed(5));
        for (int i = 0; i < 100; i++)
            assertEquals(Door.Answer.proxied, knock("d", "1.1.2." + i, "5.5.5.5", 1_000 + i));
        assertEquals(Door.Answer.comeBack, knock("e", "5.5.5.5", "5.5.5.5", 2_000), "no proxy");
        assertEquals(Door.Answer.comeBack, knock("f", "1.1.1.9", "6.6.6.6", 2_000), "lone split");
    }

    @Test
    void addressesFarApartInTimeDoNotAddUp() {
        for (int i = 0; i < 20; i++)
            assertEquals(Door.Answer.in, knock("u" + i, "1.1.1." + i, "5.5.5.5", i * 31_000L));
    }

    @Test
    void inARaidOnlySoManyAreCheckedAtOnceAndSentMapsArePaced() {
        for (int i = 0; i < 30; i++)
            assertEquals(Door.Answer.comeBack, inRaid("u" + i, "1.1.1." + i, 0, i));
        assertEquals(Door.Answer.full, inRaid("u0", "1.1.1.0", 10, 1_000));
        // They all look alike, so only half the pace is theirs
        for (int i = 0; i < Tuning.Door.MAPS_PER_PACE / 2; i++) {
            assertEquals(
                    Door.Answer.in, inRaid("u" + i, "1.1.1." + i, 4, 1_001), "kept its ticket");
            door.mapSent(1_001);
        }
        assertEquals(Door.Answer.full, inRaid("u20", "1.1.1.20", 0, 1_002));
        assertEquals(Door.Answer.in, inRaid("u20", "1.1.1.20", 0, 1_002 + Tuning.Door.PACE_MS));
        config.raidMaxUnchecked = 0;
        assertEquals(Door.Answer.in, inRaid("u21", "1.1.1.21", 500, 12_000), "0 turns it off");
    }

    @Test
    void halfThePlacesAreKeptFromThoseWhoLookLikeTheBurst() {
        for (int i = 0; i < 30; i++) inRaid("u" + i, "1.1.1." + i, 0, i);
        assertEquals(Door.Answer.full, inRaid("u1", "1.1.1.1", 6, 1_000));
        assertEquals(
                Door.Answer.full, inRaid("u1", "1.1.1.1", 5, 1_000), "nobody is dropped for it");
        Raid.Join first = new Raid.Join("2.2.2.2", 99, "Оксана", 1_000),
                again = new Raid.Join("2.2.2.2", 99, "Оксана", 2_000);
        assertEquals(Door.Answer.comeBack, door.knock("p", first, null, true, true, 5, config));
        assertEquals(Door.Answer.noRoom, door.knock("p", again, null, true, true, 10, config));
        assertEquals(Door.Answer.full, door.knock("p", again, null, true, true, 11, config));
        assertEquals(Door.Answer.in, door.knock("p", again, null, true, true, 5, config));
    }

    @Test
    void aLoneNewcomerDoesNotLookLikeABurst() {
        close(0);
        inRaid("p", "2.2.2.2", 0, 100_000);
        assertEquals(Door.Answer.in, inRaid("p", "2.2.2.2", 9, 101_000), "the burst is long over");
        config.raidJoins = 0;
        inRaid("q", "2.2.2.3", 0, 102_000);
        assertEquals(Door.Answer.in, inRaid("q", "2.2.2.3", 9, 103_000));
    }

    @Test
    void onePlayerRetryingFromManyExitsIsNoProxy() {
        for (int i = 0; i < 20; i++)
            assertEquals(Door.Answer.in, knock("same", "1.1.1." + i, "5.5.5.5", i * 10_000L));
    }

    @Test
    void peopleBehindOneCarrierAreNotKeptOutByTheirOwnRetries() {
        int refused = 0;
        for (int t = 0; t < 120_000; t += 5_000)
            for (int p = 0; p < 3; p++)
                if (knock("p" + p, "1.1.1." + p, "5.5.5.5", t) == Door.Answer.proxied
                        && t > 65_000
                        && t < 70_000) refused++;
        assertEquals(0, refused, "a minute later they may try again");
    }

    @Test
    void oneUuidFromManyExitsDoesNotHideTheOtherProxies() {
        for (int i = 0; i < 9; i++) knock("blind", "1.1.1." + i, "5.5.5.5", i);
        knock("a", "2.2.2.1", "5.5.5.5", 20);
        assertEquals(Door.Answer.proxied, knock("b", "2.2.2.2", "5.5.5.5", 30));
    }

    @Test
    void everyoneComingBackAfterARestartIsNoBurst() {
        for (int i = 0; i < 30; i++) {
            Raid.Join join = new Raid.Join("1.1.1." + i, 7, "player", i);
            assertEquals(Door.Answer.in, door.knock("u" + i, join, null, false, false, 0, config));
        }
    }

    @Test
    void playersOfOneCarrierAfterARestartAreNoProxies() {
        for (int i = 0; i < 5; i++) {
            Raid.Join join = new Raid.Join("1.1.1." + i, i, "player", i);
            assertEquals(
                    Door.Answer.in, door.knock("u" + i, join, "5.5.5.5", false, false, 0, config));
        }
        assertFalse(door.closed(10));
    }

    /** Twelve with the default client, back from a match; raid mode starts once two are in. */
    @Test
    void aGroupWaitsForItsPlacesByItself() {
        java.util.Map<Integer, Integer> in = new java.util.HashMap<>();
        int texts = 0;
        for (int t = 0; t < 60_000; t += 1_200)
            for (int p = 0; p < 12; p++) {
                if (in.containsKey(p)) continue;
                int now = t, checked = 0;
                // Each walks and presses within eight seconds
                for (int since : in.values()) if (now - since < 8_000) checked++;
                String address = "3.3.3." + p;
                Raid.Join join = new Raid.Join(address, 7, "player" + p, now);
                boolean raid = in.size() >= 2;
                switch (door.knock("g" + p, join, null, true, raid, raid ? checked : 0, config)) {
                    case in -> {
                        in.put(p, now);
                        door.mapSent(now);
                    }
                    case noRoom, full -> texts += door.mayWait(address, now, config) ? 0 : 1;
                    default -> {}
                }
            }
        assertEquals(0, texts);
        assertEquals(12, in.size());
    }

    @Test
    void waitingStaysUnderTheFloodLimit() {
        int may = 0;
        for (int i = 0; i < 100; i++) if (door.mayWait("a", i * 300L, config)) may++;
        assertEquals(20, may);
        assertTrue(door.mayWait("b", 30_000, config), "another address");
        assertTrue(door.mayWait("a", 100_000, config), "a quiet minute later");
        config.maxConnectionsPerIp = 1;
        assertFalse(door.mayWait("c", 0, config), "no connections to spare");
    }

    @Test
    void aStalledLoadGivesUpItsPlace() {
        Challenge challenge = new Challenge(new java.util.Random(1));
        challenge.expect("old", 0, true, "con1", null);
        challenge.expect("new", 40_000, true, "con2", null);
        java.util.List<String> dropped = new java.util.ArrayList<>();
        assertFalse(challenge.dropStalled(44_000, 45_000, (u, c) -> dropped.add(u)));
        assertTrue(challenge.dropStalled(46_000, 45_000, (u, c) -> dropped.add(u)));
        assertEquals(java.util.List.of("old"), dropped);
        challenge.joined("new");
        assertFalse(challenge.dropStalled(900_000, 45_000, (u, c) -> dropped.add(u)), "in game");
    }

    @Test
    void whatItRemembersIsBounded() {
        close(0);
        for (int i = 0; i < 3 * Tuning.Door.MAX_TICKETS; i++)
            knock("u" + i, "a" + i, "b" + i, 1_000 + i % 1_000);
        assertEquals(Door.Answer.comeBack, knock("u0", "x", "x", 3_000), "forgotten");
        assertEquals(
                Door.Answer.in,
                knock("u" + (3 * Tuning.Door.MAX_TICKETS - 1), "x", "x", 3_000),
                "the newest are kept");
    }

    @Test
    void aConnectionWithoutArcHasNoUdpAddress() {
        assertNull(
                BlockPlugin.udpAddress(
                        new NetConnection("steam:1") {
                            @Override
                            public void send(Object object, boolean reliable) {}

                            @Override
                            public void close() {}
                        }));
    }
}
