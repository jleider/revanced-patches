package app.revanced.extension.syncforreddit;

import app.revanced.extension.shared.Logger;
import okhttp3.HttpUrl;

/**
 * oauth.reddit.com/r/a+b/hot now answers 301 -> https://www.reddit.com/ (the homepage, an HTML
 * block page for API clients). The same listing with the '+' percent-encoded, /r/a%2Bb/hot, still
 * returns the combined feed for every sort and for restricted search. Only the path is touched:
 * in the query string '+' means a space (search terms).
 */
@SuppressWarnings("unused")
public final class FixCombinedSubredditsPatch {
    private FixCombinedSubredditsPatch() {
    }

    /** Injection point. */
    public static String fixUrl(String url) {
        try {
            HttpUrl parsed = url == null ? null : HttpUrl.parse(url);
            if (parsed == null || !(parsed.host().equals("reddit.com") || parsed.host().endsWith(".reddit.com"))) {
                return url;
            }
            String path = parsed.encodedPath();
            if (path.indexOf('+') < 0) {
                return url;
            }
            return parsed.newBuilder().encodedPath(path.replace("+", "%2B")).build().toString();
        } catch (Exception ex) {
            Logger.printException(() -> "Could not rewrite the combined subreddit URL", ex);
            return url;
        }
    }
}
