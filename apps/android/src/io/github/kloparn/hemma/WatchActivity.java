/* A saved video, played offline (2.3), full screen, turned with the phone, the screen kept on, from where it was left
 * offline (else where Hemma had it when it was saved); Back leaves. Two players:
 *  - HEMMA'S OWN (2.10; issue #150: "Play saved videos in Hemma's own player, the one ui_player and wire.js draw at home,
 *    instead of the phone's"): the page Hemma made for it when it was saved (media/offline.c) with its app.css and
 *    wire.js, in a WebView that asks the network for nothing - every address of ORIGIN is answered here from the saved
 *    files (answer(): the video in ranges, for seeking). The same player as at home: its subtitles menu, Speed, a tap
 *    in the middle to pause, double taps to wind. wire.js keeps the place through window.HemmaApp.place (Bridge).
 *  - THE PHONE'S (VideoView + MediaController): for a video saved by an app or from a Hemma before 2.10 (no page), a
 *    WebView too old for wire.js (webViewRunsWire), and a video WebView can't play (HemmaApp.cant: from there on). Its
 *    subtitle is the one Hemma had on: VideoView's own WebVTT track (addSubtitleSource) - only that one (issue #151:
 *    Android reads each added one on a thread of its own and lists it when it's read, so "the n-th" of several was
 *    whichever came n-th).
 * Either keeps clear of the phone's bars, cut-out and rounded corners (issue #150): the page by --safe-* (CSS px), the
 * phone's controls by the view they're anchored to. The place is kept every 15 s, at a pause and at the end
 * (Offline.place) - and sent to Hemma when the app reaches it again. */
package io.github.kloparn.hemma;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.graphics.Insets;
import android.media.MediaFormat;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.RoundedCorner;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.MediaController;
import android.widget.Toast;
import android.widget.VideoView;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class WatchActivity extends Activity {
    /* the saved page's address: never asked of the network (.invalid can't be anyone's) - answer() takes every ask */
    static final String ORIGIN = "https://saved.hemma.invalid";
    /* the page's video paused, and its place: "<seconds> <length> <1 = ended>" ("" = no video) */
    private static final String HERE = "(function(){var v=document.getElementById('media-video');if(!v)return '';"
        + "v.pause();return [v.currentTime||0,v.duration||0,v.ended?1:0].join(' ')})()";

    private final Handler main = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private WebView web;     /* Hemma's player, or */
    private VideoView video; /* the phone's */
    private View safe;       /* (the phone's: where its controls go) */
    private Saved.Item it;
    private final List<InputStream> subs = new ArrayList<>();
    private int at;          /* the phone's: where to go on from (ms) when it comes back from the background */
    private boolean wantSub; /* the phone's: Hemma had a subtitle on (and it's here) - see subtitle() */
    private boolean leaving;
    private int[] insets;    /* the phone's bars, cut-out and corners: px from the left, top, right, bottom (API 30+) */
    private final Runnable keep = new Runnable() {
        @Override public void run() {
            if (video != null && video.isPlaying()) save(false);
            main.postDelayed(this, 15000);
        }
    };

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        it = Offline.get(this, getIntent().getStringExtra("id"));
        File f = it != null && it.state.equals("ready") ? Offline.file(this, it, it.files.get(0).file) : null;
        if (f == null || !f.isFile()) {
            Toast.makeText(this, R.string.gone_here, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);
        bars();
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v, ins) -> {
                insets = safeMargins(ins);
                clearOf();
                return WindowInsets.CONSUMED;
            });
        }
        if (Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0, this::leave);
        if (hasPage(it) && webViewRunsWire()) {
            try {
                page();
                return;
            } catch (RuntimeException e) { /* (a phone whose WebView is missing or broken: Android throws here) */
                Log.w("Hemma", "offline player: no WebView - " + e);
                if (web != null) root.removeView(web);
                web = null;
            }
        }
        phone(it.start());
    }

    /* ------------------------------------------------------------------ Hemma's player */

    /* Saved with Hemma's page, and all of it is here */
    private boolean hasPage(Saved.Item i) {
        if (i.page.isEmpty() || !Offline.file(this, i, Saved.PAGE).isFile()) return false;
        for (String p : i.pageFiles)
            if (!Offline.file(this, i, Saved.pageName(p)).isFile()) return false;
        return true;
    }

    /* The phone's WebView runs wire.js: Chrome 69 or newer (what Hemma's pages are kept working in - a 2020 Samsung TV's
       browser). An Android 8 whose WebView was never updated has 58, where wire.js doesn't even parse (tried on an
       emulator): the phone's player then. */
    private static boolean webViewRunsWire() {
        PackageInfo p = WebView.getCurrentWebViewPackage();
        String v = p != null ? p.versionName : null;
        try {
            return v != null && Integer.parseInt(v.split("\\.")[0]) >= 69;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private void page() {
        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true); /* (wire.js keeps the sound's volume) */
        s.setMediaPlaybackRequiresUserGesture(false); /* (it starts by itself, as the phone's did) */
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setSupportMultipleWindows(false);
        WebView.setWebContentsDebuggingEnabled((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0);
        web.addJavascriptInterface(new Bridge(), "HemmaApp");
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return answer(r); }

            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; } /* (nowhere else) */

            @Override public void onPageFinished(WebView v, String url) { clearOf(); }
        });
        root.addView(web, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        web.loadUrl(ORIGIN + "/" + it.id + "/");
    }

    /* Every ask of the page, from the saved files: the page (starting where it was left), "video" (in ranges), "poster",
       "sub/<n>" (the n-th text subtitle, as Hemma listed them), the page's own files by their names. Nothing else. */
    private WebResourceResponse answer(WebResourceRequest r) {
        Uri u = r.getUrl();
        String path = u.getPath() == null ? "" : u.getPath(), mine = "/" + it.id + "/";
        if (!ORIGIN.equals(u.getScheme() + "://" + u.getHost()) || u.getPort() != -1 || !path.startsWith(mine)) return none(404);
        String name = path.substring(mine.length());
        try {
            if (name.isEmpty()) {
                Saved.Item now = Offline.get(this, it.id); /* (the newest place: a sync may have brought Hemma's) */
                String html = new String(Files.readAllBytes(Offline.file(this, it, Saved.PAGE).toPath()), StandardCharsets.UTF_8);
                byte[] b = Saved.resumeIn(html, (now != null ? now : it).start()).getBytes(StandardCharsets.UTF_8);
                return new WebResourceResponse("text/html", "utf-8", 200, "OK", headers(b.length), new ByteArrayInputStream(b));
            }
            if (name.equals("video")) return file(Offline.file(this, it, it.files.get(0).file), "video/mp4", r.getRequestHeaders());
            if (name.equals("poster") && !it.posterFile.isEmpty())
                return file(Offline.file(this, it, it.posterFile), "image/jpeg", r.getRequestHeaders());
            if (name.matches("sub/[1-9][0-9]{0,2}")) {
                int n = Integer.parseInt(name.substring(4));
                if (n <= it.subs.size()) return file(Offline.file(this, it, it.subs.get(n - 1).file), "text/vtt", r.getRequestHeaders());
            }
            for (String p : it.pageFiles)
                if (name.equals(Saved.pageName(p)))
                    return file(Offline.file(this, it, name), name.endsWith(".css") ? "text/css" : "text/javascript", r.getRequestHeaders());
        } catch (IOException e) {
            Log.w("Hemma", "offline player: " + name + ": " + e);
        }
        return none(404);
    }

    private static Map<String, String> headers(long length) {
        Map<String, String> h = new HashMap<>();
        h.put("Cache-Control", "no-store");
        h.put("Content-Length", String.valueOf(length));
        return h;
    }

    private static WebResourceResponse none(int code) {
        return new WebResourceResponse("text/plain", "utf-8", code, code == 416 ? "Range Not Satisfiable" : "Not Found", headers(0),
            new ByteArrayInputStream(new byte[0]));
    }

    /* A saved file, whole or the range asked (the video's player asks in ranges, and again from each place it seeks to) */
    private static WebResourceResponse file(File f, String type, Map<String, String> asked) throws IOException {
        if (!f.isFile()) return none(404);
        long size = f.length();
        String rh = null;
        for (Map.Entry<String, String> e : asked.entrySet())
            if ("range".equals(e.getKey().toLowerCase(Locale.ROOT))) rh = e.getValue();
        String enc = type.startsWith("text/") ? "utf-8" : null;
        long[] r = Saved.range(rh, size);
        if (r == null) {
            Map<String, String> h = headers(size);
            h.put("Accept-Ranges", "bytes");
            return new WebResourceResponse(type, enc, 200, "OK", h, new FileInputStream(f));
        }
        if (r[0] >= size) {
            Map<String, String> h = headers(0);
            h.put("Content-Range", "bytes */" + size);
            return new WebResourceResponse(type, enc, 416, "Range Not Satisfiable", h, new ByteArrayInputStream(new byte[0]));
        }
        long n = r[1] - r[0] + 1;
        Map<String, String> h = headers(n);
        h.put("Accept-Ranges", "bytes");
        h.put("Content-Range", "bytes " + r[0] + "-" + r[1] + "/" + size);
        return new WebResourceResponse(type, enc, 206, "Partial Content", h, slice(f, r[0], n));
    }

    /* n bytes of f from `from` */
    private static InputStream slice(File f, long from, long n) throws IOException {
        RandomAccessFile raf = new RandomAccessFile(f, "r");
        raf.seek(from);
        return new InputStream() {
            private long left = n;

            @Override public int read() throws IOException {
                if (left <= 0) return -1;
                int b = raf.read();
                if (b >= 0) left--;
                return b;
            }

            @Override public int read(byte[] b, int off, int len) throws IOException {
                if (left <= 0) return -1;
                int k = raf.read(b, off, (int) Math.min(len, left));
                if (k > 0) left -= k;
                return k;
            }

            @Override public void close() throws IOException { raf.close(); }
        };
    }

    /** window.HemmaApp on the saved page (wire.js: offline) - called on a WebView thread */
    private final class Bridge {
        @JavascriptInterface public void place(double pos, double dur, boolean ended) {
            Offline.place(WatchActivity.this, it.id, pos, dur, ended);
            if (ended) main.post(WatchActivity.this::finish); /* (to its end: back to the list, as the phone's player did) */
        }

        @JavascriptInterface public void cant(String why) {
            Log.w("Hemma", "offline player: " + why + " - the phone's player takes over");
            main.post(WatchActivity.this::fallBack);
        }

        @JavascriptInterface public void log(String line) { Log.w("Hemma", "offline player: " + line); }
    }

    /* The WebView can't play it: the phone's player, from the place reached (the page told it first) */
    private void fallBack() {
        if (web == null || isFinishing()) return;
        Saved.Item now = Offline.get(this, it.id);
        root.removeView(web);
        web.destroy();
        web = null;
        phone((now != null ? now : it).start());
    }

    /* The page's video paused, its place kept ("<s> <length> <ended>" from HERE) */
    private void keepPlace(String said) {
        String[] p = said == null ? new String[0] : said.replace("\"", "").trim().split(" ");
        if (p.length != 3) return;
        try {
            double pos = Double.parseDouble(p[0]), dur = Double.parseDouble(p[1]);
            if (dur > 0) Offline.place(this, it.id, pos, dur, p[2].equals("1"));
        } catch (NumberFormatException ignored) {
        }
    }

    /* ------------------------------------------------------------------ the phone's player */

    private void phone(double startS) {
        File f = Offline.file(this, it, it.files.get(0).file);
        video = new VideoView(this);
        root.addView(video, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT,
            Gravity.CENTER));
        /* where the controls go: MediaController sits at the bottom of the view it's anchored to - the picture fills the
           screen, this view only its safe part (issue #150) */
        safe = new View(this);
        root.addView(safe, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        clearOf();
        MediaController mc = new MediaController(this) { /* (its own window takes Back to hide itself: Back leaves) */
            @Override public boolean dispatchKeyEvent(KeyEvent e) {
                if (e.getKeyCode() != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(e);
                if (e.getAction() == KeyEvent.ACTION_UP) finish();
                return true;
            }
        };
        mc.setAnchorView(safe);
        video.setMediaController(mc);
        video.setVideoPath(f.getPath());
        for (Saved.Sub s : it.subs) { /* the one Hemma had on, alone (VideoView keeps it until it's prepared) */
            File sf = Offline.file(this, it, s.file);
            if (!s.on || !sf.isFile()) continue;
            try {
                InputStream in = new FileInputStream(sf);
                subs.add(in);
                video.addSubtitleSource(in, MediaFormat.createSubtitleFormat("text/vtt", s.lang.isEmpty() ? "und" : s.lang));
                wantSub = true;
            } catch (IOException ignored) {
            }
            break;
        }
        at = (int) (startS * 1000);
        /* the subtitle arrives when Android has read it - before or after it's prepared - and Android picks one itself at
           each such news (the phone's caption settings): Hemma's choice is put back every time */
        video.setOnInfoListener((mp, what, extra) -> {
            if (what == MediaPlayer.MEDIA_INFO_METADATA_UPDATE) subtitle(mp);
            return false;
        });
        video.setOnPreparedListener(mp -> {
            subtitle(mp);
            if (at > 0) video.seekTo(at);
            video.start();
            main.removeCallbacks(keep);
            main.postDelayed(keep, 15000);
        });
        video.setOnCompletionListener(mp -> {
            save(true);
            finish();
        });
        video.setOnErrorListener((mp, what, extra) -> {
            Toast.makeText(this, R.string.wont_play, Toast.LENGTH_LONG).show();
            finish();
            return true;
        });
    }

    /* Hemma's choice, again: its WebVTT subtitle shown (the only one added - none of the file's own is WebVTT: an MP4's are
       3GPP text, captions in the picture CEA-608), or none. Android hides a picked track at its next news when the phone's
       captions are off, and picking the one already picked does nothing: so it's dropped and picked again. */
    private void subtitle(MediaPlayer mp) {
        try {
            MediaPlayer.TrackInfo[] ti = mp.getTrackInfo();
            int ours = -1, sel = mp.getSelectedTrack(MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_SUBTITLE);
            for (int i = 0; i < ti.length; i++) {
                if (ti[i].getTrackType() != MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_SUBTITLE) continue;
                MediaFormat fm = ti[i].getFormat();
                if (fm != null && "text/vtt".equals(fm.getString(MediaFormat.KEY_MIME))) ours = i;
            }
            if (!wantSub || ours < 0) { /* (not read yet: its news comes) */
                if (sel >= 0 && sel != ours) mp.deselectTrack(sel); /* (one Android picked: the phone's caption settings) */
                return;
            }
            if (sel == ours) mp.deselectTrack(ours);
            mp.selectTrack(ours);
        } catch (RuntimeException ignored) { /* (no subtitles then: the picture still plays) */
        }
    }

    private void save(boolean ended) {
        if (video == null || it == null) return;
        int dur = video.getDuration();
        double pos = ended ? dur / 1000.0 : video.getCurrentPosition() / 1000.0;
        Offline.place(this, it.id, pos, dur > 0 ? dur / 1000.0 : it.length(), ended);
    }

    /* ------------------------------------------------------------------ the screen */

    /* Clear of the phone's bars, cut-out and corners: the page's bar by --safe-* (CSS px), the phone's controls by the
       view they're anchored to */
    private void clearOf() {
        if (insets == null) return;
        if (web != null) {
            float d = getResources().getDisplayMetrics().density;
            web.evaluateJavascript(String.format(Locale.ROOT,
                "document.documentElement.style.cssText='--safe-l:%.1fpx;--safe-t:%.1fpx;--safe-r:%.1fpx;--safe-b:%.1fpx'",
                insets[0] / d, insets[1] / d, insets[2] / d, insets[3] / d), null);
        }
        if (safe != null) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) safe.getLayoutParams();
            if (lp.leftMargin != insets[0] || lp.topMargin != insets[1] || lp.rightMargin != insets[2] || lp.bottomMargin != insets[3]) {
                lp.setMargins(insets[0], insets[1], insets[2], insets[3]);
                safe.setLayoutParams(lp);
            }
        }
    }

    /* The controls' place, as margins (left, top, right, bottom): inside the phone's bars - where they'd be when they show:
       a swipe brings them back over the picture - and cut-out, and the bottom corners' curve where the bar's lowest line
       runs */
    private static int[] safeMargins(WindowInsets ins) {
        Insets s = Insets.max(ins.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()), ins.getInsets(WindowInsets.Type.displayCutout()));
        int l = s.left, r = s.right;
        if (Build.VERSION.SDK_INT >= 31) {
            l = Math.max(l, inCorner(ins.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT), s.bottom));
            r = Math.max(r, inCorner(ins.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT), s.bottom));
        }
        return new int[] {l, s.top, r, s.bottom};
    }

    /* how far in from the side a corner of radius r reaches at y pixels above the bottom edge */
    private static int inCorner(RoundedCorner c, int y) {
        int r = c == null ? 0 : c.getRadius();
        if (y >= r) return 0;
        double d = r - y;
        return (int) Math.ceil(r - Math.sqrt((double) r * r - d * d));
    }

    private void bars() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }

    /* Back: Hemma's player tells its place first (a moment at most), then away */
    private void leave() {
        if (web == null) {
            finish();
            return;
        }
        if (leaving) return;
        leaving = true;
        web.evaluateJavascript(HERE, said -> {
            keepPlace(said);
            finish();
        });
        main.postDelayed(this::finish, 1000); /* (a page that doesn't answer) */
    }

    @Override public boolean onKeyDown(int key, KeyEvent e) { /* (before Android 13) */
        if (key == KeyEvent.KEYCODE_BACK && Build.VERSION.SDK_INT < 33) {
            leave();
            return true;
        }
        return super.onKeyDown(key, e);
    }

    @Override protected void onPause() {
        super.onPause();
        main.removeCallbacks(keep);
        if (web != null && !leaving) web.evaluateJavascript(HERE, this::keepPlace); /* (paused - the phone locked, Home) */
        if (video == null) return;
        if (video.getCurrentPosition() > 0) {
            at = video.getCurrentPosition();
            save(false);
        }
        video.pause();
    }

    @Override protected void onResume() {
        super.onResume();
        if ((web != null || (video != null && at > 0)) && !isFinishing()) bars();
    }

    @Override protected void onDestroy() {
        main.removeCallbacksAndMessages(null);
        for (InputStream in : subs) {
            try {
                in.close();
            } catch (IOException ignored) {
            }
        }
        if (video != null) video.stopPlayback();
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
