package com.example.musicmp3;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for displaying songs
 */
public class SongsAdapter extends RecyclerView.Adapter<SongsAdapter.SongViewHolder> {
    private List<Song> songs;
    private OnSongClickListener listener;
    private MusicPlayerManager playerManager;
    private int currentPlayingIndex = -1;

    public interface OnSongClickListener {
        void onSongClick(int position);
    }

    public SongsAdapter(List<Song> songs, MusicPlayerManager playerManager) {
        this.songs = songs;
        this.playerManager = playerManager;
    }

    public void setSongs(List<Song> songs) {
        this.songs = songs;
        notifyDataSetChanged();
    }

    public void setOnSongClickListener(OnSongClickListener listener) {
        this.listener = listener;
    }

    public void setCurrentPlayingIndex(int index) {
        int oldIndex = currentPlayingIndex;
        currentPlayingIndex = index;
        if (oldIndex >= 0 && oldIndex < getItemCount()) {
            notifyItemChanged(oldIndex);
        }
        if (currentPlayingIndex >= 0 && currentPlayingIndex < getItemCount()) {
            notifyItemChanged(currentPlayingIndex);
        }
    }

    @NonNull
    @Override
    public SongViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_song, parent, false);
        return new SongViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SongViewHolder holder, int position) {
        Song song = songs.get(position);
        holder.titleTextView.setText(song.getTitle());
        holder.durationTextView.setText(formatDuration(song.getDuration()));

        // Highlight currently playing song
        if (position == currentPlayingIndex) {
            holder.itemView.setBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.surface_dark));
        } else {
            holder.itemView.setBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), android.R.color.transparent));
        }

        // Update play button visibility
        if (position == currentPlayingIndex && playerManager != null && playerManager.isPlaying()) {
            holder.playButton.setText("⏸");
        } else {
            holder.playButton.setText("▶");
        }
    }

    @Override
    public int getItemCount() {
        return songs != null ? songs.size() : 0;
    }

    private String formatDuration(long durationMs) {
        long seconds = durationMs / 1000;
        long minutes = seconds / 60;
        seconds = seconds % 60;
        return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds);
    }

    class SongViewHolder extends RecyclerView.ViewHolder {
        TextView titleTextView;
        TextView durationTextView;
        Button playButton;

        SongViewHolder(@NonNull View itemView) {
            super(itemView);
            titleTextView = itemView.findViewById(R.id.textViewTitle);
            durationTextView = itemView.findViewById(R.id.textViewDuration);
            playButton = itemView.findViewById(R.id.btnPlay);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onSongClick(getAdapterPosition());
                }
            });

            playButton.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onSongClick(getAdapterPosition());
                }
            });
        }
    }
}
