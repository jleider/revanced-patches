package app.revanced.extension.syncforreddit;

import android.content.Context;
import android.content.Intent;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import app.revanced.extension.shared.Logger;
import okhttp3.HttpUrl;

/**
 * Reddit removed r/random and r/randnsfw (404). Fetch a pool of subreddits instead and hand
 * RandomRequest's parser the {"data":{"children":[{"data":{"subreddit":...}}]}} it expects.
 */
@SuppressWarnings("unused")
public final class FixRandomSubredditPatch {
    private static final String SFW = "https://oauth.reddit.com/subreddits/popular.json?limit=100&revanced_random=sfw";
    private static final String NSFW =
            "https://oauth.reddit.com/subreddits/search.json?q=nsfw&include_over_18=on&limit=100&revanced_random=nsfw";
    private static final Random RANDOM = new Random();
    /** Resolves the relative subreddit links Sync also accepts, such as /r/random. */
    private static final HttpUrl REDDIT = HttpUrl.parse("https://www.reddit.com/");
    /** The path of r/random, r/randnsfw or Sync's own r/random_nsfw; group 1 is the name. */
    private static final Pattern RANDOM_PATH = Pattern.compile("(?i)^/r/(random|randnsfw|random_nsfw)/?$");

    private FixRandomSubredditPatch() {
    }

    private static boolean isRedditHost(HttpUrl url) {
        return url.host().equals("reddit.com") || url.host().endsWith(".reddit.com");
    }

    /** Injection point. */
    public static String rewriteUrl(String url) {
        try {
            HttpUrl parsed = url == null ? null : HttpUrl.parse(url);
            if (parsed == null || !isRedditHost(parsed)) {
                return url;
            }
            String path = parsed.encodedPath();
            if (path.endsWith("/r/random.json")) {
                return SFW;
            }
            if (path.endsWith("/r/randnsfw.json")) {
                return NSFW;
            }
            return url;
        } catch (Exception ex) {
            Logger.printException(() -> "Could not rewrite the random subreddit URL", ex);
            return url;
        }
    }

    /** Injection point. Throws on an empty pool so the existing parser reports a ParseError. */
    public static String convert(String body, String url) throws JSONException {
        try {
            if (url == null || !url.contains("revanced_random=")) {
                return body;
            }
            boolean nsfw = url.contains("revanced_random=nsfw");
            JSONArray children = new JSONObject(body).getJSONObject("data").getJSONArray("children");
            LinkedHashSet<String> names = new LinkedHashSet<>();
            for (int i = 0; i < children.length(); i++) {
                JSONObject data = children.getJSONObject(i).optJSONObject("data");
                if (data == null || !data.has("over18")) {
                    continue;
                }
                String name = data.optString("display_name");
                if (!name.matches("[A-Za-z0-9_]{2,21}")) {
                    continue;
                }
                if (data.optBoolean("over18") == nsfw) {
                    names.add(name);
                }
            }
            if (names.isEmpty()) {
                throw new JSONException("No random subreddit candidates");
            }
            List<String> pool = new ArrayList<>(names);
            String pick = pool.get(RANDOM.nextInt(pool.size()));
            return new JSONObject().put("data", new JSONObject().put("children",
                    new JSONArray().put(new JSONObject().put("data",
                            new JSONObject().put("subreddit", pick))))).toString();
        } catch (Exception ex) {
            Logger.printException(() -> "Could not parse the random subreddit listing", ex);
            // Sync's Volley parser reports this as a parse error.
            throw ex;
        }
    }

    /** The random subreddit a link points to ("random" or "random_nsfw"), or null. */
    static String randomName(String link) {
        HttpUrl url = link == null ? null : REDDIT.resolve(link);
        if (url == null || !isRedditHost(url)) {
            return null;
        }
        Matcher m = RANDOM_PATH.matcher(url.encodedPath());
        if (!m.find()) {
            return null;
        }
        return m.group(1).equalsIgnoreCase("random") ? "random" : "random_nsfw";
    }

    /**
     * Injection point.
     * MainActivity opens a subreddit link given to it (an external reddit.com/r/... link) as a plain
     * listing, which 404s for r/random. Reporting "not a subreddit link" sends it through Sync's link
     * handler instead, which shows the Random sheet.
     */
    public static boolean isListableSubredditLink(boolean isSubredditLink, String link) {
        try {
            return isSubredditLink && randomName(link) == null;
        } catch (Exception ex) {
            Logger.printException(() -> "Could not check the random subreddit link", ex);
            return isSubredditLink;
        }
    }

    /** Injection point. LinkHandler's subreddit name: Reddit's r/randnsfw is Sync's random_nsfw. */
    public static String normalizeSubreddit(String name) {
        return "randnsfw".equalsIgnoreCase(name) ? "random_nsfw" : name;
    }

    /**
     * Injection point.
     * The Random sheet needs one of Sync's activities. A random link arriving with another context
     * (IntentActivity when Sync was already running) is handed to MainActivity, which shows it.
     * True = handled here.
     */
    public static boolean openRandomInSync(Context context, String link) {
        try {
            if (context == null || randomName(link) == null) {
                return false;
            }
            Class<?> base = Class.forName("com.laurencedawson.reddit_sync.ui.activities.BaseActivity");
            if (base.isInstance(context)) {
                return false;
            }
            // MainActivity, not HomeActivity: HomeActivity roots Sync's task, so starting it again only
            // brings the task to the front and the link is dropped.
            Intent intent = new Intent().setClassName(context, "com.laurencedawson.reddit_sync.ui.activities.MainActivity")
                    .putExtra("link", link);
            if (!(context instanceof android.app.Activity)) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            context.startActivity(intent);
            return true;
        } catch (Throwable ex) {
            Logger.printException(() -> "Could not open the random subreddit in Sync", ex);
            return false;
        }
    }
}
