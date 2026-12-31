package com.cartooninc.avengersnotepad.util;

import android.content.Context;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.media.PlaybackParams;
import android.os.Build;
import android.os.SystemClock;

import java.io.File;

/**
 * Genuine local audio recording (AAC/M4A) & playback helper with pause/resume and speed control.
 */
public class AudioRecorderHelper {
    private MediaRecorder recorder;
    private MediaPlayer player;
    private File currentFile;
    private boolean recording = false;
    private boolean paused = false;
    private long startTimeMs = 0;
    private long accumulatedMs = 0;

    public File getVoiceDir(Context ctx) {
        File dir = new File(ctx.getFilesDir(), "voice_notes");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public boolean startRecording(Context ctx) throws Exception {
        stopRecording();
        File out = new File(getVoiceDir(ctx), "voice_" + DateUtils.formatFileStamp() + ".m4a");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            recorder = new MediaRecorder(ctx);
        } else {
            recorder = new MediaRecorder();
        }
        recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        recorder.setAudioEncodingBitRate(96000);
        recorder.setAudioSamplingRate(44100);
        recorder.setOutputFile(out.getAbsolutePath());
        recorder.prepare();
        recorder.start();
        currentFile = out;
        recording = true;
        paused = false;
        accumulatedMs = 0;
        startTimeMs = SystemClock.elapsedRealtime();
        return true;
    }

    public boolean pauseRecording() {
        if (!recording || paused || recorder == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                recorder.pause();
                accumulatedMs += SystemClock.elapsedRealtime() - startTimeMs;
                paused = true;
                return true;
            } catch (Exception ignored) {}
        }
        return false;
    }

    public boolean resumeRecording() {
        if (!recording || !paused || recorder == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                recorder.resume();
                startTimeMs = SystemClock.elapsedRealtime();
                paused = false;
                return true;
            } catch (Exception ignored) {}
        }
        return false;
    }

    public RecordingResult stopRecording() {
        if (recorder == null) return null;
        long totalMs = accumulatedMs;
        if (!paused) totalMs += SystemClock.elapsedRealtime() - startTimeMs;
        File saved = currentFile;
        try {
            recorder.stop();
        } catch (Exception e) {
            if (saved != null && saved.exists()) saved.delete();
            saved = null;
        } finally {
            try { recorder.release(); } catch (Exception ignored) {}
            recorder = null;
            recording = false;
            paused = false;
            currentFile = null;
        }
        if (saved == null || !saved.exists()) return null;
        return new RecordingResult(saved, Math.max(0, totalMs));
    }

    public boolean isRecording() { return recording; }
    public boolean isPaused() { return paused; }

    public long getElapsedMs() {
        if (!recording) return 0;
        return paused ? accumulatedMs : accumulatedMs + (SystemClock.elapsedRealtime() - startTimeMs);
    }

    public void play(String path, float speed, MediaPlayer.OnCompletionListener onComplete) throws Exception {
        stopPlayback();
        player = new MediaPlayer();
        player.setDataSource(path);
        player.prepare();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                PlaybackParams params = player.getPlaybackParams();
                params.setSpeed(speed);
                player.setPlaybackParams(params);
            } catch (Exception ignored) {}
        }
        player.setOnCompletionListener(mp -> {
            stopPlayback();
            if (onComplete != null) onComplete.onCompletion(mp);
        });
        player.start();
    }

    public void setPlaybackSpeed(float speed) {
        if (player != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                PlaybackParams params = player.getPlaybackParams();
                params.setSpeed(speed);
                player.setPlaybackParams(params);
            } catch (Exception ignored) {}
        }
    }

    public void pausePlayback() {
        if (player != null && player.isPlaying()) player.pause();
    }

    public void resumePlayback() {
        if (player != null && !player.isPlaying()) player.start();
    }

    public boolean isPlaying() {
        return player != null && player.isPlaying();
    }

    public int getCurrentPosition() {
        return player == null ? 0 : player.getCurrentPosition();
    }

    public int getDuration() {
        return player == null ? 0 : player.getDuration();
    }

    public void seekTo(int ms) {
        if (player != null) player.seekTo(ms);
    }

    public void stopPlayback() {
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) {}
            try { player.release(); } catch (Exception ignored) {}
            player = null;
        }
    }

    public void releaseAll() {
        stopRecording();
        stopPlayback();
    }

    public static class RecordingResult {
        public final File file;
        public final long durationMs;

        public RecordingResult(File file, long durationMs) {
            this.file = file;
            this.durationMs = durationMs;
        }
    }
}
