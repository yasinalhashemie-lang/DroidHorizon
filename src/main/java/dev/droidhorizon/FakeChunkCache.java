package dev.droidhorizon;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.network.packet.s2c.play.UnloadChunkS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Keeps chunks that the server asked us to unload (because they left the real
 * view distance) alive on the client, up to a limit. Because the chunk is never
 * unloaded, Sodium / Iris / ScalableLux keep their data and keep rendering it.
 * Everything runs on the main client thread.
 */
public final class FakeChunkCache {
    private static final Map<Long, UnloadChunkS2CPacket> RETAINED = new HashMap<>();
    private static ClientWorld owner;
    private static boolean releasing;
    private static volatile int realDistance = 8;
    private static int tickCounter;

    private FakeChunkCache() {}

    public static void setRealDistance(int chunks) {
        realDistance = chunks;
    }

    private static int px(long key) { return (int) key; }
    private static int pz(long key) { return (int) (key >>> 32); }

    private static void sync(ClientWorld world) {
        if (owner != world) {
            RETAINED.clear();
            owner = world;
        }
    }

    /** @return true if the unload packet should be swallowed (chunk kept). */
    public static boolean tryRetain(UnloadChunkS2CPacket packet) {
        DroidHorizonConfig cfg = DroidHorizonConfig.get();
        if (!cfg.enabled || releasing) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        // Off-thread: let vanilla re-queue the packet to the main thread, we see it again there.
        if (!mc.isOnThread() || mc.world == null || mc.player == null) return false;
        sync(mc.world);

        long key = packet.pos().toLong();
        long pk = mc.player.getChunkPos().toLong();
        int dx = Math.abs(px(key) - px(pk));
        int dz = Math.abs(pz(key) - pz(pk));
        if (Math.max(dx, dz) > cfg.maxFakeRenderDistance) return false;

        RETAINED.put(key, packet);
        return true;
    }

    /** Housekeeping, called at the end of every client tick. */
    public static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) {
            if (!RETAINED.isEmpty() || owner != null) {
                RETAINED.clear();
                owner = null;
            }
            return;
        }
        sync(mc.world);
        if (RETAINED.isEmpty() || ++tickCounter % 10 != 0) return;

        DroidHorizonConfig cfg = DroidHorizonConfig.get();
        List<Long> release = new ArrayList<>();

        if (!cfg.enabled) {
            release.addAll(RETAINED.keySet());
        } else {
            long pk = mc.player.getChunkPos().toLong();
            int pcx = px(pk), pcz = pz(pk);
            int safe = Math.max(0, realDistance - 1);
            long safeSq = (long) safe * safe;
            List<long[]> candidates = new ArrayList<>();

            Iterator<Map.Entry<Long, UnloadChunkS2CPacket>> it = RETAINED.entrySet().iterator();
            while (it.hasNext()) {
                long key = it.next().getKey();
                long dx = px(key) - pcx;
                long dz = pz(key) - pcz;
                long dsq = dx * dx + dz * dz;
                if (dsq <= safeSq) {
                    it.remove(); // inside real range again: the server is sending it, it is live
                    continue;
                }
                if (Math.max(Math.abs(dx), Math.abs(dz)) > cfg.maxFakeRenderDistance) {
                    release.add(key);
                    continue;
                }
                candidates.add(new long[]{key, dsq});
            }

            int excess = candidates.size() - cfg.maxCachedChunks;
            if (excess > 0) {
                candidates.sort((a, b) -> Long.compare(b[1], a[1])); // farthest first
                for (int i = 0; i < excess; i++) release.add(candidates.get(i)[0]);
            }
        }
        release(mc, release);
    }

    private static void release(MinecraftClient mc, Collection<Long> keys) {
        if (keys.isEmpty()) return;
        ClientPlayNetworkHandler handler = mc.getNetworkHandler();
        if (handler == null) {
            RETAINED.clear();
            return;
        }
        releasing = true;
        try {
            for (Long k : keys) {
                UnloadChunkS2CPacket p = RETAINED.remove(k);
                if (p != null) handler.onUnloadChunk(p); // normal vanilla unload
            }
        } finally {
            releasing = false;
        }
    }

    /** True if a block position is farther than the real render distance (horizontal). */
    public static boolean isBeyondReal(BlockPos pos) {
        if (!DroidHorizonConfig.get().enabled) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.gameRenderer == null || mc.gameRenderer.getCamera() == null) return false;
        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        double dx = pos.getX() + 0.5 - cam.x;
        double dz = pos.getZ() + 0.5 - cam.z;
        double limit = realDistance * 16.0;
        return dx * dx + dz * dz > limit * limit;
    }

    public static int realDistance() {
        return realDistance;
    }

    public static int cachedCount() {
        return RETAINED.size();
    }
}
