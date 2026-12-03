/* A saved video, played offline (2.3): the phone's own player (VideoView + MediaController) full screen, turned
 * with the phone, from where it was left offline (else where Hemma had it when it was saved). The subtitle Hemma had
 * on is VideoView's own WebVTT track (addSubtitleSource) - only that one (issue #151: Android reads each added one on
 * a thread of its own and lists it when it's read, so "the n-th" of several was whichever came n-th). The controls
 * keep clear of the phone's bars, cut-out and rounded corners (issue #150). The place is kept every 15 s, at a pause
 * and at the end (Offline.place) - and sent to Hemma when the app reaches it again. */
package io.github.kloparn.hemma;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.graphics.Insets;
import android.media.MediaFormat;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.RoundedCorner;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.MediaController;
import android.widget.Toast;
import android.widget.VideoView;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public final class WatchActivity extends Activity {
    private final Handler main = new Handler(Looper.getMainLooper());
    private VideoView video;
    private Saved.Item it;
    private final List<InputStream> subs = new ArrayList<>();
    private int at; /* where to go on from (ms) when it comes back from the background */
    private boolean wantSub; /* Hemma had a subtitle on (and it's here): see subtitle() */
    private final Runnable keep = new Runnable() {
        @Override public void run() {
            if (video.isPlaying()) save(false);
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
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        video = new VideoView(this);
        root.addView(video, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT,
            Gravity.CENTER));
        /* where the controls go: MediaController sits at the bottom of the view it's anchored to - the picture fills the
           screen, this view only its safe part (issue #150) */
        View safe = new View(this);
        root.addView(safe, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
        bars();
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v, ins) -> {
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) safe.getLayoutParams();
                int[] m = safeMargins(ins);
                if (lp.leftMargin != m[0] || lp.topMargin != m[1] || lp.rightMargin != m[2] || lp.bottomMargin != m[3]) {
                    lp.setMargins(m[0], m[1], m[2], m[3]);
                    safe.setLayoutParams(lp);
                }
                return WindowInsets.CONSUMED;
            });
        }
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
        at = (int) (it.start() * 1000);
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

    /* The controls' place, as margins (left, top, right, bottom): inside the phone's bars - where they'd be when they show:
       its own window may bring them back - and cut-out, and the bottom corners' curve where the bar's lowest line runs */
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

    private void save(boolean ended) {
        if (video == null || it == null) return;
        int dur = video.getDuration();
        double pos = ended ? dur / 1000.0 : video.getCurrentPosition() / 1000.0;
        Offline.place(this, it.id, pos, dur > 0 ? dur / 1000.0 : it.length(), ended);
    }

    @Override protected void onPause() {
        super.onPause();
        if (video == null) return;
        main.removeCallbacks(keep);
        if (video.getCurrentPosition() > 0) {
            at = video.getCurrentPosition();
            save(false);
        }
        video.pause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (video != null && at > 0 && !isFinishing()) bars();
    }

    @Override protected void onDestroy() {
        main.removeCallbacks(keep);
        for (InputStream in : subs) {
            try {
                in.close();
            } catch (IOException ignored) {
            }
        }
        if (video != null) video.stopPlayback();
        super.onDestroy();
    }
}
