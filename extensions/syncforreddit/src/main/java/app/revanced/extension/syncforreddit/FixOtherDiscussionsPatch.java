package app.revanced.extension.syncforreddit;

import app.revanced.extension.shared.Logger;
import okhttp3.HttpUrl;

/**
 * "Other discussions" used the logged-out https://ssl.reddit.com/submit.json?url=<url>, which now
 * 301s to www.reddit.com (an HTML block page). OAuth search with url:<url> returns the posts of
 * that link as a single Listing, the shape OAuthPostsRequest already parses, and keeps the token.
 */
@SuppressWarnings("unused")
public final class FixOtherDiscussionsPatch {
    private FixOtherDiscussionsPatch() {
    }

    /** Injection point. */
    public static String rewriteUrl(String url) {
        try {
            HttpUrl parsed = url == null ? null : HttpUrl.parse(url);
            // Accept any Reddit hostname because the Spoof client patch rewrites ssl.reddit.com.
            if (parsed == null || !parsed.isHttps() || !parsed.encodedPath().equals("/submit.json")
                    || !(parsed.host().equals("reddit.com") || parsed.host().endsWith(".reddit.com"))) {
                return url;
            }
            String link = parsed.queryParameter("url");
            if (link == null) {
                return url;
            }
            HttpUrl.Builder search = new HttpUrl.Builder()
                    .scheme("https")
                    .host("oauth.reddit.com")
                    .addPathSegment("search.json")
                    .addQueryParameter("q", "url:" + link)
                    .addQueryParameter("type", "link")
                    .addQueryParameter("include_over_18", "on")
                    .addQueryParameter("limit", "25");
            String after = parsed.queryParameter("after");
            if (after != null && after.matches("t3_[a-z0-9]+")) {
                search.addQueryParameter("after", after);
            }
            return search.build().toString();
        } catch (Exception ex) {
            Logger.printException(() -> "Could not rewrite the other-discussions URL", ex);
            return url;
        }
    }
}
