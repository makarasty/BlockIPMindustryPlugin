package BlockIp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import mindustry.net.NetConnection;
import org.junit.jupiter.api.Test;

class SameAddressTest {
    private final List<NetConnection> closed = new ArrayList<>();

    private NetConnection connection(String address, boolean begun) {
        NetConnection con =
                new NetConnection(address) {
                    @Override
                    public void send(Object object, boolean reliable) {}

                    @Override
                    public void close() {
                        closed.add(this);
                    }
                };
        con.hasBegunConnecting = begun;
        return con;
    }

    @Test
    void clientsStillLoadingTheMapCountTowardTheCap() {
        NetConnection loading = connection("1.1.1.1", true), joined = connection("1.1.1.1", true);
        joined.hasConnected = true;
        NetConnection kicked = connection("1.1.1.1", true),
                bare = connection("1.1.1.1", false),
                other = connection("2.2.2.2", true);
        kicked.kicked = true;
        NetConnection arriving = connection("1.1.1.1", false);
        List<NetConnection> open = List.of(loading, joined, kicked, bare, other, arriving);

        // Loading and joined count; one kicked, one that sent no connect packet yet, another
        // address and itself do not
        assertEquals(2, BlockPlugin.sameAddress(open, arriving));
    }

    @Test
    void connectionsThatSayNothingAreCountedAndClosed() {
        NetConnection playing = connection("1.1.1.1", true),
                silent = connection("1.1.1.1", false),
                other = connection("2.2.2.2", false);
        List<NetConnection> open = List.of(playing, silent, other);
        assertEquals(1, BlockPlugin.idle(open, "1.1.1.1"));

        BlockPlugin.closeIdle(open, silent.connectTime + Tuning.FloodGuard.IDLE_MS);
        assertEquals(List.of(), closed, "still in time");
        BlockPlugin.closeIdle(open, Long.MAX_VALUE / 2);
        assertEquals(List.of(silent, other), closed);
    }
}
