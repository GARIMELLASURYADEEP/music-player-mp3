package com.example.musicmp3;

import android.content.Context;
import android.media.MediaPlayer;
import android.media.audiofx.BassBoost;
import android.media.audiofx.Equalizer;
import android.util.Log;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Singleton class managing MediaPlayer and audio effects
 */
public class MusicPlayerManager {
    private static MusicPlayerManager instance;
    private MediaPlayer mediaPlayer;
    private Equalizer equalizer;
    private BassBoost bassBoost;
    private List<Song> currentPlaylist;
    private List<Integer> shuffledIndices;
    private int currentIndex;
    private boolean isShuffled;
    private int loopMode; // 0=Off, 1=All, 2=One
    private boolean isPrepared;
    private final Context context;

    private MusicPlayerManager(Context context) {
        this.context = context.getApplicationContext();
        this.currentPlaylist = new ArrayList<>();
        this.currentIndex = -1;
        this.isShuffled = false;
        this.loopMode = 0;
        this.isPrepared = false;
        initMediaPlayer();
    }

    public static synchronized MusicPlayerManager getInstance(Context context) {
        if (instance == null) {
            instance = new MusicPlayerManager(context);
        }
        return instance;
    }

    private void initMediaPlayer() {
        if (mediaPlayer != null) {
            releaseMediaPlayer();
        }
        mediaPlayer = new MediaPlayer();
        mediaPlayer.setOnCompletionListener(mp -> {
            if (loopMode == 2) {
                // Loop one
                mp.seekTo(0);
                mp.start();
            } else if (loopMode == 1) {
                // Loop all
                playNext();
            } else {
                // No loop
                if (currentIndex < currentPlaylist.size() - 1) {
                    playNext();
                } else {
                    stop();
                }
            }
        });
    }

    public void setPlaylist(List<Song> playlist) {
        this.currentPlaylist = playlist != null ? new ArrayList<>(playlist) : new ArrayList<>();
        this.currentIndex = -1;
        updateShuffledIndices();
    }

    public void setShuffled(boolean shuffled) {
        this.isShuffled = shuffled;
        updateShuffledIndices();
    }

    private void updateShuffledIndices() {
        shuffledIndices = new ArrayList<>();
        for (int i = 0; i < currentPlaylist.size(); i++) {
            shuffledIndices.add(i);
        }
        if (isShuffled) {
            Collections.shuffle(shuffledIndices, new Random());
        }
    }

    public void setLoopMode(int mode) {
        this.loopMode = mode;
    }

    public int getLoopMode() {
        return loopMode;
    }

    public boolean isShuffled() {
        return isShuffled;
    }

    public void play(int index) {
        if (index < 0 || index >= currentPlaylist.size()) {
            return;
        }

        currentIndex = index;
        playCurrent();
    }

    public void playCurrent() {
        if (currentIndex < 0 || currentIndex >= currentPlaylist.size()) {
            return;
        }

        int actualIndex = isShuffled ? shuffledIndices.get(currentIndex) : currentIndex;
        Song song = currentPlaylist.get(actualIndex);

        try {
            releaseMediaPlayer();
            initMediaPlayer();
            mediaPlayer.setDataSource(context, song.getUri());
            mediaPlayer.prepareAsync();
            mediaPlayer.setOnPreparedListener(mp -> {
                isPrepared = true;
                mp.start();
                initAudioEffects();
            });
        } catch (IOException e) {
            Log.e("MusicPlayerManager", "Error playing song", e);
        }
    }

    public void pause() {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
        }
    }

    public void resume() {
        if (mediaPlayer != null && isPrepared && !mediaPlayer.isPlaying()) {
            mediaPlayer.start();
        }
    }

    public void stop() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            isPrepared = false;
        }
    }

    public void playNext() {
        if (currentPlaylist.isEmpty()) return;

        if (isShuffled) {
            currentIndex = (currentIndex + 1) % shuffledIndices.size();
        } else {
            currentIndex = (currentIndex + 1) % currentPlaylist.size();
        }
        playCurrent();
    }

    public void playPrevious() {
        if (currentPlaylist.isEmpty()) return;

        if (isShuffled) {
            currentIndex = (currentIndex - 1 + shuffledIndices.size()) % shuffledIndices.size();
        } else {
            currentIndex = (currentIndex - 1 + currentPlaylist.size()) % currentPlaylist.size();
        }
        playCurrent();
    }

    public void seekTo(int position) {
        if (mediaPlayer != null && isPrepared) {
            mediaPlayer.seekTo(position);
        }
    }

    public int getCurrentPosition() {
        if (mediaPlayer != null && isPrepared) {
            return mediaPlayer.getCurrentPosition();
        }
        return 0;
    }

    public int getDuration() {
        if (mediaPlayer != null && isPrepared) {
            return mediaPlayer.getDuration();
        }
        return 0;
    }

    public boolean isPlaying() {
        return mediaPlayer != null && mediaPlayer.isPlaying();
    }

    public Song getCurrentSong() {
        if (currentIndex >= 0 && currentIndex < currentPlaylist.size()) {
            int actualIndex = isShuffled ? shuffledIndices.get(currentIndex) : currentIndex;
            return currentPlaylist.get(actualIndex);
        }
        return null;
    }

    public int getCurrentIndex() {
        return currentIndex;
    }

    private void initAudioEffects() {
        try {
            int audioSessionId = mediaPlayer.getAudioSessionId();
            if (audioSessionId != 0) {
                if (equalizer != null) {
                    equalizer.release();
                }
                if (bassBoost != null) {
                    bassBoost.release();
                }

                equalizer = new Equalizer(0, audioSessionId);
                equalizer.setEnabled(true);

                bassBoost = new BassBoost(0, audioSessionId);
                bassBoost.setEnabled(true);
            }
        } catch (Exception e) {
            Log.e("MusicPlayerManager", "Error initializing audio effects", e);
        }
    }

    public void setBass(int level) {
        if (bassBoost != null) {
            // BassBoost strength range is 0-1000 (millibels)
            // 0 = no bass boost, 1000 = maximum bass boost
            short minLevel = 0;
            short maxLevel = 1000;
            short strength = (short) (minLevel + (maxLevel - minLevel) * level / 100);
            bassBoost.setStrength(strength);
        }
    }

    public void setTreble(int level) {
        if (equalizer != null) {
            short numBands = equalizer.getNumberOfBands();
            if (numBands > 0) {
                short band = (short) (numBands - 1); // Use highest frequency band for treble
                short minLevel = equalizer.getBandLevelRange()[0];
                short maxLevel = equalizer.getBandLevelRange()[1];
                short bandLevel = (short) (minLevel + (maxLevel - minLevel) * level / 100);
                equalizer.setBandLevel(band, bandLevel);
            }
        }
    }

    public void setLoudness(int level) {
        if (equalizer != null) {
            short numBands = equalizer.getNumberOfBands();
            for (short i = 0; i < numBands; i++) {
                short minLevel = equalizer.getBandLevelRange()[0];
                short maxLevel = equalizer.getBandLevelRange()[1];
                short bandLevel = (short) (minLevel + (maxLevel - minLevel) * level / 200);
                equalizer.setBandLevel(i, bandLevel);
            }
        }
    }

    public void applyPreset(String presetName) {
        if (equalizer == null || bassBoost == null) return;

        switch (presetName) {
            case "Normal":
                setBass(0);
                setTreble(0);
                setLoudness(0);
                break;
            case "Bass Boosted":
                setBass(80);
                setTreble(0);
                setLoudness(0);
                break;
            case "Treble Boosted":
                setBass(0);
                setTreble(80);
                setLoudness(0);
                break;
            case "Loudness Boosted":
                setBass(0);
                setTreble(0);
                setLoudness(50);
                break;
            case "Classical":
                setBass(20);
                setTreble(60);
                setLoudness(10);
                break;
            case "Dance":
                setBass(70);
                setTreble(40);
                setLoudness(30);
                break;
            case "EDM":
                setBass(90);
                setTreble(50);
                setLoudness(40);
                break;
            case "Hip-Hop":
                setBass(85);
                setTreble(30);
                setLoudness(20);
                break;
            case "Heavy Metal":
                setBass(60);
                setTreble(90);
                setLoudness(50);
                break;
            case "Deep House":
                setBass(75);
                setTreble(35);
                setLoudness(25);
                break;
        }
    }

    public void releaseMediaPlayer() {
        if (mediaPlayer != null) {
            try {
                mediaPlayer.stop();
                mediaPlayer.release();
            } catch (Exception e) {
                Log.e("MusicPlayerManager", "Error releasing media player", e);
            }
            mediaPlayer = null;
            isPrepared = false;
        }

        if (equalizer != null) {
            try {
                equalizer.release();
            } catch (Exception e) {
                Log.e("MusicPlayerManager", "Error releasing equalizer", e);
            }
            equalizer = null;
        }

        if (bassBoost != null) {
            try {
                bassBoost.release();
            } catch (Exception e) {
                Log.e("MusicPlayerManager", "Error releasing bass boost", e);
            }
            bassBoost = null;
        }
    }

}

