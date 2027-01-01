// Ak7 - Sa7 File&Code © 2026
package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import org.levimc.launcher.R;
import org.levimc.launcher.core.mods.inbuilt.model.ModIds;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Internet latency, refreshed every second. Measures the TCP handshake time to a
 * public DNS resolver (not the Minecraft server). Drag, size, opacity and lock
 * behaviour are inherited from the FPS display.
 */
public class PingDisplayOverlay extends FpsDisplayOverlay {
    private static final long INTERVAL_MS = 1000;
    private static final int TIMEOUT_MS = 900;
    private static final int PORT = 443;
    // IP literals, so no DNS lookup is included in the measured time.
    private static final String[] HOSTS = {"1.1.1.1", "8.8.8.8"};

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private ScheduledExecutorService executor;
    private volatile int generation;
    private int hostIndex;

    public PingDisplayOverlay(Activity activity) {
        super(activity, ModIds.PING_DISPLAY);
    }

    @Override
    protected int unknownTextRes() {
        return R.string.mod_overlay_ping_unknown;
    }

    @Override
    protected int valueTextRes() {
        return R.string.mod_overlay_ping_value;
    }

    @Override
    protected void prepare() {
    }

    @Override
    protected void startUpdates() {
        stopUpdates();
        final int current = generation;
        executor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "ping-display");
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleAtFixedRate(() -> {
            int ping = measure();
            mainHandler.post(() -> {
                if (current == generation) showValue(ping);
            });
        }, 0, INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    @Override
    protected void stopUpdates() {
        generation++;
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    private int measure() {
        try (Socket socket = new Socket()) {
            InetSocketAddress target = new InetSocketAddress(HOSTS[hostIndex], PORT);
            long start = SystemClock.elapsedRealtimeNanos();
            socket.connect(target, TIMEOUT_MS);
            return (int) ((SystemClock.elapsedRealtimeNanos() - start) / 1_000_000L);
        } catch (IOException | RuntimeException error) {
            hostIndex = (hostIndex + 1) % HOSTS.length;
            return -1;
        }
    }
}
