package com.example.musicmp3;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Helper class for managing SharedPreferences storage
 * Handles songs, playlists, and equalizer settings
 */
public class PrefsHelper {
    private static final String PREFS_NAME = "MUSICMP3_PREFS";
    private static final String KEY_SONGS = "songs";
    private static final String KEY_PLAYLISTS = "playlists";
    private static final String KEY_CURRENT_PLAYLIST = "current_playlist";
    private static final String KEY_SHUFFLE = "shuffle";
    private static final String KEY_LOOP_MODE = "loop_mode";
    private static final String KEY_BASS = "bass";
    private static final String KEY_TREBLE = "treble";
    private static final String KEY_LOUDNESS = "loudness";
    private static final String KEY_PRESET = "preset";

    private SharedPreferences prefs;
    private static PrefsHelper instance;

    private PrefsHelper(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized PrefsHelper getInstance(Context context) {
        if (instance == null) {
            instance = new PrefsHelper(context.getApplicationContext());
        }
        return instance;
    }

    /**
     * Save a list of songs to SharedPreferences
     */
    public void saveSongs(List<Song> songs) {
        try {
            JSONArray jsonArray = new JSONArray();
            for (Song song : songs) {
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("title", song.getTitle());
                jsonObject.put("uri", song.getUriString());
                jsonObject.put("duration", song.getDuration());
                jsonObject.put("artist", song.getArtist());
                jsonObject.put("album", song.getAlbum());
                jsonArray.put(jsonObject);
            }
            prefs.edit().putString(KEY_SONGS, jsonArray.toString()).apply();
        } catch (JSONException e) {
            Log.e("PrefsHelper", "Error saving songs", e);
        }
    }

    /**
     * Load songs from SharedPreferences
     */
    public List<Song> loadSongs() {
        List<Song> songs = new ArrayList<>();
        String jsonString = prefs.getString(KEY_SONGS, null);
        if (jsonString != null) {
            try {
                JSONArray jsonArray = new JSONArray(jsonString);
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject jsonObject = jsonArray.getJSONObject(i);
                    String title = jsonObject.getString("title");
                    Uri uri = Uri.parse(jsonObject.getString("uri"));
                    long duration = jsonObject.getLong("duration");
                    String artist = jsonObject.optString("artist", "Unknown Artist");
                    String album = jsonObject.optString("album", "Unknown Album");
                    songs.add(new Song(title, uri, duration, artist, album));
                }
            } catch (JSONException e) {
                Log.e("PrefsHelper", "Error loading songs", e);
            }
        }
        return songs;
    }

    /**
     * Add a song if it doesn't already exist (deduplication)
     */
    public void addSongIfNotExists(Song newSong) {
        List<Song> songs = loadSongs();
        if (!songs.contains(newSong)) {
            songs.add(newSong);
            saveSongs(songs);
        }
    }

    /**
     * Add multiple songs with deduplication
     */
    public void addSongsIfNotExists(List<Song> newSongs) {
        List<Song> existingSongs = loadSongs();
        Set<String> existingUris = new HashSet<>();
        for (Song song : existingSongs) {
            existingUris.add(song.getUriString());
        }

        for (Song newSong : newSongs) {
            if (!existingUris.contains(newSong.getUriString())) {
                existingSongs.add(newSong);
                existingUris.add(newSong.getUriString());
            }
        }

        saveSongs(existingSongs);
    }

    /**
     * Save playlists
     */
    public void savePlaylists(List<Playlist> playlists) {
        try {
            JSONArray jsonArray = new JSONArray();
            for (Playlist playlist : playlists) {
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("name", playlist.getName());
                JSONArray songUris = new JSONArray();
                for (Song song : playlist.getSongs()) {
                    songUris.put(song.getUriString());
                }
                jsonObject.put("songs", songUris);
                jsonArray.put(jsonObject);
            }
            prefs.edit().putString(KEY_PLAYLISTS, jsonArray.toString()).apply();
        } catch (JSONException e) {
            Log.e("PrefsHelper", "Error saving playlists", e);
        }
    }

    /**
     * Load playlists
     */
    public List<Playlist> loadPlaylists(List<Song> allSongs) {
        List<Playlist> playlists = new ArrayList<>();
        String jsonString = prefs.getString(KEY_PLAYLISTS, null);
        if (jsonString != null) {
            try {
                JSONArray jsonArray = new JSONArray(jsonString);
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject jsonObject = jsonArray.getJSONObject(i);
                    String name = jsonObject.getString("name");
                    JSONArray songUris = jsonObject.getJSONArray("songs");
                    List<Song> playlistSongs = new ArrayList<>();
                    for (int j = 0; j < songUris.length(); j++) {
                        String uriString = songUris.getString(j);
                        for (Song song : allSongs) {
                            if (song.getUriString().equals(uriString)) {
                                playlistSongs.add(song);
                                break;
                            }
                        }
                    }
                    playlists.add(new Playlist(name, playlistSongs));
                }
            } catch (JSONException e) {
                Log.e("PrefsHelper", "Error loading playlists", e);
            }
        }
        return playlists;
    }

    /**
     * Save shuffle state
     */
    public void saveShuffle(boolean shuffle) {
        prefs.edit().putBoolean(KEY_SHUFFLE, shuffle).apply();
    }

    /**
     * Load shuffle state
     */
    public boolean loadShuffle() {
        return prefs.getBoolean(KEY_SHUFFLE, false);
    }

    /**
     * Save loop mode (0=Off, 1=All, 2=One)
     */
    public void saveLoopMode(int loopMode) {
        prefs.edit().putInt(KEY_LOOP_MODE, loopMode).apply();
    }

    /**
     * Load loop mode
     */
    public int loadLoopMode() {
        return prefs.getInt(KEY_LOOP_MODE, 0);
    }

    /**
     * Save equalizer settings
     */
    public void saveBass(int bass) {
        prefs.edit().putInt(KEY_BASS, bass).apply();
    }

    public int loadBass() {
        return prefs.getInt(KEY_BASS, 0);
    }

    public void saveTreble(int treble) {
        prefs.edit().putInt(KEY_TREBLE, treble).apply();
    }

    public int loadTreble() {
        return prefs.getInt(KEY_TREBLE, 0);
    }

    public void saveLoudness(int loudness) {
        prefs.edit().putInt(KEY_LOUDNESS, loudness).apply();
    }

    public int loadLoudness() {
        return prefs.getInt(KEY_LOUDNESS, 0);
    }

    public void savePreset(String preset) {
        prefs.edit().putString(KEY_PRESET, preset).apply();
    }

    public String loadPreset() {
        return prefs.getString(KEY_PRESET, "Normal");
    }

    /**
     * Clear all data
     */
    public void clearAll() {
        prefs.edit().clear().apply();
    }
}


