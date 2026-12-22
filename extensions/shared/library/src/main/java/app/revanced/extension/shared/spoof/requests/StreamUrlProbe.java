package app.revanced.extension.shared.spoof.requests;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks that a stream URL returned by a spoofed client is actually fetchable.
 * <p>
 * A client can return a player response with status OK and formats, while the stream host
 * (googlevideo) then rejects the URLs (403, or throttled/blocked without a PoToken).
 * Without this check such a client is accepted and playback fails with no fallback.
 * <p>
 * Pure Java, no Android dependencies, so it can be unit tested on a plain JVM.
 */
public final class StreamUrlProbe {

    /**
     * Result of a probe.
     */
    public enum Result {
        /** Server returned stream bytes (200 or 206). */
        PLAYABLE,
        /** Server explicitly rejected the URL (4xx / 5xx). The client should be skipped. */
        REJECTED,
        /**
         * Could not tell (timeout, network error). Do not skip the client for this:
         * the user may simply be offline, and skipping would hide the real error.
         */
        UNKNOWN
    }

    private StreamUrlProbe() {
    }

    /**
     * @param streamUrl     Stream URL from the player response.
     * @param timeoutMillis Connect and read timeout.
     */
    public static Result probe(String streamUrl, int timeoutMillis) {
        return probe(streamUrl, null, timeoutMillis);
    }

    /**
     * @param userAgent User agent of the client that produced the URL. Stream hosts can reject
     *                  URLs requested with a different user agent. Null to use the default.
     */
    public static Result probe(String streamUrl, String userAgent, int timeoutMillis) {
        return probeRange(streamUrl, userAgent, 0, 1, timeoutMillis);
    }

    /**
     * Requests only a few bytes at an offset. Never downloads media.
     */
    private static Result probeRange(String streamUrl, String userAgent,
                                     long firstByte, long lastByte, int timeoutMillis) {
        if (streamUrl == null || streamUrl.isEmpty()) return Result.REJECTED;

        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(streamUrl).openConnection();
            if (userAgent != null) connection.setRequestProperty("User-Agent", userAgent);
            connection.setConnectTimeout(timeoutMillis);
            connection.setReadTimeout(timeoutMillis);
            connection.setRequestProperty("Range", "bytes=" + firstByte + "-" + lastByte);

            final int code = connection.getResponseCode();
            if (code == 200 || code == 206) return Result.PLAYABLE;
            if (code >= 400) return Result.REJECTED;
            return Result.UNKNOWN;
        } catch (IOException ex) {
            return Result.UNKNOWN;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static final Pattern CONTENT_LENGTH_PARAMETER = Pattern.compile("[?&]clen=(\\d+)");

    /**
     * Stream hosts can serve the first chunk of a stream and then refuse the rest
     * (observed with the Android VR 1.65 and iOS clients, which need a proof of origin token).
     * A start-only probe accepts those, and playback then dies partway through.
     * This also probes the end of the stream, using the content length in the URL.
     *
     * @return The worst result: REJECTED if any probe was rejected, otherwise UNKNOWN if any
     * probe could not tell, otherwise PLAYABLE.
     */
    public static Result probeWholeStream(String streamUrl, String userAgent, int timeoutMillis) {
        Result start = probe(streamUrl, userAgent, timeoutMillis);
        if (start != Result.PLAYABLE) return start;

        Matcher matcher = streamUrl == null ? null : CONTENT_LENGTH_PARAMETER.matcher(streamUrl);
        if (matcher == null || !matcher.find()) return start;

        long length;
        try {
            length = Long.parseLong(matcher.group(1));
        } catch (NumberFormatException ex) {
            return start;
        }
        if (length < 4096) return start; // Small enough that the start probe covers it.

        Result end = probeRange(streamUrl, userAgent, length - 2, length - 1, timeoutMillis);
        if (end == Result.REJECTED) return Result.REJECTED;
        return end == Result.PLAYABLE ? Result.PLAYABLE : Result.UNKNOWN;
    }

    /**
     * @return True if the client should be skipped because its streams are rejected.
     */
    public static boolean shouldSkipClient(String streamUrl, int timeoutMillis) {
        return probe(streamUrl, timeoutMillis) == Result.REJECTED;
    }

    public static boolean shouldSkipClient(String streamUrl, String userAgent, int timeoutMillis) {
        return probeWholeStream(streamUrl, userAgent, timeoutMillis) == Result.REJECTED;
    }
}
