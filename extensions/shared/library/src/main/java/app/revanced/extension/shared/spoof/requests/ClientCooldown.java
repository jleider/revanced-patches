package app.revanced.extension.shared.spoof.requests;

import java.util.HashMap;
import java.util.Map;

/**
 * Remembers spoof clients that keep returning unusable responses, so every video does not
 * repeat requests that are known to fail (e.g. a client that is bot checked on this network).
 * <p>
 * A client is put on cooldown after {@link #failureThreshold} failures in a row. When the
 * cooldown expires the client is tried again once: a success clears it, another failure
 * puts it straight back on cooldown.
 * <p>
 * Pure Java, no Android dependencies, so it can be unit tested on a plain JVM.
 *
 * @param <K> Client key type.
 */
public final class ClientCooldown<K> {

    private static final class State {
        int consecutiveFailures;
        long blockedUntilMillis;
    }

    private final int failureThreshold;
    private final long cooldownMillis;
    private final Map<K, State> states = new HashMap<>();

    /**
     * @param failureThreshold Failures in a row before a client is put on cooldown. Must be at least 1.
     * @param cooldownMillis   How long a client is skipped.
     */
    public ClientCooldown(int failureThreshold, long cooldownMillis) {
        if (failureThreshold < 1) throw new IllegalArgumentException("failureThreshold < 1");
        if (cooldownMillis < 0) throw new IllegalArgumentException("cooldownMillis < 0");
        this.failureThreshold = failureThreshold;
        this.cooldownMillis = cooldownMillis;
    }

    /**
     * @return If the client is on cooldown and should not be tried right now.
     */
    public synchronized boolean shouldSkip(K client, long nowMillis) {
        State state = states.get(client);
        return state != null && nowMillis < state.blockedUntilMillis;
    }

    /**
     * Call when the client returned a response that cannot be used.
     * Do not call for network errors, since those say nothing about the client.
     */
    public synchronized void recordFailure(K client, long nowMillis) {
        State state = states.get(client);
        if (state == null) {
            state = new State();
            states.put(client, state);
        }
        // Cap the counter so it cannot overflow.
        if (state.consecutiveFailures < failureThreshold) state.consecutiveFailures++;
        if (state.consecutiveFailures >= failureThreshold) {
            state.blockedUntilMillis = nowMillis + cooldownMillis;
        }
    }

    /**
     * Call when the client returned usable streams.
     */
    public synchronized void recordSuccess(K client) {
        states.remove(client);
    }

    /**
     * Forget everything, e.g. when the client order setting changes.
     */
    public synchronized void clear() {
        states.clear();
    }
}
