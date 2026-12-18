package io.github.p5rrecomp;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * Full-bleed looping video backdrop for the launcher's MAIN tab.
 * Muted, center-cropped, with a soft scrim so the UI on top stays readable.
 * The player only exists while the layer is wanted (ready to play + MAIN tab + launcher
 * in the foreground), so it costs nothing on the other tabs or while the game runs.
 */
final class P5VideoLayer extends FrameLayout implements TextureView.SurfaceTextureListener {
    private static final long FADE_IN_MS = 420L;
    private static final long FADE_OUT_MS = 220L;

    private final TextureView texture;
    private final View scrim;
    private MediaPlayer player;
    private Surface surface;
    private boolean wanted = false;
    private boolean prepared = false;
    private int videoW = 0, videoH = 0;

    P5VideoLayer(Context context) {
        super(context);
        setAlpha(0f);
        setVisibility(View.GONE);
        setClickable(false);
        setFocusable(false);

        texture = new TextureView(context);
        texture.setSurfaceTextureListener(this);
        texture.setOpaque(true);
        addView(texture, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Light vignette: a little dark at the top, darker at the bottom where the PLAY bar sits.
        scrim = new View(context);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] { Color.argb(70, 10, 0, 4), Color.argb(26, 10, 0, 4), Color.argb(120, 10, 0, 4) });
        scrim.setBackground(g);
        addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** Turn the video on or off. Safe to call as often as you like. */
    void setWanted(boolean want) {
        if (want == wanted) return;
        wanted = want;
        if (want) {
            animate().cancel();
            setVisibility(View.VISIBLE);
            startPlayerIfPossible();
            if (prepared) fadeIn();
        } else {
            animate().cancel();
            animate().alpha(0f).setDuration(FADE_OUT_MS).withEndAction(new Runnable() {
                @Override
                public void run() {
                    if (!wanted) {
                        releasePlayer();
                        setVisibility(View.GONE);
                    }
                }
            }).start();
        }
    }

    /** Drop the player immediately (activity paused or destroyed). */
    void shutdown() {
        wanted = false;
        animate().cancel();
        setAlpha(0f);
        setVisibility(View.GONE);
        releasePlayer();
    }

    private void fadeIn() {
        animate().cancel();
        animate().alpha(1f).setDuration(FADE_IN_MS).start();
    }

    private void startPlayerIfPossible() {
        if (!wanted || player != null || surface == null) return;
        int resId = getResources().getIdentifier("p5_bg", "raw", getContext().getPackageName());
        if (resId == 0) return;
        try {
            MediaPlayer mp = new MediaPlayer();
            player = mp;
            prepared = false;
            AssetFileDescriptor afd = getResources().openRawResourceFd(resId);
            try {
                mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            } finally {
                afd.close();
            }
            mp.setSurface(surface);
            mp.setVolume(0f, 0f);
            mp.setLooping(true);
            mp.setOnVideoSizeChangedListener(new MediaPlayer.OnVideoSizeChangedListener() {
                @Override
                public void onVideoSizeChanged(MediaPlayer m, int w, int h) {
                    videoW = w;
                    videoH = h;
                    applyCenterCrop();
                }
            });
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer m) {
                    if (player != m) return;
                    prepared = true;
                    videoW = m.getVideoWidth();
                    videoH = m.getVideoHeight();
                    applyCenterCrop();
                    if (wanted) {
                        try { m.start(); } catch (Exception ignored) { }
                        fadeIn();
                    }
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer m, int what, int extra) {
                    // Never let a video problem break the launcher: fall back to the normal backdrop.
                    releasePlayer();
                    animate().cancel();
                    setAlpha(0f);
                    setVisibility(View.GONE);
                    return true;
                }
            });
            mp.prepareAsync();
        } catch (Exception e) {
            releasePlayer();
        }
    }

    private void releasePlayer() {
        prepared = false;
        MediaPlayer mp = player;
        player = null;
        if (mp != null) {
            try { mp.setOnPreparedListener(null); } catch (Exception ignored) { }
            try { mp.setOnErrorListener(null); } catch (Exception ignored) { }
            try { mp.stop(); } catch (Exception ignored) { }
            try { mp.release(); } catch (Exception ignored) { }
        }
    }

    /** Scale the video so it covers the whole screen (crops the overflow instead of stretching). */
    private void applyCenterCrop() {
        int vw = texture.getWidth(), vh = texture.getHeight();
        if (vw <= 0 || vh <= 0 || videoW <= 0 || videoH <= 0) return;
        float viewAspect = vw / (float) vh;
        float vidAspect = videoW / (float) videoH;
        float sx = 1f, sy = 1f;
        if (vidAspect > viewAspect) sx = vidAspect / viewAspect;
        else sy = viewAspect / vidAspect;
        Matrix m = new Matrix();
        m.setScale(sx, sy, vw / 2f, vh / 2f);
        texture.setTransform(m);
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
        surface = new Surface(st);
        startPlayerIfPossible();
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) {
        applyCenterCrop();
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
        releasePlayer();
        if (surface != null) {
            surface.release();
            surface = null;
        }
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture st) { }
}
