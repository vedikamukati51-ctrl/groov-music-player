package com.groov.player.ui;

import com.groov.player.audio.SimpleAudioPlayer;
import com.groov.player.model.LibraryData;
import com.groov.player.model.Playlist;
import com.groov.player.model.Song;
import com.groov.player.storage.LibraryStorage;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Main Swing desktop window for GROOV Music Player with soft pastel colors.
 */
public class GroovFrame extends JFrame implements SimpleAudioPlayer.Listener {

    // Soft pastel palette
    private static final Color BG_MAIN = new Color(249, 246, 252);       // Ivory-lavender
    private static final Color BG_PANEL = new Color(239, 234, 248);      // Soft lilac
    private static final Color BG_CARD = new Color(253, 251, 255);       // Clean card white
    private static final Color BG_ACCENT_MINT = new Color(122, 201, 189);// Pastel mint
    private static final Color BG_ACCENT_LAV = new Color(220, 214, 244); // Soft periwinkle
    private static final Color BORDER_SOFT = new Color(214, 206, 234);
    private static final Color TEXT_DARK = new Color(46, 42, 66);
    private static final Color TEXT_MUTED = new Color(116, 108, 142);

    private static final int VIEW_ALL = 0;
    private static final int VIEW_RECENT = 1;
    private static final int VIEW_PLAYLIST = 2;

    private final SimpleAudioPlayer audioPlayer = new SimpleAudioPlayer();
    private final LibraryStorage storage = new LibraryStorage();
    private LibraryData data = new LibraryData();

    private int currentView = VIEW_ALL;
    private Playlist selectedPlaylist;
    private ArrayList<Song> displayedSongs = new ArrayList<>();
    private ArrayList<Song> activeQueue = new ArrayList<>();

    // UI Components
    private final JTextField searchField = new JTextField(20);
    private final JButton allSongsBtn = new JButton("All Songs (0)");
    private final JButton recentBtn = new JButton("Recently Played (0)");
    private final DefaultListModel<Playlist> playlistModel = new DefaultListModel<>();
    private final JList<Playlist> playlistList = new JList<>(playlistModel);

    private final JLabel viewHeading = new JLabel("All Songs");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"#", "Title", "Artist", "Format", "Duration"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable songTable = new JTable(tableModel);

    private final JLabel nowPlayingTitle = new JLabel("Nothing Playing");
    private final JLabel nowPlayingDetails = new JLabel("Add songs or click Demo Tracks");
    private final JLabel timeLabel = new JLabel("00:00 / 00:00");
    private final JSlider progressSlider = new JSlider(0, 1000, 0);
    private final JSlider volumeSlider = new JSlider(0, 100, 80);
    private final JLabel volumeLabel = new JLabel("80%");

    private final JButton playPauseBtn = new JButton("Play");
    private final JToggleButton shuffleBtn = new JToggleButton("Shuffle: Off");
    private final JButton repeatBtn = new JButton("Repeat: Off");
    private final JLabel statusLabel = new JLabel("Ready");

    private boolean isDraggingSeek = false;
    private boolean updatingUi = false;
    private File lastDirectory;

    public GroovFrame() {
        super("GROOV — Music Player");
        setIconImages(AppIcon.getWindowIcons());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1020, 650));
        setSize(1240, 760);

        audioPlayer.setListener(this);
        buildMenuBar();
        buildUi();
        attachListeners();
        loadSavedLibrary();

        if (!GraphicsEnvironment.isHeadless()) {
            setLocationRelativeTo(null);
        }
    }

    private void buildMenuBar() {
        JMenuBar bar = new JMenuBar();
        bar.setBackground(BG_PANEL);

        JMenu fileMenu = new JMenu("File");
        addMenuItem(fileMenu, "Open Music Files...", KeyStroke.getKeyStroke("control O"), e -> openFilesDialog());
        addMenuItem(fileMenu, "Open Music Folder...", null, e -> openFolderDialog());
        addMenuItem(fileMenu, "Load Demo Tracks", null, e -> loadDemoTracks());
        fileMenu.addSeparator();
        addMenuItem(fileMenu, "Exit", null, e -> exitApp());

        JMenu playlistMenu = new JMenu("Playlist");
        addMenuItem(playlistMenu, "New Playlist...", KeyStroke.getKeyStroke("control N"), e -> createPlaylist());
        addMenuItem(playlistMenu, "Rename Playlist...", null, e -> renamePlaylist());
        addMenuItem(playlistMenu, "Delete Playlist", null, e -> deletePlaylist());

        JMenu helpMenu = new JMenu("Help");
        addMenuItem(helpMenu, "About GROOV", null, e -> showAboutDialog());

        bar.add(fileMenu);
        bar.add(playlistMenu);
        bar.add(helpMenu);
        setJMenuBar(bar);
    }

    private static void addMenuItem(JMenu menu, String label, KeyStroke shortcut, java.awt.event.ActionListener action) {
        JMenuItem item = new JMenuItem(label);
        if (shortcut != null) {
            item.setAccelerator(shortcut);
        }
        item.addActionListener(action);
        menu.add(item);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(BG_MAIN);
        setContentPane(root);

        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildSidebar(), BorderLayout.WEST);
        root.add(buildCenterTable(), BorderLayout.CENTER);
        root.add(buildBottomControls(), BorderLayout.SOUTH);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 8));
        header.setBackground(BG_PANEL);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SOFT),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        // Left: Logo & App Name
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);
        JLabel logo = new JLabel(AppIcon.createLogoIcon(44));
        JLabel title = new JLabel("GROOV");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(TEXT_DARK);
        brand.add(logo);
        brand.add(title);

        // Center: Search Bar
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        searchPanel.setOpaque(false);
        JLabel searchLbl = new JLabel("Search:");
        searchLbl.setForeground(TEXT_DARK);
        searchField.setBackground(BG_CARD);
        searchField.setForeground(TEXT_DARK);
        searchField.setPreferredSize(new Dimension(260, 36));
        searchField.setToolTipText("Filter songs by title, artist, format, or file name");
        JButton clearBtn = styleButton(new JButton("Clear"), BG_ACCENT_LAV);
        clearBtn.addActionListener(e -> searchField.setText(""));
        searchPanel.add(searchLbl);
        searchPanel.add(searchField);
        searchPanel.add(clearBtn);

        // Right: Open Files / Folder / Demo
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        buttons.setOpaque(false);
        JButton openFilesBtn = styleButton(new JButton("+ Files"), BG_ACCENT_LAV);
        openFilesBtn.addActionListener(e -> openFilesDialog());
        JButton openFolderBtn = styleButton(new JButton("+ Folder"), BG_ACCENT_LAV);
        openFolderBtn.addActionListener(e -> openFolderDialog());
        JButton demoBtn = styleButton(new JButton("Demo Tracks"), BG_ACCENT_MINT);
        demoBtn.setForeground(Color.WHITE);
        demoBtn.addActionListener(e -> loadDemoTracks());

        buttons.add(openFilesBtn);
        buttons.add(openFolderBtn);
        buttons.add(demoBtn);

        header.add(brand, BorderLayout.WEST);
        header.add(searchPanel, BorderLayout.CENTER);
        header.add(buttons, BorderLayout.EAST);
        return header;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 12));
        sidebar.setBackground(BG_PANEL);
        sidebar.setPreferredSize(new Dimension(265, 0));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER_SOFT),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)
        ));

        JPanel navTop = new JPanel();
        navTop.setOpaque(false);
        navTop.setLayout(new BoxLayout(navTop, BoxLayout.Y_AXIS));

        JLabel libLbl = new JLabel("LIBRARY");
        libLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        libLbl.setForeground(TEXT_MUTED);
        navTop.add(libLbl);
        navTop.add(Box.createVerticalStrut(8));

        styleNavButton(allSongsBtn);
        styleNavButton(recentBtn);
        navTop.add(allSongsBtn);
        navTop.add(Box.createVerticalStrut(8));
        navTop.add(recentBtn);

        // Playlists area
        JPanel playlistSection = new JPanel(new BorderLayout(0, 8));
        playlistSection.setOpaque(false);

        JPanel plHeader = new JPanel(new BorderLayout());
        plHeader.setOpaque(false);
        JLabel plLbl = new JLabel("PLAYLISTS");
        plLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        plLbl.setForeground(TEXT_MUTED);

        JPanel plActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        plActions.setOpaque(false);
        JButton newBtn = styleSmallButton(new JButton("+"), "New playlist");
        JButton renBtn = styleSmallButton(new JButton("Edit"), "Rename playlist");
        JButton delBtn = styleSmallButton(new JButton("Del"), "Delete playlist");
        newBtn.addActionListener(e -> createPlaylist());
        renBtn.addActionListener(e -> renamePlaylist());
        delBtn.addActionListener(e -> deletePlaylist());
        plActions.add(newBtn);
        plActions.add(renBtn);
        plActions.add(delBtn);

        plHeader.add(plLbl, BorderLayout.WEST);
        plHeader.add(plActions, BorderLayout.EAST);

        playlistList.setBackground(BG_CARD);
        playlistList.setForeground(TEXT_DARK);
        playlistList.setSelectionBackground(BG_ACCENT_LAV);
        playlistList.setSelectionForeground(TEXT_DARK);
        playlistList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        playlistList.setFixedCellHeight(36);

        playlistSection.add(plHeader, BorderLayout.NORTH);
        playlistSection.add(new JScrollPane(playlistList), BorderLayout.CENTER);

        sidebar.add(navTop, BorderLayout.NORTH);
        sidebar.add(playlistSection, BorderLayout.CENTER);
        return sidebar;
    }

    private JPanel buildCenterTable() {
        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setBackground(BG_MAIN);
        center.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        viewHeading.setFont(new Font("SansSerif", Font.BOLD, 22));
        viewHeading.setForeground(TEXT_DARK);

        JPanel rowButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rowButtons.setOpaque(false);
        JButton playRowBtn = styleButton(new JButton("Play"), BG_ACCENT_MINT);
        playRowBtn.setForeground(Color.WHITE);
        playRowBtn.addActionListener(e -> playSelectedRow());
        JButton addToPlBtn = styleButton(new JButton("Add to Playlist"), BG_ACCENT_LAV);
        addToPlBtn.addActionListener(e -> addSelectedToPlaylist());
        JButton removeBtn = styleButton(new JButton("Remove"), BG_ACCENT_LAV);
        removeBtn.addActionListener(e -> removeSelectedSongs());
        rowButtons.add(playRowBtn);
        rowButtons.add(addToPlBtn);
        rowButtons.add(removeBtn);

        topBar.add(viewHeading, BorderLayout.WEST);
        topBar.add(rowButtons, BorderLayout.EAST);

        songTable.setRowHeight(38);
        songTable.setBackground(BG_CARD);
        songTable.setForeground(TEXT_DARK);
        songTable.setGridColor(BORDER_SOFT);
        songTable.setSelectionBackground(BG_ACCENT_LAV);
        songTable.setSelectionForeground(TEXT_DARK);
        songTable.setFillsViewportHeight(true);
        songTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        songTable.getTableHeader().setBackground(BG_PANEL);
        songTable.getTableHeader().setForeground(TEXT_DARK);
        songTable.getTableHeader().setPreferredSize(new Dimension(0, 36));
        songTable.getColumnModel().getColumn(0).setMaxWidth(55);
        songTable.getColumnModel().getColumn(3).setMaxWidth(95);
        songTable.getColumnModel().getColumn(4).setMaxWidth(105);

        JScrollPane scroll = new JScrollPane(songTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_SOFT));
        enableDragAndDrop(scroll);
        enableDragAndDrop(songTable);

        JLabel hint = new JLabel("Tip: Double-click any song to play, or drag & drop WAV/MP3 files onto the table.");
        hint.setForeground(TEXT_MUTED);
        hint.setFont(new Font("SansSerif", Font.PLAIN, 13));

        center.add(topBar, BorderLayout.NORTH);
        center.add(scroll, BorderLayout.CENTER);
        center.add(hint, BorderLayout.SOUTH);
        return center;
    }

    private JPanel buildBottomControls() {
        JPanel dock = new JPanel(new BorderLayout(0, 8));
        dock.setBackground(BG_PANEL);
        dock.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_SOFT),
                BorderFactory.createEmptyBorder(12, 18, 10, 18)
        ));

        // Now Playing info + Progress Slider
        JPanel topRow = new JPanel(new BorderLayout(14, 6));
        topRow.setOpaque(false);

        JPanel infoBox = new JPanel();
        infoBox.setOpaque(false);
        infoBox.setLayout(new BoxLayout(infoBox, BoxLayout.Y_AXIS));
        nowPlayingTitle.setFont(new Font("SansSerif", Font.BOLD, 17));
        nowPlayingTitle.setForeground(TEXT_DARK);
        nowPlayingDetails.setFont(new Font("SansSerif", Font.PLAIN, 14));
        nowPlayingDetails.setForeground(TEXT_MUTED);
        infoBox.add(nowPlayingTitle);
        infoBox.add(nowPlayingDetails);

        progressSlider.setOpaque(false);
        progressSlider.setEnabled(false);
        progressSlider.setPreferredSize(new Dimension(300, 30));
        timeLabel.setForeground(TEXT_DARK);
        timeLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        timeLabel.setPreferredSize(new Dimension(130, 24));
        timeLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        topRow.add(infoBox, BorderLayout.WEST);
        topRow.add(progressSlider, BorderLayout.CENTER);
        topRow.add(timeLabel, BorderLayout.EAST);

        // Transport + Volume row
        JPanel controlsRow = new JPanel(new BorderLayout(14, 0));
        controlsRow.setOpaque(false);

        JPanel transport = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        transport.setOpaque(false);

        styleButton(shuffleBtn, BG_ACCENT_LAV);
        JButton prevBtn = styleButton(new JButton("Previous"), BG_ACCENT_LAV);
        styleButton(playPauseBtn, BG_ACCENT_MINT);
        playPauseBtn.setForeground(Color.WHITE);
        playPauseBtn.setPreferredSize(new Dimension(110, 40));
        JButton stopBtn = styleButton(new JButton("Stop"), BG_ACCENT_LAV);
        JButton nextBtn = styleButton(new JButton("Next"), BG_ACCENT_LAV);
        styleButton(repeatBtn, BG_ACCENT_LAV);

        prevBtn.addActionListener(e -> playPrevious());
        playPauseBtn.addActionListener(e -> togglePlayPause());
        stopBtn.addActionListener(e -> audioPlayer.stop());
        nextBtn.addActionListener(e -> playNext(true));
        shuffleBtn.addActionListener(e -> toggleShuffle());
        repeatBtn.addActionListener(e -> cycleRepeat());

        transport.add(shuffleBtn);
        transport.add(prevBtn);
        transport.add(playPauseBtn);
        transport.add(stopBtn);
        transport.add(nextBtn);
        transport.add(repeatBtn);

        JPanel volumePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        volumePanel.setOpaque(false);
        JLabel volTitle = new JLabel("Volume:");
        volTitle.setForeground(TEXT_DARK);
        volumeSlider.setOpaque(false);
        volumeSlider.setPreferredSize(new Dimension(140, 28));
        volumeLabel.setForeground(TEXT_DARK);
        volumeLabel.setPreferredSize(new Dimension(48, 24));
        volumePanel.add(volTitle);
        volumePanel.add(volumeSlider);
        volumePanel.add(volumeLabel);

        controlsRow.add(transport, BorderLayout.CENTER);
        controlsRow.add(volumePanel, BorderLayout.EAST);

        statusLabel.setForeground(TEXT_MUTED);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JPanel stack = new JPanel(new BorderLayout(0, 6));
        stack.setOpaque(false);
        stack.add(topRow, BorderLayout.NORTH);
        stack.add(controlsRow, BorderLayout.CENTER);

        dock.add(stack, BorderLayout.CENTER);
        dock.add(statusLabel, BorderLayout.SOUTH);
        return dock;
    }

    private void attachListeners() {
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApp();
            }
        });

        allSongsBtn.addActionListener(e -> {
            playlistList.clearSelection();
            currentView = VIEW_ALL;
            selectedPlaylist = null;
            refreshView();
        });

        recentBtn.addActionListener(e -> {
            playlistList.clearSelection();
            currentView = VIEW_RECENT;
            selectedPlaylist = null;
            refreshView();
        });

        playlistList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !updatingUi) {
                Playlist chosen = playlistList.getSelectedValue();
                if (chosen != null) {
                    currentView = VIEW_PLAYLIST;
                    selectedPlaylist = chosen;
                    refreshView();
                }
            }
        });

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshTableOnly(); }
            @Override public void removeUpdate(DocumentEvent e) { refreshTableOnly(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshTableOnly(); }
        });

        songTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    playSelectedRow();
                }
            }
        });

        volumeSlider.addChangeListener(e -> {
            int val = volumeSlider.getValue();
            audioPlayer.setVolumePercent(val);
            data.setVolume(val);
            volumeLabel.setText(val + "%");
            if (!volumeSlider.getValueIsAdjusting()) {
                saveLibrary();
            }
        });

        progressSlider.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!progressSlider.isEnabled()) return;
                isDraggingSeek = true;
                updateSeekSliderFromMouse(e.getX());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!progressSlider.isEnabled()) return;
                updateSeekSliderFromMouse(e.getX());
                Song song = audioPlayer.getCurrentSong();
                isDraggingSeek = false;
                if (song != null && song.getDurationSeconds() > 0) {
                    double target = (progressSlider.getValue() / 1000.0) * song.getDurationSeconds();
                    audioPlayer.seek(target);
                }
            }

            private void updateSeekSliderFromMouse(int x) {
                int w = Math.max(1, progressSlider.getWidth());
                double ratio = Math.max(0.0, Math.min(1.0, x / (double) w));
                progressSlider.setValue((int) Math.round(ratio * 1000.0));
            }
        });

        // Spacebar Play/Pause shortcut when not typing in Search
        getRootPane().getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "togglePlay");
        getRootPane().getActionMap().put("togglePlay", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!(getFocusOwner() instanceof JTextField)) {
                    togglePlayPause();
                }
            }
        });
    }

    private void enableDragAndDrop(java.awt.Component comp) {
        new DropTarget(comp, new DropTargetAdapter() {
            @Override
            @SuppressWarnings("unchecked")
            public void drop(DropTargetDropEvent event) {
                try {
                    event.acceptDrop(DnDConstants.ACTION_COPY);
                    if (event.getTransferable().isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                        List<File> dropped = (List<File>) event.getTransferable()
                                .getTransferData(DataFlavor.javaFileListFlavor);
                        importFiles(dropped);
                        event.dropComplete(true);
                    } else {
                        event.dropComplete(false);
                    }
                } catch (Exception ex) {
                    event.dropComplete(false);
                    setStatus("Could not import dropped files: " + ex.getMessage());
                }
            }
        });
    }

    private void loadSavedLibrary() {
        try {
            data = storage.load();
        } catch (Exception e) {
            data = new LibraryData();
            setStatus("Started fresh library.");
        }
        if (data.getPlaylists().isEmpty()) {
            data.getPlaylists().add(new Playlist("Favorites"));
        }
        audioPlayer.setVolumePercent(data.getVolume());
        volumeSlider.setValue(data.getVolume());
        volumeLabel.setText(data.getVolume() + "%");
        updateModeButtons();
        refreshView();
    }

    private void saveLibrary() {
        try {
            storage.save(data);
        } catch (IOException e) {
            setStatus("Save error: " + e.getMessage());
        }
    }

    private void openFilesDialog() {
        JFileChooser chooser = new JFileChooser(lastDirectory);
        chooser.setDialogTitle("Select Music Files");
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileFilter(new FileNameExtensionFilter("Audio Files (WAV, MP3, AIFF, AU)", "wav", "mp3", "aiff", "aif", "au"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File[] files = chooser.getSelectedFiles();
            if (files != null && files.length > 0) {
                lastDirectory = files[0].getParentFile();
                importFiles(List.of(files));
            }
        }
    }

    private void openFolderDialog() {
        JFileChooser chooser = new JFileChooser(lastDirectory);
        chooser.setDialogTitle("Select Music Folder");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION && chooser.getSelectedFile() != null) {
            lastDirectory = chooser.getSelectedFile();
            importFiles(List.of(lastDirectory));
        }
    }

    private void loadDemoTracks() {
        try {
            ArrayList<File> demos = LibraryStorage.generateDemoWavs(storage.getDemoDir());
            importFiles(demos);
            setStatus("Loaded 3 demo WAV tracks.");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Could not generate demo tracks: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void importFiles(List<File> files) {
        ArrayList<Song> found = new ArrayList<>();
        ArrayList<String> errors = new ArrayList<>();
        for (File f : files) {
            LibraryStorage.collectSongs(f, found, errors);
        }
        int added = 0;
        for (Song song : found) {
            if (!data.getAllSongs().contains(song)) {
                data.getAllSongs().add(song);
                added++;
            }
            if (currentView == VIEW_PLAYLIST && selectedPlaylist != null) {
                selectedPlaylist.addSong(song);
            }
        }
        saveLibrary();
        refreshView();

        if (!errors.isEmpty()) {
            setStatus("Loaded " + found.size() + " song(s) with error: " + errors.get(0));
        } else if (found.isEmpty()) {
            setStatus("No supported audio files found.");
        } else {
            setStatus("Imported " + found.size() + " song(s) (" + added + " new).");
        }
    }

    private void createPlaylist() {
        String name = JOptionPane.showInputDialog(this, "Enter new playlist name:", "New Playlist", JOptionPane.PLAIN_MESSAGE);
        if (name == null || name.isBlank()) return;
        for (Playlist p : data.getPlaylists()) {
            if (p.getName().equalsIgnoreCase(name.trim())) {
                JOptionPane.showMessageDialog(this, "Playlist already exists.", "Duplicate Name", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }
        Playlist created = new Playlist(name.trim());
        data.getPlaylists().add(created);
        currentView = VIEW_PLAYLIST;
        selectedPlaylist = created;
        saveLibrary();
        refreshView();
    }

    private void renamePlaylist() {
        if (selectedPlaylist == null) {
            setStatus("Select a playlist first to rename.");
            return;
        }
        String name = (String) JOptionPane.showInputDialog(this, "New name:", "Rename Playlist",
                JOptionPane.PLAIN_MESSAGE, null, null, selectedPlaylist.getName());
        if (name != null && !name.isBlank()) {
            selectedPlaylist.setName(name.trim());
            saveLibrary();
            refreshView();
        }
    }

    private void deletePlaylist() {
        if (selectedPlaylist == null) {
            setStatus("Select a playlist first to delete.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete playlist '" + selectedPlaylist.getName() + "'?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            data.getPlaylists().remove(selectedPlaylist);
            selectedPlaylist = null;
            currentView = VIEW_ALL;
            saveLibrary();
            refreshView();
        }
    }

    private void addSelectedToPlaylist() {
        ArrayList<Song> selected = getSelectedTableSongs();
        if (selected.isEmpty()) {
            setStatus("Select at least one song first.");
            return;
        }
        if (data.getPlaylists().isEmpty()) {
            createPlaylist();
            if (data.getPlaylists().isEmpty()) return;
        }
        Playlist choice = (Playlist) JOptionPane.showInputDialog(
                this, "Choose playlist:", "Add to Playlist",
                JOptionPane.PLAIN_MESSAGE, null,
                data.getPlaylists().toArray(), data.getPlaylists().get(0));
        if (choice != null) {
            int count = 0;
            for (Song s : selected) {
                if (choice.addSong(s)) count++;
            }
            saveLibrary();
            refreshView();
            setStatus("Added " + count + " song(s) to '" + choice.getName() + "'.");
        }
    }

    private void removeSelectedSongs() {
        ArrayList<Song> selected = getSelectedTableSongs();
        if (selected.isEmpty()) {
            setStatus("Select songs to remove.");
            return;
        }
        if (currentView == VIEW_ALL) {
            data.getAllSongs().removeAll(selected);
            data.getRecentlyPlayed().removeAll(selected);
            for (Playlist p : data.getPlaylists()) {
                p.getSongs().removeAll(selected);
            }
        } else if (currentView == VIEW_RECENT) {
            data.getRecentlyPlayed().removeAll(selected);
        } else if (currentView == VIEW_PLAYLIST && selectedPlaylist != null) {
            selectedPlaylist.getSongs().removeAll(selected);
        }
        saveLibrary();
        refreshView();
        setStatus("Removed " + selected.size() + " song(s).");
    }

    private ArrayList<Song> getSelectedTableSongs() {
        int[] rows = songTable.getSelectedRows();
        ArrayList<Song> list = new ArrayList<>();
        for (int row : rows) {
            if (row >= 0 && row < displayedSongs.size()) {
                list.add(displayedSongs.get(row));
            }
        }
        return list;
    }

    private void playSelectedRow() {
        int row = songTable.getSelectedRow();
        if (row >= 0 && row < displayedSongs.size()) {
            activeQueue = new ArrayList<>(displayedSongs);
            if (data.isShuffle()) {
                Collections.shuffle(activeQueue);
            }
            playSong(displayedSongs.get(row));
        }
    }

    private void playSong(Song song) {
        if (song == null || !song.exists()) {
            JOptionPane.showMessageDialog(this, "Song file was not found on disk.", "Playback Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        audioPlayer.play(song);
        // Record in Recently Played (most recent first, max 20)
        data.getRecentlyPlayed().remove(song);
        data.getRecentlyPlayed().add(0, song);
        while (data.getRecentlyPlayed().size() > 20) {
            data.getRecentlyPlayed().remove(data.getRecentlyPlayed().size() - 1);
        }
        saveLibrary();
        refreshView();
        setStatus("Playing: " + song.getTitle());
    }

    private void togglePlayPause() {
        if (audioPlayer.isPlaying()) {
            if (audioPlayer.isPaused()) {
                audioPlayer.resume();
            } else {
                audioPlayer.pause();
            }
        } else if (audioPlayer.getCurrentSong() != null) {
            playSong(audioPlayer.getCurrentSong());
        } else if (!displayedSongs.isEmpty()) {
            activeQueue = new ArrayList<>(displayedSongs);
            playSong(displayedSongs.get(0));
        } else {
            setStatus("Add songs or click Demo Tracks to start.");
        }
    }

    private void playNext(boolean manual) {
        if (activeQueue.isEmpty()) {
            activeQueue = new ArrayList<>(displayedSongs);
        }
        if (activeQueue.isEmpty()) return;

        Song current = audioPlayer.getCurrentSong();
        if (!manual && LibraryData.REPEAT_ONE.equals(data.getRepeatMode()) && current != null) {
            playSong(current);
            return;
        }
        int idx = current != null ? activeQueue.indexOf(current) : -1;
        int nextIdx = idx + 1;
        if (nextIdx >= activeQueue.size()) {
            if (manual || LibraryData.REPEAT_ALL.equals(data.getRepeatMode())) {
                nextIdx = 0;
            } else {
                setStatus("Playlist finished.");
                return;
            }
        }
        playSong(activeQueue.get(nextIdx));
    }

    private void playPrevious() {
        if (audioPlayer.getCurrentSong() != null && audioPlayer.getCurrentSeconds() > 3.0) {
            audioPlayer.seek(0.0);
            return;
        }
        if (activeQueue.isEmpty()) {
            activeQueue = new ArrayList<>(displayedSongs);
        }
        if (activeQueue.isEmpty()) return;
        Song current = audioPlayer.getCurrentSong();
        int idx = current != null ? activeQueue.indexOf(current) : 0;
        int prevIdx = (idx - 1 + activeQueue.size()) % activeQueue.size();
        playSong(activeQueue.get(prevIdx));
    }

    private void toggleShuffle() {
        data.setShuffle(!data.isShuffle());
        if (data.isShuffle() && !activeQueue.isEmpty()) {
            Collections.shuffle(activeQueue);
        } else {
            activeQueue = new ArrayList<>(displayedSongs);
        }
        updateModeButtons();
        saveLibrary();
    }

    private void cycleRepeat() {
        String cur = data.getRepeatMode();
        if (LibraryData.REPEAT_OFF.equals(cur)) {
            data.setRepeatMode(LibraryData.REPEAT_ALL);
        } else if (LibraryData.REPEAT_ALL.equals(cur)) {
            data.setRepeatMode(LibraryData.REPEAT_ONE);
        } else {
            data.setRepeatMode(LibraryData.REPEAT_OFF);
        }
        updateModeButtons();
        saveLibrary();
    }

    private void updateModeButtons() {
        shuffleBtn.setSelected(data.isShuffle());
        shuffleBtn.setText(data.isShuffle() ? "Shuffle: On" : "Shuffle: Off");
        shuffleBtn.setBackground(data.isShuffle() ? BG_ACCENT_MINT : BG_ACCENT_LAV);
        shuffleBtn.setForeground(data.isShuffle() ? Color.WHITE : TEXT_DARK);

        String rep = data.getRepeatMode();
        repeatBtn.setText("Repeat: " + (LibraryData.REPEAT_ALL.equals(rep) ? "All"
                : LibraryData.REPEAT_ONE.equals(rep) ? "One" : "Off"));
        boolean repActive = !LibraryData.REPEAT_OFF.equals(rep);
        repeatBtn.setBackground(repActive ? BG_ACCENT_MINT : BG_ACCENT_LAV);
        repeatBtn.setForeground(repActive ? Color.WHITE : TEXT_DARK);
    }

    private void refreshView() {
        allSongsBtn.setText("All Songs (" + data.getAllSongs().size() + ")");
        recentBtn.setText("Recently Played (" + data.getRecentlyPlayed().size() + ")");
        allSongsBtn.setBackground(currentView == VIEW_ALL ? BG_ACCENT_LAV : BG_CARD);
        recentBtn.setBackground(currentView == VIEW_RECENT ? BG_ACCENT_LAV : BG_CARD);

        updatingUi = true;
        playlistModel.clear();
        for (Playlist p : data.getPlaylists()) {
            playlistModel.addElement(p);
        }
        if (currentView == VIEW_PLAYLIST && selectedPlaylist != null) {
            playlistList.setSelectedValue(selectedPlaylist, true);
            viewHeading.setText(selectedPlaylist.getName());
        } else if (currentView == VIEW_RECENT) {
            viewHeading.setText("Recently Played");
        } else {
            viewHeading.setText("All Songs");
        }
        updatingUi = false;

        refreshTableOnly();
    }

    private void refreshTableOnly() {
        ArrayList<Song> source;
        if (currentView == VIEW_RECENT) {
            source = data.getRecentlyPlayed();
        } else if (currentView == VIEW_PLAYLIST && selectedPlaylist != null) {
            source = selectedPlaylist.getSongs();
        } else {
            source = data.getAllSongs();
        }

        String query = searchField.getText();
        displayedSongs = new ArrayList<>();
        for (Song song : source) {
            if (song.matches(query)) {
                displayedSongs.add(song);
            }
        }

        tableModel.setRowCount(0);
        Song current = audioPlayer.getCurrentSong();
        for (int i = 0; i < displayedSongs.size(); i++) {
            Song s = displayedSongs.get(i);
            String marker = s.equals(current) ? "▶" : String.valueOf(i + 1);
            tableModel.addRow(new Object[]{marker, s.getTitle(), s.getArtist(), s.getFormat(), s.getFormattedDuration()});
        }
    }

    private void showAboutDialog() {
        JOptionPane.showMessageDialog(
                this,
                "GROOV — Desktop Music Player\n"
                        + "Version 1.0.0  •  Java " + System.getProperty("java.version") + "\n"
                        + "Built with Java Swing & Java Sound API\n"
                        + "Supports WAV, MP3, AIFF, AU",
                "About GROOV",
                JOptionPane.INFORMATION_MESSAGE,
                AppIcon.createLogoIcon(64)
        );
    }

    private void exitApp() {
        audioPlayer.stop();
        saveLibrary();
        dispose();
        System.exit(0);
    }

    private void setStatus(String message) {
        statusLabel.setText(message);
    }

    @Override
    public void onProgress(double currentSeconds, double totalSeconds) {
        SwingUtilities.invokeLater(() -> {
            if (!isDraggingSeek) {
                timeLabel.setText(Song.formatTime(currentSeconds) + " / " + Song.formatTime(totalSeconds));
                if (totalSeconds > 0) {
                    int val = (int) Math.round((currentSeconds / totalSeconds) * 1000.0);
                    progressSlider.setValue(Math.max(0, Math.min(1000, val)));
                } else {
                    progressSlider.setValue(0);
                }
            }
        });
    }

    @Override
    public void onStateChanged(boolean playing, boolean paused, Song currentSong) {
        SwingUtilities.invokeLater(() -> {
            playPauseBtn.setText(playing && !paused ? "Pause" : "Play");
            if (currentSong != null) {
                nowPlayingTitle.setText(currentSong.getTitle());
                nowPlayingDetails.setText(currentSong.getArtist() + "  •  " + currentSong.getFormat());
                progressSlider.setEnabled(currentSong.getDurationSeconds() > 0);
            } else {
                nowPlayingTitle.setText("Nothing Playing");
                nowPlayingDetails.setText("Add songs or click Demo Tracks");
                progressSlider.setEnabled(false);
            }
            refreshTableOnly();
        });
    }

    @Override
    public void onTrackFinished(Song finishedSong) {
        SwingUtilities.invokeLater(() -> playNext(false));
    }

    @Override
    public void onError(String message) {
        SwingUtilities.invokeLater(() -> {
            setStatus(message);
            JOptionPane.showMessageDialog(this, message, "Playback Error", JOptionPane.ERROR_MESSAGE);
        });
    }

    private static <T extends javax.swing.AbstractButton> T styleButton(T btn, Color bg) {
        btn.setBackground(bg);
        btn.setForeground(TEXT_DARK);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SOFT),
                BorderFactory.createEmptyBorder(8, 14, 8, 14)
        ));
        return btn;
    }

    private static JButton styleSmallButton(JButton btn, String tip) {
        btn.setToolTipText(tip);
        btn.setBackground(BG_ACCENT_LAV);
        btn.setForeground(TEXT_DARK);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SOFT),
                BorderFactory.createEmptyBorder(4, 9, 4, 9)
        ));
        return btn;
    }

    private static void styleNavButton(JButton btn) {
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setForeground(TEXT_DARK);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SOFT),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
    }
}
