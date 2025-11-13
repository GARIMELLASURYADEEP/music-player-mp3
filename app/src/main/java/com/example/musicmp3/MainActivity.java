package com.example.musicmp3;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.DocumentsContract;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Main activity for the music player
 */
public class MainActivity extends AppCompatActivity {
    private static final int REQUEST_STORAGE_PERMISSION = 101;
    private static final int REQUEST_IMPORT_FILES = 200;
    private static final int REQUEST_IMPORT_FOLDER = 201;

    private MusicPlayerManager playerManager;
    private MusicService musicService;
    private PrefsHelper prefsHelper;
    private SongsAdapter songsAdapter;
    private List<Song> allSongs;
    private List<Playlist> playlists;

    // UI Components
    private RecyclerView recyclerViewSongs;
    private Button btnPlayPause, btnPrevious, btnNext, btnShuffle, btnLoop;
    private Button btnImportFile, btnImportFolder, btnResetData;
    private SeekBar seekBarProgress, seekBarVolume, seekBarBass, seekBarTreble, seekBarLoudness;
    private TextView textViewCurrentTime, textViewTotalTime, textViewCurrentSong;
    private Spinner spinnerPresets;
    private Handler handler;
    private Runnable updateSeekBar;

    private boolean isBound = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize managers
        playerManager = MusicPlayerManager.getInstance(this);
        prefsHelper = PrefsHelper.getInstance(this);
        handler = new Handler();
        allSongs = new ArrayList<>();
        playlists = new ArrayList<>();

        // Initialize UI
        initViews();
        setupRecyclerView();
        setupButtons();
        setupSeekBars();
        setupSpinner();
        loadData();

        // Request storage permission
        requestStoragePermission();

        // Start and bind service
        startService(new Intent(this, MusicService.class));
        bindService(new Intent(this, MusicService.class), serviceConnection, BIND_AUTO_CREATE);
    }

    private void initViews() {
        recyclerViewSongs = findViewById(R.id.recyclerViewSongs);
        btnPlayPause = findViewById(R.id.btnPlayPause);
        btnPrevious = findViewById(R.id.btnPrevious);
        btnNext = findViewById(R.id.btnNext);
        btnShuffle = findViewById(R.id.btnShuffle);
        btnLoop = findViewById(R.id.btnLoop);
        btnImportFile = findViewById(R.id.btnImportFile);
        btnImportFolder = findViewById(R.id.btnImportFolder);
        btnResetData = findViewById(R.id.btnResetData);
        seekBarProgress = findViewById(R.id.seekBarProgress);
        seekBarVolume = findViewById(R.id.seekBarVolume);
        seekBarBass = findViewById(R.id.seekBarBass);
        seekBarTreble = findViewById(R.id.seekBarTreble);
        seekBarLoudness = findViewById(R.id.seekBarLoudness);
        textViewCurrentTime = findViewById(R.id.textViewCurrentTime);
        textViewTotalTime = findViewById(R.id.textViewTotalTime);
        textViewCurrentSong = findViewById(R.id.textViewCurrentSong);
        spinnerPresets = findViewById(R.id.spinnerPresets);
    }

    private void setupRecyclerView() {
        songsAdapter = new SongsAdapter(allSongs, playerManager);
        songsAdapter.setOnSongClickListener(position -> {
            playerManager.setPlaylist(allSongs);
            playerManager.play(position);
            songsAdapter.setCurrentPlayingIndex(position);
            updateUI();
            if (musicService != null) {
                musicService.startForegroundService();
                musicService.updateNotification();
            }
        });
        recyclerViewSongs.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewSongs.setAdapter(songsAdapter);
    }

    private void setupButtons() {
        btnPlayPause.setOnClickListener(v -> {
            if (playerManager.isPlaying()) {
                playerManager.pause();
                btnPlayPause.setText("▶");
            } else {
                if (playerManager.getCurrentSong() == null && !allSongs.isEmpty()) {
                    playerManager.setPlaylist(allSongs);
                    playerManager.play(0);
                } else {
                    playerManager.resume();
                }
                btnPlayPause.setText("⏸");
            }
            updateUI();
            if (musicService != null) {
                musicService.updateNotification();
            }
        });

        btnPrevious.setOnClickListener(v -> {
            playerManager.playPrevious();
            updateUI();
            if (musicService != null) {
                musicService.updateNotification();
            }
        });

        btnNext.setOnClickListener(v -> {
            playerManager.playNext();
            updateUI();
            if (musicService != null) {
                musicService.updateNotification();
            }
        });

        btnShuffle.setOnClickListener(v -> {
            boolean shuffled = !playerManager.isShuffled();
            playerManager.setShuffled(shuffled);
            prefsHelper.saveShuffle(shuffled);
            btnShuffle.setAlpha(shuffled ? 1.0f : 0.5f);
        });

        btnLoop.setOnClickListener(v -> {
            int loopMode = playerManager.getLoopMode();
            loopMode = (loopMode + 1) % 3;
            playerManager.setLoopMode(loopMode);
            prefsHelper.saveLoopMode(loopMode);
            String[] loopModes = getResources().getStringArray(R.array.loop_modes);
            btnLoop.setText(loopModes[loopMode]);
        });

        btnImportFile.setOnClickListener(v -> openFilePicker());

        btnImportFolder.setOnClickListener(v -> openFolderPicker());

        btnResetData.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Reset Data")
                .setMessage("This will clear all songs, playlists, and settings. Continue?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    prefsHelper.clearAll();
                    allSongs.clear();
                    playlists.clear();
                    songsAdapter.setSongs(allSongs);
                    playerManager.stop();
                    playerManager.setPlaylist(new ArrayList<>());
                    updateUI();
                    Toast.makeText(this, "Data reset", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("No", null)
                .show());
    }

    private void setupSeekBars() {
        seekBarProgress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    int position = (int) (progress / 100.0 * playerManager.getDuration());
                    playerManager.seekTo(position);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        seekBarVolume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                // Volume control would require AudioManager
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        seekBarBass.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    playerManager.setBass(progress);
                    prefsHelper.saveBass(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        seekBarTreble.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    playerManager.setTreble(progress);
                    prefsHelper.saveTreble(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        seekBarLoudness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    playerManager.setLoudness(progress);
                    prefsHelper.saveLoudness(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
    }

    private void setupSpinner() {
        String[] presets = getResources().getStringArray(R.array.eq_presets);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, presets);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPresets.setAdapter(adapter);

        String savedPreset = prefsHelper.loadPreset();
        for (int i = 0; i < presets.length; i++) {
            if (presets[i].equals(savedPreset)) {
                spinnerPresets.setSelection(i);
                break;
            }
        }

        spinnerPresets.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                String preset = presets[position];
                playerManager.applyPreset(preset);
                prefsHelper.savePreset(preset);
                updateEQSliders();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });
    }

    private void loadData() {
        allSongs = prefsHelper.loadSongs();
        playlists = prefsHelper.loadPlaylists(allSongs);
        if (songsAdapter != null) {
            songsAdapter.setSongs(allSongs);
        }

        if (!allSongs.isEmpty()) {
            playerManager.setPlaylist(allSongs);
        }

        // Load settings
        playerManager.setShuffled(prefsHelper.loadShuffle());
        playerManager.setLoopMode(prefsHelper.loadLoopMode());

        // Load EQ settings
        seekBarBass.setProgress(prefsHelper.loadBass());
        seekBarTreble.setProgress(prefsHelper.loadTreble());
        seekBarLoudness.setProgress(prefsHelper.loadLoudness());

        updateUI();
    }

    private void updateUI() {
        Song currentSong = playerManager.getCurrentSong();
        if (currentSong != null) {
            textViewCurrentSong.setText(currentSong.getTitle());
            int currentIndex = playerManager.getCurrentIndex();
            if (songsAdapter != null && currentIndex >= 0) {
                songsAdapter.setCurrentPlayingIndex(currentIndex);
            }
        } else {
            textViewCurrentSong.setText(getString(R.string.no_song_selected));
            if (songsAdapter != null) {
                songsAdapter.setCurrentPlayingIndex(-1);
            }
        }

        btnPlayPause.setText(playerManager.isPlaying() ? "⏸" : "▶");
        btnShuffle.setAlpha(playerManager.isShuffled() ? 1.0f : 0.5f);

        int loopMode = playerManager.getLoopMode();
        String[] loopModes = getResources().getStringArray(R.array.loop_modes);
        btnLoop.setText(loopModes[loopMode]);

        updateSeekBar();
    }

    private void updateSeekBar() {
        if (updateSeekBar != null) {
            handler.removeCallbacks(updateSeekBar);
        }

        updateSeekBar = new Runnable() {
            @Override
            public void run() {
                if (playerManager.isPlaying()) {
                    int currentPos = playerManager.getCurrentPosition();
                    int duration = playerManager.getDuration();
                    if (duration > 0) {
                        seekBarProgress.setMax(100);
                        seekBarProgress.setProgress((int) (currentPos * 100.0 / duration));
                        textViewCurrentTime.setText(formatTime(currentPos));
                        textViewTotalTime.setText(formatTime(duration));
                    }
                }
                handler.postDelayed(this, 1000);
            }
        };
        handler.post(updateSeekBar);
    }

    private String formatTime(int milliseconds) {
        int seconds = milliseconds / 1000;
        int minutes = seconds / 60;
        seconds = seconds % 60;
        return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds);
    }

    private void updateEQSliders() {
        // This would need to read back from the equalizer, simplified for now
    }

    private void requestStoragePermission() {
        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, REQUEST_STORAGE_PERMISSION);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_STORAGE_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Storage permission granted!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Permission denied. Cannot import songs.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @SuppressWarnings("deprecation")
    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(intent, REQUEST_IMPORT_FILES);
    }

    @SuppressWarnings("deprecation")
    private void openFolderPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        startActivityForResult(intent, REQUEST_IMPORT_FOLDER);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && data != null) {
            if (requestCode == REQUEST_IMPORT_FILES) {
                if (data.getClipData() != null) {
                    int count = data.getClipData().getItemCount();
                    for (int i = 0; i < count; i++) {
                        Uri uri = data.getClipData().getItemAt(i).getUri();
                        try {
                            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            importSongFromUri(uri);
                        } catch (SecurityException e) {
                            e.printStackTrace();
                        }
                    }
                } else if (data.getData() != null) {
                    Uri uri = data.getData();
                    try {
                        getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        importSongFromUri(uri);
                    } catch (SecurityException e) {
                        e.printStackTrace();
                    }
                }
            } else if (requestCode == REQUEST_IMPORT_FOLDER) {
                Uri treeUri = data.getData();
                if (treeUri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        importFolderFromUri(treeUri);
                    } catch (SecurityException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private void importSongFromUri(Uri uri) {
        Song song = createSongFromUri(uri);
        if (song != null) {
            List<Song> newSongs = new ArrayList<>();
            newSongs.add(song);
            prefsHelper.addSongsIfNotExists(newSongs);
            allSongs = prefsHelper.loadSongs();
            songsAdapter.setSongs(allSongs);
            playerManager.setPlaylist(allSongs);
            Toast.makeText(this, "Imported: " + song.getTitle(), Toast.LENGTH_SHORT).show();
        }
    }

    private void importFolderFromUri(Uri treeUri) {
        List<Song> newSongs = new ArrayList<>();
        scanFolderForSongs(treeUri, newSongs);
        if (!newSongs.isEmpty()) {
            prefsHelper.addSongsIfNotExists(newSongs);
            allSongs = prefsHelper.loadSongs();
            songsAdapter.setSongs(allSongs);
            playerManager.setPlaylist(allSongs);
            Toast.makeText(this, "Imported " + newSongs.size() + " song(s) from folder", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "No audio files found in folder", Toast.LENGTH_SHORT).show();
        }
    }

    private void scanFolderForSongs(Uri treeUri, List<Song> songs) {
        String treeDocId = DocumentsContract.getTreeDocumentId(treeUri);
        scanFolderForSongsRecursive(treeUri, treeDocId, songs);
    }

    private void scanFolderForSongsRecursive(Uri treeUri, String parentDocId, List<Song> songs) {
        try {
            Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId);
            Cursor cursor = getContentResolver().query(childrenUri, new String[]{
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
            }, null, null, null);

            if (cursor != null) {
                while (cursor.moveToNext()) {
                    String docId = cursor.getString(0);
                    String mimeType = cursor.getString(2);
                    if (mimeType != null && mimeType.startsWith("audio/")) {
                        Uri fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId);
                        try {
                            getContentResolver().takePersistableUriPermission(fileUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (SecurityException e) {
                            // Ignore if permission already granted
                        }
                        Song song = createSongFromUri(fileUri);
                        if (song != null) {
                            songs.add(song);
                        }
                    } else if (mimeType != null && mimeType.equals(DocumentsContract.Document.MIME_TYPE_DIR)) {
                        // Recursively scan subdirectories
                        scanFolderForSongsRecursive(treeUri, docId, songs);
                    }
                }
                cursor.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private Song createSongFromUri(Uri uri) {
        try (MediaMetadataRetriever retriever = new MediaMetadataRetriever()) {
            retriever.setDataSource(this, uri);

            String title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
            if (title == null || title.isEmpty()) {
                String path = uri.getLastPathSegment();
                if (path != null && !path.isEmpty()) {
                    title = path;
                } else {
                    title = "Unknown";
                }
            }

            String durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            long duration = durationStr != null ? Long.parseLong(durationStr) : 0;

            String artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
            String album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM);

            return new Song(title, uri, duration, artist, album);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private final android.content.ServiceConnection serviceConnection = new android.content.ServiceConnection() {
        @Override
        public void onServiceConnected(android.content.ComponentName name, android.os.IBinder service) {
            MusicService.MusicBinder binder = (MusicService.MusicBinder) service;
            musicService = binder.getService();
            isBound = true;
            if (playerManager.isPlaying()) {
                musicService.startForegroundService();
            }
        }

        @Override
        public void onServiceDisconnected(android.content.ComponentName name) {
            musicService = null;
            isBound = false;
        }
    };

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (updateSeekBar != null) {
            handler.removeCallbacks(updateSeekBar);
        }
        if (isBound) {
            unbindService(serviceConnection);
            isBound = false;
        }
    }
}
