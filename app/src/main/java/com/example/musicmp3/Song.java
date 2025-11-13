package com.example.musicmp3;

import android.net.Uri;

/**
 * Model class representing a song in the music player
 */
public class Song {
    private String title;
    private Uri uri;
    private long duration;
    private String artist;
    private String album;

    public Song(String title, Uri uri, long duration) {
        this.title = title;
        this.uri = uri;
        this.duration = duration;
        this.artist = "Unknown Artist";
        this.album = "Unknown Album";
    }

    public Song(String title, Uri uri, long duration, String artist, String album) {
        this.title = title;
        this.uri = uri;
        this.duration = duration;
        this.artist = artist != null ? artist : "Unknown Artist";
        this.album = album != null ? album : "Unknown Album";
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Uri getUri() {
        return uri;
    }

    public void setUri(Uri uri) {
        this.uri = uri;
    }

    public long getDuration() {
        return duration;
    }

    public void setDuration(long duration) {
        this.duration = duration;
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    public String getAlbum() {
        return album;
    }

    public void setAlbum(String album) {
        this.album = album;
    }

    public String getUriString() {
        return uri != null ? uri.toString() : "";
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Song song = (Song) obj;
        return uri != null ? uri.equals(song.uri) : song.uri == null;
    }

    @Override
    public int hashCode() {
        return uri != null ? uri.hashCode() : 0;
    }
}


