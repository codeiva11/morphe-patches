package app.morphe.extension.shared.updater;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GitHubReleaseChecker {

    private static final String TAG = "MorpheUpdater";
    private static final String DEFAULT_RELEASES_URL = "https://api.github.com/repos/codeiva11/Morphe-AutoBuilds/releases/tags/latest";
    private static final String META_APP_PREFIX = "app.morphe.updater.APP_PREFIX";
    private static boolean hasCheckedThisSession = false;
    private static final AtomicBoolean isSilentDownloading = new AtomicBoolean(false);

    // Background silent-download scheduling (JobScheduler, no new
    // dependency, no foreground service).
    //
    // The periodic job is enqueued once from the onCreate hook and then runs
    // on its own: it checks the release API and silently downloads +
    // verifies the update into the private cache dir, even if the app is
    // never opened again. setPersisted(true) makes the job survive the phone
    // being switched off and on (it needs RECEIVE_BOOT_COMPLETED, added to
    // the manifest by the update-checker resource patch). NETWORK_TYPE_ANY
    // means any network, mobile data included — the updater is allowed to
    // download on mobile data.
    //
    // When a verified update is ready and the app is NOT open, the popup is
    // shown over the home screen / whatever app is in front, via the
    // SYSTEM_ALERT_WINDOW overlay (UpdateOverlayPopup). Android 10+ forbids
    // background activity launches, so a dialog Activity cannot be started
    // from the job; the overlay window is the only mechanism that can show
    // the popup immediately without opening the app. It needs the one-time
    // "Display over other apps" grant (SYSTEM_ALERT_WINDOW, declared by the
    // update-checker resource patch; the user grants it once in Settings —
    // the onCreate hook prompts for it). Until it is granted, the popup
    // still appears on the next app open, and an ongoing notification (no
    // POST_NOTIFICATIONS declared; best-effort on Android 13+) stays in the
    // shade until the update is installed. On Android 13+ a sideloaded app
    // cannot turn the toggle on until "Allow restricted settings" is enabled
    // from its App info screen (⋮ menu) — no code can bypass that OS
    // restriction, so the prompt guides the user there (see
    // UpdateOverlayPopup.maybePromptOverlayPermission: "App info" button).
    private static final int BACKGROUND_JOB_ID = 0x4D4F5250; // 'MORP'
    private static final long BACKGROUND_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L; // 6 hours
    private static final String BACKGROUND_PREFS_NAME = "morphe_updater";
    private static final String BACKGROUND_PREF_RELEASE_URL = "release_api_url";

    // The Activity that last ran or resumed in this process, held weakly so it can
    // never leak. Registering ActivityLifecycleCallbacks ensures splash/trampoline
    // Activities or background->foreground resumes always surface the "Install Update"
    // dialog cleanly on the active foreground Activity without any overlay permission prompt.
    private static WeakReference<Activity> currentActivityRef;
    private static WeakReference<Activity> resumedActivityRef;
    private static final AtomicBoolean lifecycleTrackerRegistered = new AtomicBoolean(false);
    private static final Object pendingPromptLock = new Object();
    private static PendingUpdatePrompt pendingUpdatePrompt;

    private static final class PendingUpdatePrompt {
        final String newVersion;
        final File apkFile;
        final String currentVersion;
        final boolean isRebuild;
        final String assetName;

        PendingUpdatePrompt(String newVersion, File apkFile, String currentVersion,
                            boolean isRebuild, String assetName) {
            this.newVersion = newVersion;
            this.apkFile = apkFile;
            this.currentVersion = currentVersion;
            this.isRebuild = isRebuild;
            this.assetName = assetName;
        }
    }

    // Morphe accent for dialog action buttons. The stock DeviceDefault dialog theme
    // resolves its button color from the OEM theme, which on some devices (e.g. OnePlus)
    // is a dark navy that is unreadable on the dark dialog background. Use the same
    // M3 teal as the Morphe Settings accent (PhenotypeFlagManager.Theme.primary):
    // dark 0xFF4CDAC6, light 0xFF006A60.
    private static final int MORPHE_TEAL_DARK = 0xFF4CDAC6;
    private static final int MORPHE_TEAL_LIGHT = 0xFF006A60;

    private static int getDialogButtonTextColor(Context context) {
        try {
            int nightModeFlags = context.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            if (nightModeFlags == android.content.res.Configuration.UI_MODE_NIGHT_YES) {
                return MORPHE_TEAL_DARK;
            } else {
                return MORPHE_TEAL_LIGHT;
            }
        } catch (Exception e) {
            return MORPHE_TEAL_DARK;
        }
    }

    static void styleDialogButtons(AlertDialog dialog) {
        if (dialog == null) return;
        try {
            int color = getDialogButtonTextColor(dialog.getContext());
            Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (positive != null) positive.setTextColor(color);
            Button negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            if (negative != null) negative.setTextColor(color);
            Button neutral = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
            if (neutral != null) neutral.setTextColor(color);
        } catch (Exception ignored) {}
    }

    // Silent-download timeouts: a ~147 MB APK on mobile data stalls between
    // reads far longer than 20 s. 30 s connect / 120 s read is generous
    // enough for slow mobile, yet still bounded so a dead connection aborts
    // instead of hanging forever. (Read timeout applies per read() call,
    // not to the whole download.)
    private static final int SILENT_CONNECT_TIMEOUT_MS = 30000;
    private static final int SILENT_READ_TIMEOUT_MS = 120000;

    public static void checkUpdateOnStartup(final Context context) {
        checkUpdateOnStartup(context, DEFAULT_RELEASES_URL);
    }

    private static boolean isActivityAlive(Activity activity) {
        return activity != null && !activity.isFinishing()
                && (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN_MR1 || !activity.isDestroyed());
    }

    private static Activity getAliveActivity(WeakReference<Activity> ref) {
        Activity activity = (ref != null) ? ref.get() : null;
        return isActivityAlive(activity) ? activity : null;
    }

    private static void ensureLifecycleTracker(Context context) {
        if (context == null || lifecycleTrackerRegistered.get()) {
            return;
        }
        Context appContext = context.getApplicationContext();
        if (appContext == null) appContext = context;
        if (!(appContext instanceof Application)) {
            return;
        }
        if (!lifecycleTrackerRegistered.compareAndSet(false, true)) {
            return;
        }
        try {
            ((Application) appContext).registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                @Override
                public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                    currentActivityRef = new WeakReference<>(activity);
                }

                @Override
                public void onActivityStarted(Activity activity) {
                    currentActivityRef = new WeakReference<>(activity);
                }

                @Override
                public void onActivityResumed(Activity activity) {
                    currentActivityRef = new WeakReference<>(activity);
                    resumedActivityRef = new WeakReference<>(activity);
                    flushPendingUpdatePrompt(activity);
                }

                @Override
                public void onActivityPaused(Activity activity) {
                    if (resumedActivityRef != null && resumedActivityRef.get() == activity) {
                        resumedActivityRef = null;
                    }
                }

                @Override
                public void onActivityStopped(Activity activity) {}

                @Override
                public void onActivitySaveInstanceState(Activity activity, Bundle outState) {}

                @Override
                public void onActivityDestroyed(Activity activity) {
                    if (currentActivityRef != null && currentActivityRef.get() == activity) {
                        currentActivityRef = null;
                    }
                    if (resumedActivityRef != null && resumedActivityRef.get() == activity) {
                        resumedActivityRef = null;
                    }
                }
            });
        } catch (Exception e) {
            lifecycleTrackerRegistered.set(false);
        }
    }

    private static void flushPendingUpdatePrompt(final Activity activity) {
        if (!isActivityAlive(activity)) return;
        final PendingUpdatePrompt prompt;
        synchronized (pendingPromptLock) {
            prompt = pendingUpdatePrompt;
            if (prompt == null) return;
            pendingUpdatePrompt = null;
        }
        if (prompt.apkFile == null || !prompt.apkFile.exists()) return;
        UpdateOverlayPopup.removeOverlay();
        showReadyToInstallDialog(activity, prompt.newVersion, prompt.apkFile,
                prompt.currentVersion, prompt.isRebuild, prompt.assetName);
    }

    public static void checkUpdateOnStartup(final Context context, final String customUrl) {
        if (context == null) {
            return;
        }
        ensureLifecycleTracker(context);
        if (context instanceof Activity) {
            currentActivityRef = new WeakReference<>((Activity) context);
        }

        final String targetUrl = (customUrl != null && !customUrl.isEmpty() && !"null".equalsIgnoreCase(customUrl))
                ? customUrl : DEFAULT_RELEASES_URL;

        // Enqueue the persisted background check (idempotent): after the
        // first launch the update is downloaded without opening the app.
        scheduleBackgroundUpdateCheck(context.getApplicationContext(), targetUrl);

        if (hasCheckedThisSession) {
            return;
        }
        hasCheckedThisSession = true;

        runUpdateCheck(context, targetUrl, null);
    }

    /**
     * Background entry point, called by {@link UpdateCheckJobService}.
     * No session gate: it checks the release API and silently downloads +
     * verifies the update into the private cache dir. If the app happens to
     * be open when a download finishes, the install popup is shown from the
     * live Activity; otherwise it is shown over the home screen / current
     * app via the SYSTEM_ALERT_WINDOW overlay (plus an ongoing notification)
     * — the user never has to open the app to see it.
     * {@code onFinished} runs exactly once when the check (and any download
     * it started) is done, so the job can report completion.
     */
    public static void checkUpdateInBackground(final Context context, final Runnable onFinished) {
        checkUpdateInBackground(context, null, onFinished);
    }

    public static void checkUpdateInBackground(final Context context, final String customUrl,
                                               final Runnable onFinished) {
        if (context == null) {
            if (onFinished != null) onFinished.run();
            return;
        }
        String targetUrl = customUrl;
        if (targetUrl == null || targetUrl.isEmpty()) {
            targetUrl = readPersistedReleaseUrl(context);
        }
        if (targetUrl == null || targetUrl.isEmpty()) {
            targetUrl = DEFAULT_RELEASES_URL;
        }
        runUpdateCheck(context.getApplicationContext(), targetUrl, onFinished);
    }

    /**
     * Enqueues the persisted periodic background update check, once per
     * install. Safe to call on every cold start: if the job is already
     * scheduled this is a no-op.
     */
    public static void scheduleBackgroundUpdateCheck(Context context, String releaseUrl) {
        try {
            Context appContext = context.getApplicationContext();
            if (appContext == null) appContext = context;
            // Persist the release URL: the background service runs without
            // the hook's arguments, so it reads the URL back from here.
            if (releaseUrl != null && !releaseUrl.isEmpty()) {
                appContext.getSharedPreferences(BACKGROUND_PREFS_NAME, Context.MODE_PRIVATE)
                        .edit().putString(BACKGROUND_PREF_RELEASE_URL, releaseUrl).apply();
            }
            JobScheduler scheduler = (JobScheduler) appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (scheduler == null) return;
            if (scheduler.getPendingJob(BACKGROUND_JOB_ID) != null) return; // already scheduled
            JobInfo.Builder builder = new JobInfo.Builder(BACKGROUND_JOB_ID,
                    new ComponentName(appContext, UpdateCheckJobService.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(BACKGROUND_CHECK_INTERVAL_MS);
            int result;
            try {
                // Persisted: the job survives the phone being switched off
                // and on. Requires RECEIVE_BOOT_COMPLETED (added by the
                // update-checker resource patch).
                result = scheduler.schedule(builder.setPersisted(true).build());
            } catch (SecurityException se) {
                Log.w(TAG, "Persisted job not permitted, scheduling non-persisted job", se);
                result = scheduler.schedule(builder.setPersisted(false).build());
            }
            if (result != JobScheduler.RESULT_SUCCESS) {
                Log.w(TAG, "Background update check scheduling returned " + result);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to schedule background update check", e);
        }
    }

    private static String readPersistedReleaseUrl(Context context) {
        try {
            Context appContext = context.getApplicationContext();
            if (appContext == null) appContext = context;
            return appContext.getSharedPreferences(BACKGROUND_PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(BACKGROUND_PREF_RELEASE_URL, null);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * The shared check + silent-download flow. Runs on its own thread.
     * {@code onFinished} is signalled exactly once: at every terminal point
     * except when a silent download is started, in which case the
     * downloader signals on completion instead. A live Activity (the one
     * from the onCreate hook, if still alive) is used for the install popup;
     * with no live Activity the run stays silent.
     */
    private static void runUpdateCheck(final Context context, final String targetUrl,
                                       final Runnable onFinished) {
        final AtomicBoolean signalled = new AtomicBoolean(false);
        final Runnable signalFinished = new Runnable() {
            @Override
            public void run() {
                if (signalled.compareAndSet(false, true) && onFinished != null) {
                    onFinished.run();
                }
            }
        };

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    URL url = new URL(targetUrl);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setRequestProperty("User-Agent", "Morphe-Patched-App");
                    conn.setRequestProperty("Accept", "application/vnd.github.v3+json");
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);

                    int responseCode = conn.getResponseCode();
                    if (responseCode == 404 && targetUrl.contains("/releases/tags/latest")) {
                        // Fallback to /releases/latest if release tag endpoint is different
                        URL fallbackUrl = new URL(targetUrl.replace("/releases/tags/latest", "/releases/latest"));
                        conn.disconnect();
                        conn = (HttpURLConnection) fallbackUrl.openConnection();
                        conn.setRequestMethod("GET");
                        conn.setRequestProperty("User-Agent", "Morphe-Patched-App");
                        conn.setRequestProperty("Accept", "application/vnd.github.v3+json");
                        conn.setConnectTimeout(10000);
                        conn.setReadTimeout(10000);
                        responseCode = conn.getResponseCode();
                    }

                    if (responseCode != 200) {
                        signalFinished.run();
                        return;
                    }

                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                    reader.close();

                    JSONObject releaseJson = new JSONObject(sb.toString());
                    JSONArray assets = releaseJson.optJSONArray("assets");
                    if (assets == null || assets.length() == 0) {
                        signalFinished.run();
                        return;
                    }

                    String appPrefix = resolveAppPrefix(context);
                    if (appPrefix == null) {
                        signalFinished.run();
                        return;
                    }

                    String primaryAbi = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0)
                            ? Build.SUPPORTED_ABIS[0] : "universal";

                    String downloadUrl = null;
                    String assetUpdatedAtStr = null;
                    String matchedAssetName = null;
                    String extractedLatestVersion = null;

                    JSONObject bestAsset = findBestMatchingAsset(assets, appPrefix, primaryAbi);
                    if (bestAsset != null) {
                        matchedAssetName = bestAsset.optString("name", "");
                        downloadUrl = bestAsset.optString("browser_download_url", null);
                        assetUpdatedAtStr = bestAsset.optString("updated_at", bestAsset.optString("created_at", ""));
                        extractedLatestVersion = extractVersionFromAssetName(matchedAssetName);
                    }

                    if (downloadUrl == null || matchedAssetName == null) {
                        signalFinished.run();
                        return;
                    }

                    PackageInfo pInfo = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
                    String currentVersion = normalizeVersionString(pInfo.versionName);
                    if (currentVersion.isEmpty()) {
                        currentVersion = "0.0.0";
                    }

                    if (extractedLatestVersion == null || extractedLatestVersion.isEmpty()) {
                        String tagName = releaseJson.optString("tag_name", "");
                        extractedLatestVersion = tagName.replaceAll("[^0-9.]", "").replaceAll("^\\.|\\.$", "");
                    }

                    long assetUpdatedAtMillis = parseIso8601(assetUpdatedAtStr);
                    if (assetUpdatedAtMillis <= 0) {
                        assetUpdatedAtMillis = parseIso8601(releaseJson.optString("published_at", ""));
                    }

                    boolean isNewerVer = isNewerVersion(extractedLatestVersion, currentVersion);
                    boolean isSameVer = !extractedLatestVersion.isEmpty() && extractedLatestVersion.equals(currentVersion);

                    boolean isNewerBuild = false;
                    if (isSameVer && assetUpdatedAtMillis > 0) {
                        if (assetUpdatedAtMillis > pInfo.lastUpdateTime) {
                            isNewerBuild = true;
                        }
                    }

                    // A rolling release recreation re-uploads unchanged APKs and bumps
                    // their GitHub updated_at timestamp. Verify the installed APK's SHA-256
                    // against the published sidecar before treating a timestamp bump as
                    // a real rebuild, avoiding false "Build Update Available" prompts.
                    if (!isNewerVer && isNewerBuild && isInstalledApkIdentical(context, pInfo, downloadUrl)) {
                        isNewerBuild = false;
                    }

                    if (isNewerVer || isNewerBuild) {
                        final String finalDownloadUrl = downloadUrl;
                        final String finalCurrentVersion = currentVersion;
                        final boolean finalIsRebuild = isNewerBuild && !isNewerVer;
                        final String finalAssetName = matchedAssetName;
                        final String finalLatestVersion = extractedLatestVersion;
                        final long finalAssetTime = assetUpdatedAtMillis;

                        final String apkFileName = (matchedAssetName != null && !matchedAssetName.isEmpty())
                                ? matchedAssetName
                                : (appPrefix + "-v" + finalLatestVersion + ".apk");

                        File targetDir = getUpdateDirectory(context);
                        final File finalFile = new File(targetDir, apkFileName);

                        cleanupOldDownloads(context, apkFileName);

                        if (isVerifiedUpdateApk(context, finalFile, finalDownloadUrl)) {
                            // Already completely downloaded and valid! Show the
                            // install popup directly — instantly, with zero
                            // wait: from the live Activity if the app is
                            // open, else over the home screen / current app
                            // via the overlay (see showUpdateReady).
                            showUpdateReady(context, finalLatestVersion, finalFile,
                                    finalCurrentVersion, finalIsRebuild, finalAssetName);
                            signalFinished.run();
                        } else {
                            // Silently download the APK first, then prompt for
                            // instant install. The downloader signals
                            // completion (it owns the terminal point now).
                            downloadApkSilently(context, finalLatestVersion, finalDownloadUrl, finalCurrentVersion,
                                    finalIsRebuild, finalAssetName, finalFile, signalFinished);
                        }
                    } else {
                        cleanupOldDownloads(context, null);
                        synchronized (pendingPromptLock) {
                            pendingUpdatePrompt = null;
                        }
                        // No newer version: the update (if any was pending)
                        // is installed — clear the overlay popup and the
                        // ongoing notification.
                        UpdateOverlayPopup.removeOverlay();
                        cancelUpdateReadyNotification(context);
                        signalFinished.run();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error checking for updates", e);
                    signalFinished.run();
                }
            }
        }).start();
    }

    private static String resolveAppPrefix(Context context) {
        if (context != null) {
            try {
                android.content.pm.ApplicationInfo ai = context.getPackageManager().getApplicationInfo(
                        context.getPackageName(), PackageManager.GET_META_DATA);
                if (ai != null && ai.metaData != null) {
                    String metaPrefix = ai.metaData.getString(META_APP_PREFIX);
                    if (metaPrefix != null) {
                        metaPrefix = metaPrefix.trim();
                        if (!metaPrefix.isEmpty()) {
                            return metaPrefix;
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        return resolveAppPrefix(context != null ? context.getPackageName() : null);
    }

    private static String resolveAppPrefix(String packageName) {
        if (packageName == null) return null;

        // Excluded apps: never check or pull releases/updates
        if (packageName.contains("camscanner") || packageName.contains("intsig")) {
            return null;
        }
        if (packageName.contains("youtube.music") || packageName.equals("com.google.android.apps.youtube.music")) {
            return null;
        }
        if (packageName.contains("wps") || packageName.contains("moffice")) {
            return null;
        }

        if (packageName.contains("youtube") || packageName.equals("com.google.android.youtube")) {
            return "youtube";
        }
        if (packageName.contains("photos")) {
            return "google-photos";
        }
        if (packageName.contains("instagram")) {
            return "instagram";
        }
        if (packageName.contains("livingroom")) {
            return "prime-video-tv";
        }
        if (packageName.contains("prime") || packageName.contains("avod")) {
            return "prime-video";
        }
        if (packageName.contains("protonmail") || packageName.contains("proton.mail")) {
            return "proton-mail";
        }
        if (packageName.contains("protonvpn") || packageName.contains("proton.vpn")) {
            return "proton-vpn";
        }
        if (packageName.contains("facebook") || packageName.contains("katana")) {
            return "facebook";
        }
        if (packageName.contains("twitter") || packageName.contains("x.android")) {
            return "x-new";
        }
        if (packageName.contains("chatgpt")) {
            return "chatgpt";
        }
        if (packageName.contains("whatsapp")) {
            return "whatsapp";
        }
        if (packageName.contains("sonyliv")) {
            return "sonyliv";
        }
        if (packageName.contains("hotstar")) {
            return "jiohotstar";
        }
        if (packageName.contains("zee5") || packageName.contains("graymatrix")) {
            return "zee5";
        }
        if (packageName.contains("GoogleCamera") || packageName.contains("googlecamera")
                || packageName.contains("pixelcamera") || packageName.contains("pixel-camera")) {
            // Pixel Camera (e.g. com.google.android.GoogleCamera.morphe):
            // without this branch the prefix fell through to the raw package
            // name, which no release asset contains — so the updater could
            // never find a Pixel Camera update at all.
            return "pixel-camera";
        }
        return packageName;
    }

    private static boolean matchesAppPrefix(String assetName, String appPrefix) {
        if (assetName == null || appPrefix == null || appPrefix.isEmpty()) {
            return false;
        }
        String prefix = appPrefix + "-";
        if (!assetName.startsWith(prefix)) {
            return false;
        }
        String rest = assetName.substring(prefix.length());
        return rest.startsWith("universal-")
                || rest.startsWith("arm64-v8a-")
                || rest.startsWith("armeabi-v7a-")
                || rest.startsWith("armeabi-")
                || rest.startsWith("x86_64-")
                || rest.startsWith("x86-")
                || rest.startsWith("noarch-")
                || (rest.length() >= 2 && rest.charAt(0) == 'v' && Character.isDigit(rest.charAt(1)));
    }

    private static String normalizeVersionString(String raw) {
        if (raw == null) return "";
        // Preserve segment boundary for versions such as "6.24.15+v16.0.1.422-allAbis"
        // so "+v16" becomes ".16" instead of smashing "15" + "16" into "1516".
        String normalized = raw.replaceAll("(?i)\\+v", ".");
        return normalized.replaceAll("[^0-9.]", "").replaceAll("^\\.|\\.$", "");
    }

    private static JSONObject findBestMatchingAsset(JSONArray assets, String appPrefix, String primaryAbi) {
        if (appPrefix == null || appPrefix.isEmpty()) {
            return null;
        }
        JSONObject abiMatch = null;
        JSONObject universalMatch = null;
        JSONObject generalMatch = null;

        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.optJSONObject(i);
            if (asset == null) continue;
            String name = asset.optString("name", "");
            if (!name.endsWith(".apk")) continue;

            // Explicit safety: skip any excluded app assets
            if (name.contains("camscanner") || name.contains("youtube-music") || name.contains("wps-office")) {
                continue;
            }

            if (!matchesAppPrefix(name, appPrefix)) continue;

            if (name.contains(primaryAbi)) {
                abiMatch = asset;
                break;
            } else if (name.contains("universal")) {
                if (universalMatch == null) universalMatch = asset;
            } else {
                if (generalMatch == null) generalMatch = asset;
            }
        }

        if (abiMatch != null) return abiMatch;
        if (universalMatch != null) return universalMatch;
        return generalMatch;
    }

    private static String extractVersionFromAssetName(String assetName) {
        if (assetName == null) return null;
        Pattern p = Pattern.compile("-v([0-9]+(?:\\.[0-9]+)+(?:\\+[vV][0-9]+(?:\\.[0-9]+)+)?)");
        Matcher m = p.matcher(assetName);
        if (m.find()) {
            return normalizeVersionString(m.group(1));
        }
        return null;
    }

    private static boolean isValidApk(Context context, File apkFile) {
        if (apkFile == null || !apkFile.exists() || apkFile.length() < 1024 * 1024) {
            return false;
        }
        try {
            PackageManager pm = context.getPackageManager();
            PackageInfo info = pm.getPackageArchiveInfo(apkFile.getAbsolutePath(), 0);
            return info != null && info.packageName != null && !info.packageName.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(Locale.US, "%02x", b));
        }
        return sb.toString();
    }

    private static java.util.Set<String> getInstalledSignatureHex(Context context) {
        try {
            PackageManager pm = context.getPackageManager();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageInfo info = pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                if (info == null || info.signingInfo == null) return null;
                SigningInfo signingInfo = info.signingInfo;
                java.util.Set<String> out = new java.util.HashSet<>();
                Signature[] signers = signingInfo.getApkContentsSigners();
                if (signers != null) {
                    for (Signature s : signers) out.add(bytesToHex(s.toByteArray()));
                }
                Signature[] history = signingInfo.getSigningCertificateHistory();
                if (history != null) {
                    for (Signature s : history) out.add(bytesToHex(s.toByteArray()));
                }
                return out.isEmpty() ? null : out;
            } else {
                @SuppressWarnings("deprecation")
                PackageInfo info = pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES);
                if (info == null || info.signatures == null) return null;
                java.util.Set<String> out = new java.util.HashSet<>();
                for (Signature s : info.signatures) out.add(bytesToHex(s.toByteArray()));
                return out.isEmpty() ? null : out;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static java.util.Set<String> getArchiveSignatureHex(Context context, File apkFile) {
        try {
            PackageManager pm = context.getPackageManager();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageInfo info = pm.getPackageArchiveInfo(apkFile.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
                if (info == null || info.signingInfo == null) return null;
                Signature[] signers = info.signingInfo.getApkContentsSigners();
                if (signers == null) return null;
                java.util.Set<String> out = new java.util.HashSet<>();
                for (Signature s : signers) out.add(bytesToHex(s.toByteArray()));
                return out.isEmpty() ? null : out;
            } else {
                @SuppressWarnings("deprecation")
                PackageInfo info = pm.getPackageArchiveInfo(apkFile.getAbsolutePath(), PackageManager.GET_SIGNATURES);
                if (info == null || info.signatures == null) return null;
                java.util.Set<String> out = new java.util.HashSet<>();
                for (Signature s : info.signatures) out.add(bytesToHex(s.toByteArray()));
                return out.isEmpty() ? null : out;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean isSignatureMatch(Context context, File apkFile) {
        java.util.Set<String> installed = getInstalledSignatureHex(context);
        java.util.Set<String> archive = getArchiveSignatureHex(context, apkFile);
        if (installed == null || archive == null) return false;
        for (String sig : archive) {
            if (installed.contains(sig)) return true;
        }
        return false;
    }

    private static String computeSha256(File file) {
        InputStream in = null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            in = new BufferedInputStream(new FileInputStream(file), 131072);
            byte[] buffer = new byte[131072];
            int read;
            while ((read = in.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            return bytesToHex(digest.digest());
        } catch (Exception e) {
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) {}
        }
    }

    private static String fetchExpectedDigest(String apkDownloadUrl) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(apkDownloadUrl + ".sha256");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "Morphe-Patched-Updater");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            if (conn.getResponseCode() != 200) return null;
            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            String body = reader.readLine();
            reader.close();
            if (body == null) return null;
            String token = body.trim().split("\\s+")[0].toLowerCase(Locale.US);
            if (token.matches("[0-9a-f]{64}")) return token;
            return null;
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static boolean isPackageMatch(Context context, File apkFile) {
        try {
            PackageManager pm = context.getPackageManager();
            PackageInfo info = pm.getPackageArchiveInfo(apkFile.getAbsolutePath(), 0);
            if (info == null || info.packageName == null) return false;
            return info.packageName.equals(context.getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean isVerifiedUpdateApk(Context context, File apkFile, String apkDownloadUrl) {
        if (!isValidApk(context, apkFile)) {
            Log.i(TAG, "Update APK failed validity check");
            return false;
        }
        // All Morphe-AutoBuilds APKs share one signing key, so the signature
        // check alone cannot tell apps apart: the package-name check is the
        // only guard against installing another app's APK.
        if (!isPackageMatch(context, apkFile)) {
            Log.i(TAG, "Update APK package name does not match installed app, rejecting");
            return false;
        }
        if (!isSignatureMatch(context, apkFile)) {
            Log.i(TAG, "Update APK signature does not match installed app, rejecting");
            return false;
        }
        String expectedDigest = (apkDownloadUrl != null) ? fetchExpectedDigest(apkDownloadUrl) : null;
        if (expectedDigest != null) {
            String actualDigest = computeSha256(apkFile);
            if (actualDigest == null || !expectedDigest.equals(actualDigest)) {
                Log.i(TAG, "Update APK digest mismatch, rejecting");
                return false;
            }
        } else {
            Log.i(TAG, "No digest published for this update, signature check passed");
        }
        return true;
    }

    /**
     * Checks whether the currently installed standalone APK is already byte-for-byte
     * identical to the release asset's published {@code .sha256} sidecar.
     *
     * <p>Returns {@code false} (fail-open to normal update handling) if the installed
     * app uses split APKs, its base APK cannot be read, or no {@code .sha256} sidecar
     * is published.</p>
     */
    private static boolean isInstalledApkIdentical(Context context, PackageInfo pInfo, String apkDownloadUrl) {
        try {
            if (apkDownloadUrl == null) return false;
            android.content.pm.ApplicationInfo appInfo = (pInfo != null && pInfo.applicationInfo != null)
                    ? pInfo.applicationInfo : context.getApplicationInfo();
            if (appInfo == null || appInfo.sourceDir == null) return false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP
                    && appInfo.splitSourceDirs != null && appInfo.splitSourceDirs.length > 0) {
                return false;
            }
            File installedApk = new File(appInfo.sourceDir);
            if (!installedApk.isFile() || !installedApk.canRead()) return false;
            String expectedDigest = fetchExpectedDigest(apkDownloadUrl);
            if (expectedDigest == null) return false;
            String installedDigest = computeSha256(installedApk);
            if (expectedDigest.equals(installedDigest)) {
                Log.i(TAG, "Installed APK SHA-256 matches latest release asset; skipping identical rebuild");
                return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private static void showUpdateDialog(final Context context, final String newVersion, final String downloadUrl,
                                         final String currentVersion, final boolean isRebuild, final long assetTime,
                                         final String assetName, final String appPrefix) {
        if (!(context instanceof Activity) || ((Activity) context).isFinishing()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && ((Activity) context).isDestroyed()) {
            return;
        }

        String tempAppName = "App";
        try {
            CharSequence label = context.getPackageManager().getApplicationLabel(context.getApplicationInfo());
            if (label != null && label.length() > 0) {
                tempAppName = label.toString();
            }
        } catch (Exception ignored) {}
        final String appName = tempAppName;

        String displayName = (assetName != null && !assetName.isEmpty())
                ? assetName
                : (appPrefix + "-v" + newVersion + ".apk");

        String message;
        if (isRebuild) {
            message = "An updated build of " + appName + " (v" + newVersion + ") is available.\n\n" +
                      "Package: " + displayName + "\n\n" +
                      "Would you like to download and install this latest build?";
        } else {
            message = "A new patched version of " + appName + " is available.\n\n" +
                      "Installed version: " + currentVersion + "\n" +
                      "Latest version: " + newVersion + "\n" +
                      "Package: " + displayName + "\n\n" +
                      "Would you like to download and install it?";
        }

        AlertDialog updateDialog = new AlertDialog.Builder(context, getDialogTheme(context))
                .setTitle(isRebuild ? "Build Update Available" : "Update Available")
                .setMessage(message)
                .setPositiveButton("Update", (dialog, which) -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        boolean canInstall = false;
                        try {
                            canInstall = context.getPackageManager().canRequestPackageInstalls();
                        } catch (SecurityException se) {
                            Log.e(TAG, "Missing REQUEST_INSTALL_PACKAGES check", se);
                        }
                        if (!canInstall) {
                            AlertDialog permissionDialog = new AlertDialog.Builder(context, getDialogTheme(context))
                                    .setTitle("Permission Required")
                                    .setMessage(appName + " requires permission to install updates.\n\nPlease allow 'Install unknown apps' in the next screen, then tap Update again.")
                                    .setPositiveButton("Settings", (d, w) -> {
                                        try {
                                            Intent settingsIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                                            settingsIntent.setData(Uri.parse("package:" + context.getPackageName()));
                                            settingsIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                            context.startActivity(settingsIntent);
                                        } catch (Exception ex) {
                                            Intent genericIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                                            genericIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                            context.startActivity(genericIntent);
                                        }
                                    })
                                    .setNegativeButton("Cancel", null)
                                    .show();
                            styleDialogButtons(permissionDialog);
                            return;
                        }
                    }
                    downloadAndInstallApk(context, newVersion, downloadUrl, assetName);
                })
                .setNegativeButton("Later", null)
                .setCancelable(true)
                .show();
        styleDialogButtons(updateDialog);
    }

    private static void downloadAndInstallApk(final Context context, final String version, final String downloadUrl,
                                              final String assetName) {
        if (!(context instanceof Activity) || ((Activity) context).isFinishing()) {
            return;
        }

        final String apkFileName = (assetName != null && !assetName.isEmpty())
                ? assetName
                : ("app-v" + version + "-patched.apk");

        final float density = context.getResources().getDisplayMetrics().density;
        final int pad20 = (int) (20 * density);
        final int pad10 = (int) (10 * density);
        final int pad6 = (int) (6 * density);

        final AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(context, getDialogTheme(context));
        final Context dialogContext = dialogBuilder.getContext();

        final boolean isDark = (context.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        final int primaryTextColor = resolveThemeColor(dialogContext, android.R.attr.textColorPrimary, isDark ? 0xFFFFFFFF : 0xDE000000);
        final int secondaryTextColor = resolveThemeColor(dialogContext, android.R.attr.textColorSecondary, isDark ? 0xB3FFFFFF : 0x8A000000);

        LinearLayout layout = new LinearLayout(dialogContext);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(pad20, (int) (14 * density), pad20, pad10);

        TextView fileNameView = new TextView(dialogContext);
        fileNameView.setText(apkFileName);
        fileNameView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        fileNameView.setTypeface(null, android.graphics.Typeface.BOLD);
        fileNameView.setSingleLine(true);
        fileNameView.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        fileNameView.setTextColor(primaryTextColor);
        LinearLayout.LayoutParams fnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fileNameView.setLayoutParams(fnLp);
        layout.addView(fileNameView);

        final ProgressBar progressBar = new ProgressBar(dialogContext, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(1000);
        progressBar.setIndeterminate(true);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pbLp.setMargins(0, pad10, 0, pad10);
        progressBar.setLayoutParams(pbLp);
        layout.addView(progressBar);

        final TextView progressInfoView = new TextView(dialogContext);
        progressInfoView.setText("Connecting to server...");
        progressInfoView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        progressInfoView.setTextColor(primaryTextColor);
        LinearLayout.LayoutParams piLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        progressInfoView.setLayoutParams(piLp);
        layout.addView(progressInfoView);

        final TextView speedInfoView = new TextView(dialogContext);
        speedInfoView.setText("Speed: calculating...  •  ETA: --");
        speedInfoView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        speedInfoView.setTextColor(secondaryTextColor);
        LinearLayout.LayoutParams speedLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        speedLp.setMargins(0, pad6, 0, 0);
        speedInfoView.setLayoutParams(speedLp);
        layout.addView(speedInfoView);

        final AtomicBoolean isCancelled = new AtomicBoolean(false);
        final Handler mainHandler = new Handler(Looper.getMainLooper());

        final AlertDialog downloadDialog = dialogBuilder
                .setTitle("Downloading Update")
                .setView(layout)
                .setCancelable(false)
                .setNegativeButton("Cancel", (dialog, which) -> {
                    isCancelled.set(true);
                })
                .create();

        downloadDialog.show();
        styleDialogButtons(downloadDialog);

        new Thread(new Runnable() {
            @Override
            public void run() {
                File targetDir = getUpdateDirectory(context);
                File tempFile = new File(targetDir, apkFileName + ".tmp");
                File finalFile = new File(targetDir, apkFileName);

                if (tempFile.exists()) tempFile.delete();
                if (finalFile.exists()) finalFile.delete();

                HttpURLConnection conn = null;
                InputStream in = null;
                FileOutputStream out = null;

                try {
                    String currentUrl = downloadUrl;
                    int redirectCount = 0;
                    while (redirectCount < 7) {
                        if (isCancelled.get()) return;
                        URL url = new URL(currentUrl);
                        conn = (HttpURLConnection) url.openConnection();
                        conn.setInstanceFollowRedirects(false);
                        conn.setRequestMethod("GET");
                        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile) Morphe-Updater");
                        conn.setRequestProperty("Accept-Encoding", "identity");
                        conn.setRequestProperty("Connection", "keep-alive");
                        conn.setConnectTimeout(15000);
                        conn.setReadTimeout(20000);

                        int responseCode = conn.getResponseCode();
                        if (responseCode == HttpURLConnection.HTTP_MOVED_PERM
                                || responseCode == HttpURLConnection.HTTP_MOVED_TEMP
                                || responseCode == HttpURLConnection.HTTP_SEE_OTHER
                                || responseCode == 307
                                || responseCode == 308) {
                            String location = conn.getHeaderField("Location");
                            conn.disconnect();
                            if (location != null && !location.isEmpty()) {
                                if (location.startsWith("/")) {
                                    URL base = new URL(currentUrl);
                                    currentUrl = new URL(base.getProtocol(), base.getHost(), base.getPort(), location).toString();
                                } else {
                                    currentUrl = location;
                                }
                                redirectCount++;
                                continue;
                            }
                        }
                        break;
                    }

                    if (isCancelled.get()) return;

                    int code = conn.getResponseCode();
                    if (code != HttpURLConnection.HTTP_OK) {
                        throw new IOException("Server returned HTTP " + code);
                    }

                    final long totalBytes = conn.getContentLength();
                    in = new BufferedInputStream(conn.getInputStream(), 131072);
                    out = new FileOutputStream(tempFile);

                    byte[] buffer = new byte[131072];
                    int bytesRead;
                    long downloadedBytes = 0;

                    long startTime = System.currentTimeMillis();
                    long lastSpeedCalcTime = startTime;
                    long bytesSinceLastSpeed = 0;
                    double currentSpeedBps = 0.0;
                    long lastUiUpdate = 0;

                    while ((bytesRead = in.read(buffer)) != -1) {
                        if (isCancelled.get()) {
                            tempFile.delete();
                            return;
                        }

                        out.write(buffer, 0, bytesRead);
                        downloadedBytes += bytesRead;
                        bytesSinceLastSpeed += bytesRead;

                        long now = System.currentTimeMillis();
                        if (now - lastSpeedCalcTime >= 500) {
                            long elapsed = now - lastSpeedCalcTime;
                            currentSpeedBps = (bytesSinceLastSpeed * 1000.0) / elapsed;
                            lastSpeedCalcTime = now;
                            bytesSinceLastSpeed = 0;
                        }

                        if (now - lastUiUpdate >= 80) {
                            lastUiUpdate = now;
                            final long curBytes = downloadedBytes;
                            final double speed = currentSpeedBps;

                            mainHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (isCancelled.get() || !downloadDialog.isShowing()) return;

                                    if (totalBytes > 0) {
                                        progressBar.setIndeterminate(false);
                                        int permille = (int) ((curBytes * 1000L) / totalBytes);
                                        progressBar.setProgress(permille);

                                        double pct = (curBytes * 100.0) / totalBytes;
                                        double curMb = curBytes / (1024.0 * 1024.0);
                                        double totMb = totalBytes / (1024.0 * 1024.0);
                                        progressInfoView.setText(String.format(Locale.US, "%.1f%%  (%.1f / %.1f MB)", pct, curMb, totMb));

                                        if (speed > 1024) {
                                            long remainingBytes = totalBytes - curBytes;
                                            long etaSeconds = (long) (remainingBytes / speed);
                                            String speedStr = speed > (1024 * 1024)
                                                    ? String.format(Locale.US, "%.1f MB/s", speed / (1024.0 * 1024.0))
                                                    : String.format(Locale.US, "%.0f KB/s", speed / 1024.0);
                                            String etaStr = etaSeconds >= 60
                                                    ? String.format(Locale.US, "%dm %ds", etaSeconds / 60, etaSeconds % 60)
                                                    : String.format(Locale.US, "%ds", etaSeconds);
                                            speedInfoView.setText(String.format(Locale.US, "Speed: %s  •  ETA: %s", speedStr, etaStr));
                                        }
                                    } else {
                                        progressBar.setIndeterminate(true);
                                        double curMb = curBytes / (1024.0 * 1024.0);
                                        progressInfoView.setText(String.format(Locale.US, "Downloaded %.1f MB", curMb));
                                    }
                                }
                            });
                        }
                    }

                    out.flush();
                    out.close();
                    out = null;
                    in.close();
                    in = null;

                    if (isCancelled.get()) {
                        tempFile.delete();
                        return;
                    }

                    if (!tempFile.renameTo(finalFile)) {
                        boolean copied = copyFile(tempFile, finalFile);
                        tempFile.delete();
                        if (!copied) {
                            throw new IOException("Failed to save downloaded APK to destination file");
                        }
                    }

                    // Download complete! Verify before install, then dismiss progress and trigger install
                    if (!isVerifiedUpdateApk(context, finalFile, downloadUrl)) {
                        Log.i(TAG, "Downloaded APK failed verification; discarding");
                        finalFile.delete();
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    if (downloadDialog.isShowing()) {
                                        downloadDialog.dismiss();
                                    }
                                } catch (Exception ignored) {}

                                showDownloadErrorDialog(context, "Update verification failed (signature or digest mismatch). The downloaded file was discarded.");
                            }
                        });
                        return;
                    }

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (downloadDialog.isShowing()) {
                                    downloadDialog.dismiss();
                                }
                            } catch (Exception ignored) {}

                            installApk(context, finalFile);
                        }
                    });

                } catch (Exception e) {
                    Log.e(TAG, "Download error", e);
                    final String errorMsg = (e.getMessage() != null) ? e.getMessage() : "Network error";
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (downloadDialog.isShowing()) {
                                    downloadDialog.dismiss();
                                }
                            } catch (Exception ignored) {}

                            if (!isCancelled.get()) {
                                showDownloadErrorDialog(context, errorMsg);
                            }
                        }
                    });
                } finally {
                    try { if (in != null) in.close(); } catch (Exception ignored) {}
                    try { if (out != null) out.close(); } catch (Exception ignored) {}
                    try { if (conn != null) conn.disconnect(); } catch (Exception ignored) {}
                }
            }
        }).start();
    }

    // Follow the release-asset redirect chain (github.com -> object storage)
    // and return the final URL, or null after too many redirects. The Range
    // header for resume must go on this final URL, not on the redirect hops.
    private static String resolveDownloadUrl(String downloadUrl) throws IOException {
        String currentUrl = downloadUrl;
        int redirectCount = 0;
        while (redirectCount < 7) {
            URL url = new URL(currentUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile) Morphe-Patched-Updater");
            conn.setRequestProperty("Accept-Encoding", "identity");
            conn.setRequestProperty("Connection", "keep-alive");
            conn.setConnectTimeout(SILENT_CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(SILENT_READ_TIMEOUT_MS);
            int responseCode = conn.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_MOVED_PERM
                    || responseCode == HttpURLConnection.HTTP_MOVED_TEMP
                    || responseCode == HttpURLConnection.HTTP_SEE_OTHER
                    || responseCode == 307
                    || responseCode == 308) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (location != null && !location.isEmpty()) {
                    if (location.startsWith("/")) {
                        URL base = new URL(currentUrl);
                        currentUrl = new URL(base.getProtocol(), base.getHost(), base.getPort(), location).toString();
                    } else {
                        currentUrl = location;
                    }
                    redirectCount++;
                    continue;
                }
            }
            conn.disconnect();
            return currentUrl;
        }
        return null;
    }

    private static HttpURLConnection openDownloadConnection(String url, long resumeFrom) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile) Morphe-Patched-Updater");
        conn.setRequestProperty("Accept-Encoding", "identity");
        conn.setRequestProperty("Connection", "keep-alive");
        conn.setConnectTimeout(SILENT_CONNECT_TIMEOUT_MS);
        conn.setReadTimeout(SILENT_READ_TIMEOUT_MS);
        if (resumeFrom > 0) {
            conn.setRequestProperty("Range", "bytes=" + resumeFrom + "-");
        }
        return conn;
    }

    // Resumable silent download.
    //
    // The old code deleted the partial .tmp (and any finished file) at the
    // start of every cold start, opened the output stream truncating, sent no
    // Range header, and aborted on any >20 s gap between reads. A ~147 MB
    // APK on mobile data therefore restarted from zero on every app launch
    // and never finished, so the "Install Update" dialog could never appear
    // — the user had to download manually every time.
    //
    // Now: the partial .tmp is kept across restarts, the download resumes
    // from its length via HTTP Range (206), and only a complete-but-wrong
    // file (signature/digest failure) is discarded. Verification gates are
    // unchanged and still fail-closed.
    private static void downloadApkSilently(final Context context, final String latestVersion,
                                            final String downloadUrl, final String currentVersion,
                                            final boolean isRebuild, final String assetName,
                                            final File finalFile, final Runnable onFinished) {
        if (!isSilentDownloading.compareAndSet(false, true)) {
            // Another silent download is already running; it signals
            // completion itself, so report finished here as well.
            if (onFinished != null) onFinished.run();
            return;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                File tempFile = new File(finalFile.getParentFile(), finalFile.getName() + ".tmp");
                // A finished file that failed verification is stale/corrupt:
                // drop it so it can never be mistaken for the update.
                // The partial .tmp is deliberately KEPT for resume.
                if (finalFile.exists()) finalFile.delete();

                HttpURLConnection conn = null;
                InputStream in = null;
                FileOutputStream out = null;

                try {
                    String finalUrl = resolveDownloadUrl(downloadUrl);
                    if (finalUrl == null) {
                        throw new IOException("Too many redirects resolving download URL");
                    }

                    long alreadyDownloaded = tempFile.exists() ? tempFile.length() : 0;

                    conn = openDownloadConnection(finalUrl, alreadyDownloaded);
                    int code = conn.getResponseCode();
                    boolean resuming = false;
                    if (code == HttpURLConnection.HTTP_PARTIAL && alreadyDownloaded > 0) {
                        // Verify the server resumed at exactly our offset.
                        String contentRange = conn.getHeaderField("Content-Range");
                        long rangeStart = -1;
                        if (contentRange != null && contentRange.startsWith("bytes ")) {
                            try {
                                rangeStart = Long.parseLong(contentRange.substring(6, contentRange.indexOf('-')));
                            } catch (Exception ignored) {}
                        }
                        if (rangeStart == alreadyDownloaded) {
                            resuming = true;
                        } else {
                            Log.i(TAG, "Server resumed at wrong offset, restarting download from zero");
                            alreadyDownloaded = 0;
                            tempFile.delete();
                            conn.disconnect();
                            conn = openDownloadConnection(finalUrl, 0);
                            code = conn.getResponseCode();
                            if (code != HttpURLConnection.HTTP_OK) {
                                throw new IOException("Server returned HTTP " + code + " after restart");
                            }
                        }
                    } else if (code == HttpURLConnection.HTTP_OK) {
                        // Server ignored Range (no resume support): restart from zero.
                        if (alreadyDownloaded > 0) {
                            Log.i(TAG, "Server does not support resume, restarting download from zero");
                            alreadyDownloaded = 0;
                            tempFile.delete();
                        }
                    } else if (code == 416) { // Range Not Satisfiable: stale partial
                        Log.i(TAG, "Partial file no longer matches server, restarting download from zero");
                        alreadyDownloaded = 0;
                        tempFile.delete();
                        conn.disconnect();
                        conn = openDownloadConnection(finalUrl, 0);
                        code = conn.getResponseCode();
                        if (code != HttpURLConnection.HTTP_OK) {
                            throw new IOException("Server returned HTTP " + code + " after restart");
                        }
                    } else {
                        throw new IOException("Server returned HTTP " + code);
                    }

                    in = new BufferedInputStream(conn.getInputStream(), 131072);
                    out = new FileOutputStream(tempFile, resuming);

                    byte[] buffer = new byte[131072];
                    int bytesRead;
                    long totalDownloaded = alreadyDownloaded;
                    while ((bytesRead = in.read(buffer)) != -1) {
                        out.write(buffer, 0, bytesRead);
                        totalDownloaded += bytesRead;
                    }
                    out.flush();
                    Log.i(TAG, "Silent download finished: " + totalDownloaded + " bytes"
                            + (resuming ? (" (resumed from " + alreadyDownloaded + ")") : ""));

                    File targetApk = finalFile;
                    if (tempFile.renameTo(finalFile) || copyFile(tempFile, finalFile)) {
                        tempFile.delete();
                    } else {
                        targetApk = tempFile;
                    }

                    if (isVerifiedUpdateApk(context, targetApk, downloadUrl)) {
                        final File readyFile = targetApk;
                        showUpdateReady(context, latestVersion, readyFile, currentVersion,
                                isRebuild, assetName);
                    } else {
                        Log.i(TAG, "Silently downloaded APK failed verification; discarding");
                        targetApk.delete();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error downloading update silently in background", e);
                    // Keep the partial .tmp: the next cold start resumes it
                    // instead of restarting a 147 MB download from zero.
                } finally {
                    isSilentDownloading.set(false);
                    try { if (out != null) out.close(); } catch (Exception ignored) {}
                    try { if (in != null) in.close(); } catch (Exception ignored) {}
                    if (conn != null) conn.disconnect();
                    if (onFinished != null) onFinished.run();
                }
            }
        }).start();
    }

    /**
     * Resolves a live Activity host for in-app dialogs, preferring the currently
     * resumed Activity tracked via Application.ActivityLifecycleCallbacks and
     * falling back to the passed Context or last created Activity.
     */
    private static Context resolveDialogContext(Context context) {
        Activity resumed = getAliveActivity(resumedActivityRef);
        if (resumed != null) {
            return resumed;
        }
        if (context instanceof Activity && isActivityAlive((Activity) context)) {
            return context;
        }
        return getAliveActivity(currentActivityRef);
    }

    /**
     * App display name, shared by the in-app dialog, the overlay popup and
     * the ongoing notification so all three always show the same name.
     * (Package-visible: used by {@link UpdateOverlayPopup}.)
     */
    static String resolveAppName(Context context) {
        String appName = null;
        try {
            CharSequence label = context.getPackageManager().getApplicationLabel(context.getApplicationInfo());
            if (label != null && label.length() > 0) {
                appName = label.toString();
            }
        } catch (Exception ignored) {}
        if (appName == null) {
            // Fall back to a display name derived from the package — never a
            // hardcoded other app's name: the old "YouTube" default showed
            // up in other apps' popups when the label lookup failed.
            try {
                appName = displayNameForPackage(context.getPackageName());
            } catch (Exception ignored) {
                appName = "Morphe";
            }
        }
        return appName;
    }

    private static String displayNameForPackage(String packageName) {
        if (packageName == null || packageName.isEmpty()) return "Morphe";
        if (packageName.contains("youtube.music") || packageName.contains("music")) return "YouTube Music";
        if (packageName.contains("youtube")) return "YouTube";
        if (packageName.contains("photos")) return "Google Photos";
        if (packageName.contains("instagram")) return "Instagram";
        if (packageName.contains("prime") || packageName.contains("avod")) return "Prime Video";
        if (packageName.contains("protonmail") || packageName.contains("proton.mail")) return "Proton Mail";
        if (packageName.contains("protonvpn") || packageName.contains("proton.vpn")) return "Proton VPN";
        if (packageName.contains("facebook") || packageName.contains("katana")) return "Facebook";
        if (packageName.contains("twitter") || packageName.contains("x.android")) return "X";
        if (packageName.contains("chatgpt")) return "ChatGPT";
        if (packageName.contains("whatsapp")) return "WhatsApp";
        if (packageName.contains("sonyliv")) return "SonyLIV";
        if (packageName.contains("hotstar")) return "JioHotstar";
        if (packageName.contains("livingroom")) return "Prime Video";
        if (packageName.contains("zee5") || packageName.contains("graymatrix")) return "ZEE5";
        if (packageName.contains("GoogleCamera") || packageName.contains("googlecamera")
                || packageName.contains("pixelcamera") || packageName.contains("pixel-camera")) {
            return "Pixel Camera";
        }
        String last = packageName.substring(packageName.lastIndexOf('.') + 1);
        if (last.isEmpty()) return packageName;
        return Character.toUpperCase(last.charAt(0)) + last.substring(1);
    }

    /**
     * The update message, shared by the in-app dialog and the overlay popup
     * so the wording can never drift between them.
     * (Package-visible: used by {@link UpdateOverlayPopup}.)
     */
    static String buildUpdateMessage(Context context, String newVersion, boolean isRebuild) {
        String appName = resolveAppName(context);
        if (isRebuild) {
            return "An updated build of " + appName + " (v" + newVersion + ") Available\n\n" +
                    "Tap 'Install' to update instantly with zero wait time.";
        }
        return "A new version of " + appName + " (v" + newVersion + ") Available\n\n" +
                "Tap 'Install' to update instantly with zero wait time.";
    }

    /**
     * The "update is ready" terminal point. App open: the existing in-app
     * "Install Update" dialog. App NOT open: the overlay popup over the home
     * screen / whatever app is in front (if "Display over other apps" is
     * granted), plus an ongoing notification that stays until the update is
     * installed. The notification is best-effort on Android 13+: no
     * POST_NOTIFICATIONS is declared, so it is silently dropped there unless
     * the user granted it; the overlay is the guaranteed channel.
     */
    private static void showUpdateReady(final Context context, final String newVersion, final File apkFile,
                                        final String currentVersion, final boolean isRebuild, final String assetName) {
        Context appContext = context.getApplicationContext();
        if (appContext == null) appContext = context;
        ensureLifecycleTracker(appContext);

        synchronized (pendingPromptLock) {
            pendingUpdatePrompt = new PendingUpdatePrompt(newVersion, apkFile, currentVersion, isRebuild, assetName);
        }

        final Activity liveResumed = getAliveActivity(resumedActivityRef);
        if (liveResumed != null || (!lifecycleTrackerRegistered.get() && resolveDialogContext(context) != null)) {
            final Context finalAppContext = appContext;
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    Activity target = getAliveActivity(resumedActivityRef);
                    if (target == null && !lifecycleTrackerRegistered.get()) {
                        Context resolved = resolveDialogContext(context);
                        if (resolved instanceof Activity) {
                            target = (Activity) resolved;
                        }
                    }
                    if (target != null) {
                        flushPendingUpdatePrompt(target);
                    } else {
                        if (UpdateOverlayPopup.canDrawOverlays(finalAppContext)) {
                            UpdateOverlayPopup.showOverlay(finalAppContext, newVersion, apkFile,
                                    currentVersion, isRebuild, assetName);
                        }
                        postUpdateReadyNotification(finalAppContext, newVersion);
                    }
                }
            });
            return;
        }

        if (UpdateOverlayPopup.canDrawOverlays(appContext)) {
            UpdateOverlayPopup.showOverlay(appContext, newVersion, apkFile, currentVersion, isRebuild, assetName);
        }
        postUpdateReadyNotification(appContext, newVersion);
    }

    private static final String UPDATE_READY_CHANNEL_ID = "morphe_update_ready";
    private static final int UPDATE_READY_NOTIFICATION_ID = 0x4D4F5251; // 'MORQ'

    /**
     * Ongoing (not swipe-dismissible) notification: the update stays visible
     * in the shade until it is installed. Tapping it opens the app, whose
     * onCreate check finds the verified file and shows the install popup
     * instantly. Never throws: notification posting must not break the
     * background job.
     */
    private static void postUpdateReadyNotification(Context context, String newVersion) {
        try {
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel channel = manager.getNotificationChannel(UPDATE_READY_CHANNEL_ID);
                if (channel == null) {
                    channel = new NotificationChannel(UPDATE_READY_CHANNEL_ID,
                            "Update available", NotificationManager.IMPORTANCE_HIGH);
                    channel.setDescription("Shows when an app update is downloaded and ready to install.");
                    manager.createNotificationChannel(channel);
                }
            }
            Intent launchIntent = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
            PendingIntent contentIntent = null;
            if (launchIntent != null) {
                launchIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    flags |= PendingIntent.FLAG_IMMUTABLE;
                }
                contentIntent = PendingIntent.getActivity(context, 0, launchIntent, flags);
            }
            int smallIcon = 0;
            try {
                smallIcon = context.getApplicationInfo().icon;
            } catch (Exception ignored) {}
            if (smallIcon == 0) smallIcon = android.R.drawable.ic_dialog_info;
            Notification.Builder builder;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                builder = new Notification.Builder(context, UPDATE_READY_CHANNEL_ID);
            } else {
                builder = new Notification.Builder(context);
            }
            builder.setSmallIcon(smallIcon)
                    .setContentTitle("Update available")
                    .setContentText(resolveAppName(context) + " v" + newVersion + " is ready to install")
                    .setOngoing(true)
                    .setAutoCancel(false);
            if (contentIntent != null) builder.setContentIntent(contentIntent);
            manager.notify(UPDATE_READY_NOTIFICATION_ID, builder.build());
        } catch (Exception e) {
            Log.e(TAG, "Failed to post update-ready notification", e);
        }
    }

    private static void cancelUpdateReadyNotification(Context context) {
        try {
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) manager.cancel(UPDATE_READY_NOTIFICATION_ID);
        } catch (Exception ignored) {}
    }

    /**
     * Opens the "Install unknown apps" setting for this app. Used by the
     * background install path, where no Activity exists to host a dialog.
     */
    static void openUnknownSourcesSettings(Context context) {
        try {
            Intent settingsIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
            settingsIntent.setData(Uri.parse("package:" + context.getPackageName()));
            settingsIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(settingsIntent);
        } catch (Exception ex) {
            try {
                Intent genericIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                genericIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(genericIntent);
            } catch (Exception ignored) {}
        }
    }

    private static void showReadyToInstallDialog(final Context context, final String newVersion, final File apkFile,
                                                 final String currentVersion, final boolean isRebuild, final String assetName) {
        if (!(context instanceof Activity) || ((Activity) context).isFinishing()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && ((Activity) context).isDestroyed()) {
            return;
        }

        String title = "Install Update";
        String message = buildUpdateMessage(context, newVersion, isRebuild);

        try {
            AlertDialog installReadyDialog = new AlertDialog.Builder(context, getDialogTheme(context))
                    .setTitle(title)
                    .setMessage(message)
                    .setPositiveButton("Install", (dialog, which) -> {
                        installApk(context, apkFile);
                    })
                    .setNegativeButton("Cancel", null)
                    .setCancelable(true)
                    .show();
            styleDialogButtons(installReadyDialog);
        } catch (Exception e) {
            Log.e(TAG, "Error displaying ready to install dialog", e);
        }
    }

    // Package-visible: called by UpdateOverlayPopup for the Install button
    // of the overlay popup. Background-safe: from a non-Activity context no
    // AlertDialog is ever shown (a dialog needs a window token); the
    // "Install unknown apps" case opens Settings directly instead, and a
    // launch failure is only logged — the overlay popup + notification stay
    // up and the next background cycle / app open shows the popup again.
    static void installApk(Context context, File apkFile) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                boolean canInstall = false;
                try {
                    canInstall = context.getPackageManager().canRequestPackageInstalls();
                } catch (SecurityException se) {
                    canInstall = false;
                }
                if (!canInstall) {
                    if (!(context instanceof Activity)) {
                        // Background (overlay popup): no Activity to host a
                        // dialog — open the setting directly. Allowed from
                        // the background: the app holds SYSTEM_ALERT_WINDOW.
                        openUnknownSourcesSettings(context);
                        return;
                    }
                    AlertDialog installPermissionDialog = new AlertDialog.Builder(context, getDialogTheme(context))
                            .setTitle("Permission Required")
                            .setMessage("Please allow 'Install unknown apps' permission to install updates instantly.")
                            .setPositiveButton("Settings", (dialog, which) -> {
                                try {
                                    Intent settingsIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                                    settingsIntent.setData(Uri.parse("package:" + context.getPackageName()));
                                    settingsIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                    context.startActivity(settingsIntent);
                                } catch (Exception ex) {
                                    Intent genericIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                                    genericIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                    context.startActivity(genericIntent);
                                }
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                    styleDialogButtons(installPermissionDialog);
                    return;
                }
            }

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            Uri uri = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                String morpheAuth = context.getPackageName() + ".morphe.updater.provider";
                if (MorpheUpdateFileProvider.isRegistered(context, morpheAuth)) {
                    uri = MorpheUpdateFileProvider.getUriForFile(morpheAuth, apkFile);
                }
                if (uri == null) {
                    try {
                        Class<?> fpClass = Class.forName("androidx.core.content.FileProvider");
                        Method getUriMethod = null;
                        try {
                            getUriMethod = fpClass.getMethod("getUriForFile", Context.class, String.class, File.class);
                        } catch (NoSuchMethodException e) {
                            for (Method m : fpClass.getDeclaredMethods()) {
                                if (java.lang.reflect.Modifier.isStatic(m.getModifiers())
                                        && m.getReturnType() == Uri.class
                                        && m.getParameterTypes().length == 3
                                        && m.getParameterTypes()[0] == Context.class
                                        && m.getParameterTypes()[1] == String.class
                                        && m.getParameterTypes()[2] == File.class) {
                                    getUriMethod = m;
                                    getUriMethod.setAccessible(true);
                                    break;
                                }
                            }
                        }
                        if (getUriMethod != null) {
                            String[] authorities = new String[] {
                                context.getPackageName() + ".fileprovider",
                                morpheAuth,
                                context.getPackageName() + ".provider"
                            };
                            for (String auth : authorities) {
                                try {
                                    uri = (Uri) getUriMethod.invoke(null, context, auth, apkFile);
                                    if (uri != null) break;
                                } catch (Exception ignored) {}
                            }
                        }
                    } catch (Exception ex) {
                        Log.e(TAG, "FileProvider reflection failed", ex);
                    }
                }
            }

            if (uri == null) {
                // No FileProvider URI could be built. file:// URIs are
                // rejected on Android N+ (FileUriExposedException) and the
                // updater's minSdk is 26, so never fall back to
                // Uri.fromFile here: fail cleanly instead — the outer catch
                // shows the "Installation Failed" dialog (or logs from the
                // background) and the overlay popup + notification stay up
                // for the next retry.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
                    uri = Uri.fromFile(apkFile);
                } else {
                    throw new IOException("Could not create a shareable URI for the update file");
                }
            }

            intent.setDataAndType(uri, "application/vnd.android.package-archive");

            // Grant URI permission explicitly to package installer activities
            try {
                java.util.List<ResolveInfo> resolveInfoList =
                        context.getPackageManager().queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY);
                for (ResolveInfo resolveInfo : resolveInfoList) {
                    String targetPackage = resolveInfo.activityInfo.packageName;
                    context.grantUriPermission(targetPackage, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                }
            } catch (Exception ignored) {}

            context.startActivity(intent);

        } catch (Exception e) {
            Log.e(TAG, "Install failed", e);
            // A dialog needs a live Activity; from the background there is
            // none — the overlay popup + notification stay up, and the next
            // background cycle / app open shows the popup again.
            if (context instanceof Activity) {
                try {
                    AlertDialog installFailedDialog = new AlertDialog.Builder(context, getDialogTheme(context))
                            .setTitle("Installation Failed")
                            .setMessage("Failed to launch package installer: " + e.getMessage())
                            .setPositiveButton("OK", null)
                            .show();
                    styleDialogButtons(installFailedDialog);
                } catch (Exception ignored) {}
            }
        }
    }

    private static void showDownloadErrorDialog(Context context, String error) {
        if (context instanceof Activity && !((Activity) context).isFinishing()) {
            try {
                AlertDialog downloadFailedDialog = new AlertDialog.Builder(context, getDialogTheme(context))
                        .setTitle("Download Failed")
                        .setMessage("Could not download the update:\n" + error + "\n\nPlease check your internet connection and try again.")
                        .setPositiveButton("OK", null)
                        .show();
                styleDialogButtons(downloadFailedDialog);
            } catch (Exception ignored) {}
        }
    }

    private static File getUpdateDirectory(Context context) {
        File dir = new File(context.getCacheDir(), "updates");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    private static void cleanupOldDownloads(Context context, String activeFileName) {
        try {
            File dir = new File(context.getCacheDir(), "updates");
            if (dir.exists() && dir.isDirectory()) {
                File[] files = dir.listFiles();
                if (files != null) {
                    for (File file : files) {
                        if (file.isFile() && (file.getName().endsWith(".apk") || file.getName().endsWith(".tmp"))) {
                            // Spare the active download AND its partial file: the
                            // silent downloader resumes <name>.tmp across cold
                            // starts, so deleting it here would restart a
                            // 147 MB download from zero on every app launch.
                            if (activeFileName != null && (file.getName().equals(activeFileName)
                                    || file.getName().equals(activeFileName + ".tmp"))) {
                                continue;
                            }
                            file.delete();
                        }
                    }
                }
            }
        } catch (Exception ignored) {}

        // The updater NEVER touches the public Downloads folder. Its
        // downloads live only in the private cache dir cleaned above
        // (getUpdateDirectory). Sweeping Downloads deleted APKs the user
        // downloaded themselves, so that block was removed entirely.
    }

    private static boolean copyFile(File src, File dst) {
        try (InputStream in = new FileInputStream(src);
             OutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[65536];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static long parseIso8601(String isoString) {
        if (isoString == null || isoString.isEmpty()) return 0;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date date = sdf.parse(isoString);
            return date != null ? date.getTime() : 0;
        } catch (Exception ignored) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
                sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                Date date = sdf.parse(isoString);
                return date != null ? date.getTime() : 0;
            } catch (Exception e) {
                return 0;
            }
        }
    }

    private static boolean isNewerVersion(String latest, String current) {
        if (latest == null || current == null || latest.isEmpty() || current.isEmpty()) return false;
        String[] latestParts = latest.split("\\.");
        String[] currentParts = current.split("\\.");

        int maxLen = Math.max(latestParts.length, currentParts.length);
        for (int i = 0; i < maxLen; i++) {
            long l = i < latestParts.length ? parseSafeLong(latestParts[i]) : 0L;
            long c = i < currentParts.length ? parseSafeLong(currentParts[i]) : 0L;
            if (l > c) return true;
            if (l < c) return false;
        }
        return false;
    }

    private static long parseSafeLong(String str) {
        try {
            return Long.parseLong(str.trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    static int getDialogTheme(Context context) {
        try {
            int nightModeFlags = context.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            if (nightModeFlags == android.content.res.Configuration.UI_MODE_NIGHT_YES) {
                return android.R.style.Theme_DeviceDefault_Dialog_Alert;
            } else {
                return android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
            }
        } catch (Exception e) {
            return 0;
        }
    }

    private static int resolveThemeColor(Context context, int attrResId, int fallbackColor) {
        try {
            TypedValue tv = new TypedValue();
            if (context.getTheme().resolveAttribute(attrResId, tv, true)) {
                if (tv.type >= TypedValue.TYPE_FIRST_COLOR_INT && tv.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                    return tv.data;
                }
                int resId = tv.resourceId != 0 ? tv.resourceId : tv.data;
                if (resId != 0) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        return context.getColor(resId);
                    } else {
                        return context.getResources().getColor(resId);
                    }
                }
            }
        } catch (Exception ignored) {}
        return fallbackColor;
    }
}
