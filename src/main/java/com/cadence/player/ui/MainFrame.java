package com.cadence.player.ui;

import com.cadence.player.controller.MusicPlayerController;
import com.cadence.player.controller.MusicPlayerController.ImportResult;
import com.cadence.player.controller.MusicPlayerController.ViewMode;
import com.cadence.player.model.PlaybackState;
import com.cadence.player.model.Playlist;
import com.cadence.player.model.PlaylistStorageException;
import com.cadence.player.model.RepeatMode;
import com.cadence.player.model.Track;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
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
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Main Swing desktop window for Cadence Music Player.
 */
public class MainFrame extends JFrame implements MusicPlayerController.ViewListener {

    private final MusicPlayerController controller;

    private final TrackTableModel tableModel = new TrackTableModel();
    private final JTable trackTable = new JTable(tableModel);
    private final DefaultListModel<Playlist> playlistListModel = new DefaultListModel<>();
    private final JList<Playlist> playlistList = new JList<>(playlistListModel);
    private final DefaultListModel<Track> recentMiniModel = new DefaultListModel<>();
    private final JList<Track> recentMiniList = new JList<>(recentMiniModel);

    private final JTextField searchField = new JTextField(22);
    private final JButton clearSearchBtn = new JButton("✕");
    private final JButton allTracksBtn = new JButton("All Music");
    private final JButton recentTracksBtn = new JButton("Recently Played");
    private final JLabel viewTitleLabel = new JLabel("All Music");
    private final JLabel viewStatsLabel = new JLabel("0 tracks");

    private final JButton moveUpBtn = new JButton("▲");
    private final JButton moveDownBtn = new JButton("▼");
    private final JButton removeSelectedBtn = new JButton("Remove");
    private final JButton clearViewBtn = new JButton("Clear");

    private final VisualizerPanel visualizerPanel = new VisualizerPanel();
    private final JLabel nowTitleLabel = new JLabel("Nothing Playing");
    private final JLabel nowArtistLabel = new JLabel("Select a track or load Demo Pack");
    private final JLabel nowAlbumLabel = new JLabel(" ");
    private final JLabel nowMetaLabel = new JLabel(" ");

    private final JLabel elapsedLabel = new JLabel("00:00");
    private final JLabel totalLabel = new JLabel("00:00");
    private final JSlider progressSlider = new JSlider(0, 1000, 0);

    private final JToggleButton shuffleBtn = new JToggleButton();
    private final JButton prevBtn = new JButton();
    private final JButton playPauseBtn = new JButton();
    private final JButton stopBtn = new JButton();
    private final JButton nextBtn = new JButton();
    private final JButton repeatBtn = new JButton();
    private final JButton muteBtn = new JButton();
    private final JSlider volumeSlider = new JSlider(0, 100, 80);
    private final JLabel volumeValueLabel = new JLabel("80%");
    private final JButton themeToggleBtn = new JButton("Pastel Dusk");
    private final JLabel statusLabel = new JLabel("Ready");

    private JPanel rootPanel;
    private JPanel headerPanel;
    private JPanel sidebarPanel;
    private JPanel centerPanel;
    private JPanel nowPlayingPanel;
    private JPanel bottomDock;

    private boolean isUserSeeking = false;
    private boolean updatingControlsProgrammatically = false;
    private double currentTrackTotalSeconds = 0.0;
    private File lastVisitedDirectory;

    public MainFrame(MusicPlayerController controller) {
        super("GROOV — Music Player");
        this.controller = controller;
        this.controller.setViewListener(this);

        setIconImages(BrandAssets.getWindowIcons());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1020, 660));
        setSize(1200, 760);

        initMenuBar();
        initLayout();
        initListeners();
        initKeyboardShortcuts();

        controller.loadPersistedState();
        applyTheme(controller.isDarkTheme(), false);

        if (!GraphicsEnvironment.isHeadless()) {
            setLocationRelativeTo(null);
        }
    }

    private void initMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("File");
        fileMenu.setMnemonic(KeyEvent.VK_F);
        fileMenu.add(menuItem("Open Music Files...", KeyStroke.getKeyStroke("control O"), e -> chooseAndImportFiles()));
        fileMenu.add(menuItem("Open Music Folder...", KeyStroke.getKeyStroke("control shift O"), e -> chooseAndImportFolder()));
        fileMenu.add(menuItem("Load Demo Audio Pack", null, e -> loadDemoPack()));
        fileMenu.addSeparator();
        fileMenu.add(menuItem("Import M3U Playlist...", null, e -> importM3UPlaylist()));
        fileMenu.add(menuItem("Export Current View as M3U...", null, e -> exportM3UPlaylist()));
        fileMenu.addSeparator();
        fileMenu.add(menuItem("Exit", KeyStroke.getKeyStroke("alt F4"), e -> exitApplication()));

        JMenu playbackMenu = new JMenu("Playback");
        playbackMenu.setMnemonic(KeyEvent.VK_P);
        playbackMenu.add(menuItem("Play / Pause", null, e -> controller.togglePlayPause()));
        playbackMenu.add(menuItem("Stop", null, e -> controller.stop()));
        playbackMenu.add(menuItem("Previous Track", null, e -> controller.playPrevious()));
        playbackMenu.add(menuItem("Next Track", null, e -> controller.playNext()));
        playbackMenu.addSeparator();
        playbackMenu.add(menuItem("Toggle Shuffle", KeyStroke.getKeyStroke("control S"), e -> controller.toggleShuffle()));
        playbackMenu.add(menuItem("Cycle Repeat Mode", KeyStroke.getKeyStroke("control R"), e -> controller.cycleRepeatMode()));
        playbackMenu.add(menuItem("Mute / Unmute", KeyStroke.getKeyStroke("control M"), e -> controller.toggleMute()));

        JMenu playlistMenu = new JMenu("Playlist");
        playlistMenu.setMnemonic(KeyEvent.VK_L);
        playlistMenu.add(menuItem("New Playlist...", KeyStroke.getKeyStroke("control N"), e -> promptCreatePlaylist()));
        playlistMenu.add(menuItem("Rename Selected Playlist...", null, e -> promptRenamePlaylist()));
        playlistMenu.add(menuItem("Delete Selected Playlist", null, e -> promptDeletePlaylist()));

        JMenu viewMenu = new JMenu("View");
        viewMenu.setMnemonic(KeyEvent.VK_V);
        viewMenu.add(menuItem("All Music", null, e -> controller.selectAllTracksView()));
        viewMenu.add(menuItem("Recently Played", null, e -> controller.selectRecentlyPlayedView()));
        viewMenu.addSeparator();
        viewMenu.add(menuItem("Toggle Dark / Light Theme", KeyStroke.getKeyStroke("control T"), e -> toggleTheme()));

        JMenu helpMenu = new JMenu("Help");
        helpMenu.setMnemonic(KeyEvent.VK_H);
        helpMenu.add(menuItem("About GROOV", null, e -> new AboutDialog(this).setVisible(true)));

        menuBar.add(fileMenu);
        menuBar.add(playbackMenu);
        menuBar.add(playlistMenu);
        menuBar.add(viewMenu);
        menuBar.add(helpMenu);
        setJMenuBar(menuBar);
    }

    private static JMenuItem menuItem(String text, KeyStroke accelerator, java.awt.event.ActionListener listener) {
        JMenuItem item = new JMenuItem(text);
        if (accelerator != null) {
            item.setAccelerator(accelerator);
        }
        item.addActionListener(listener);
        return item;
    }

    private void initLayout() {
        rootPanel = new JPanel(new BorderLayout(0, 0));
        setContentPane(rootPanel);

        headerPanel = buildTopHeader();
        rootPanel.add(headerPanel, BorderLayout.NORTH);

        sidebarPanel = buildSidebar();
        centerPanel = buildCenterWorkspace();
        nowPlayingPanel = buildNowPlayingPanel();

        JSplitPane centerRightSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, centerPanel, nowPlayingPanel);
        centerRightSplit.setResizeWeight(1.0);
        centerRightSplit.setDividerSize(4);
        centerRightSplit.setBorder(null);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, sidebarPanel, centerRightSplit);
        mainSplit.setDividerLocation(225);
        mainSplit.setDividerSize(4);
        mainSplit.setBorder(null);

        rootPanel.add(mainSplit, BorderLayout.CENTER);
        bottomDock = buildBottomDock();
        rootPanel.add(bottomDock, BorderLayout.SOUTH);
    }

    private JPanel buildTopHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 8));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(128, 128, 128, 55)),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        // Left: Brand logo + name
        JPanel brandBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandBox.setOpaque(false);
        JLabel logoLabel = new JLabel(BrandAssets.createLogoIcon(34));
        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        JLabel appTitle = new JLabel("GROOV");
        appTitle.setFont(appTitle.getFont().deriveFont(Font.BOLD, 17f));
        JLabel appSub = new JLabel("Desktop Music Player");
        appSub.setFont(appSub.getFont().deriveFont(11f));
        appSub.setForeground(new Color(140, 150, 170));
        titleStack.add(appTitle);
        titleStack.add(appSub);
        brandBox.add(logoLabel);
        brandBox.add(titleStack);

        // Center: Search bar
        JPanel searchWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 2));
        searchWrap.setOpaque(false);
        searchField.putClientProperty("JTextField.placeholderText", "Search by title, artist, album, or format...");
        searchField.setPreferredSize(new Dimension(320, 32));
        clearSearchBtn.setToolTipText("Clear search");
        clearSearchBtn.setFocusable(false);
        clearSearchBtn.setVisible(false);
        searchWrap.add(new JLabel("Search:"));
        searchWrap.add(searchField);
        searchWrap.add(clearSearchBtn);

        // Right: Quick actions
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        actions.setOpaque(false);
        JButton openFilesBtn = new JButton("+ Files");
        openFilesBtn.setToolTipText("Add audio files (MP3, WAV, AIFF, AU)");
        openFilesBtn.addActionListener(e -> chooseAndImportFiles());

        JButton openFolderBtn = new JButton("+ Folder");
        openFolderBtn.setToolTipText("Scan a folder for music files");
        openFolderBtn.addActionListener(e -> chooseAndImportFolder());

        JButton demoBtn = new JButton("Demo Pack");
        demoBtn.setToolTipText("Generate and load sample polyphonic tracks");
        demoBtn.addActionListener(e -> loadDemoPack());

        themeToggleBtn.setToolTipText("Switch between Dark and Light theme");
        themeToggleBtn.addActionListener(e -> toggleTheme());

        actions.add(openFilesBtn);
        actions.add(openFolderBtn);
        actions.add(demoBtn);
        actions.add(themeToggleBtn);

        header.add(brandBox, BorderLayout.WEST);
        header.add(searchWrap, BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 10));
        sidebar.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 8));
        sidebar.setPreferredSize(new Dimension(225, 0));

        JPanel librarySection = new JPanel();
        librarySection.setLayout(new BoxLayout(librarySection, BoxLayout.Y_AXIS));
        librarySection.setOpaque(false);

        JLabel libHeader = new JLabel("LIBRARY");
        libHeader.setFont(libHeader.getFont().deriveFont(Font.BOLD, 11f));
        libHeader.setForeground(new Color(130, 142, 165));
        libHeader.setAlignmentX(Component.LEFT_ALIGNMENT);

        styleSidebarNavButton(allTracksBtn);
        styleSidebarNavButton(recentTracksBtn);

        librarySection.add(libHeader);
        librarySection.add(Box.createVerticalStrut(6));
        librarySection.add(allTracksBtn);
        librarySection.add(Box.createVerticalStrut(4));
        librarySection.add(recentTracksBtn);

        // Playlists section
        JPanel playlistSection = new JPanel(new BorderLayout(0, 6));
        playlistSection.setOpaque(false);

        JPanel playlistHeaderRow = new JPanel(new BorderLayout());
        playlistHeaderRow.setOpaque(false);
        JLabel plHeader = new JLabel("PLAYLISTS");
        plHeader.setFont(plHeader.getFont().deriveFont(Font.BOLD, 11f));
        plHeader.setForeground(new Color(130, 142, 165));

        JPanel plButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        plButtons.setOpaque(false);
        JButton newPlBtn = compactToolBtn("+", "Create new playlist");
        JButton renamePlBtn = compactToolBtn("✎", "Rename selected playlist");
        JButton deletePlBtn = compactToolBtn("🗑", "Delete selected playlist");
        newPlBtn.addActionListener(e -> promptCreatePlaylist());
        renamePlBtn.addActionListener(e -> promptRenamePlaylist());
        deletePlBtn.addActionListener(e -> promptDeletePlaylist());
        plButtons.add(newPlBtn);
        plButtons.add(renamePlBtn);
        plButtons.add(deletePlBtn);

        playlistHeaderRow.add(plHeader, BorderLayout.WEST);
        playlistHeaderRow.add(plButtons, BorderLayout.EAST);

        playlistList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        playlistList.setFixedCellHeight(30);
        playlistList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Playlist p) {
                    setText("♫  " + p.getName() + " (" + p.size() + ")");
                }
                setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
                return this;
            }
        });

        playlistSection.add(playlistHeaderRow, BorderLayout.NORTH);
        playlistSection.add(new JScrollPane(playlistList), BorderLayout.CENTER);

        sidebar.add(librarySection, BorderLayout.NORTH);
        sidebar.add(playlistSection, BorderLayout.CENTER);
        return sidebar;
    }

    private static void styleSidebarNavButton(JButton btn) {
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        btn.setPreferredSize(new Dimension(190, 34));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private static JButton compactToolBtn(String text, String tooltip) {
        JButton btn = new JButton(text);
        btn.setToolTipText(tooltip);
        btn.setMargin(new java.awt.Insets(2, 6, 2, 6));
        btn.setFocusable(false);
        return btn;
    }

    private JPanel buildCenterWorkspace() {
        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setBorder(BorderFactory.createEmptyBorder(12, 8, 12, 8));

        JPanel topRow = new JPanel(new BorderLayout(8, 4));
        topRow.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        viewTitleLabel.setFont(viewTitleLabel.getFont().deriveFont(Font.BOLD, 20f));
        viewStatsLabel.setFont(viewStatsLabel.getFont().deriveFont(12f));
        viewStatsLabel.setForeground(new Color(140, 150, 170));
        titleBox.add(viewTitleLabel);
        titleBox.add(viewStatsLabel);

        JPanel tableActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        tableActions.setOpaque(false);
        JButton playSelBtn = new JButton("Play Selected");
        playSelBtn.addActionListener(e -> playSelectedRow());
        JButton addToPlBtn = new JButton("Add to Playlist");
        addToPlBtn.addActionListener(e -> promptAddSelectedToPlaylist());
        moveUpBtn.setToolTipText("Move selected track up (Playlist view)");
        moveDownBtn.setToolTipText("Move selected track down (Playlist view)");
        moveUpBtn.addActionListener(e -> moveSelectedTrack(-1));
        moveDownBtn.addActionListener(e -> moveSelectedTrack(1));
        removeSelectedBtn.addActionListener(e -> removeSelectedTracks());
        clearViewBtn.addActionListener(e -> confirmAndClearView());

        tableActions.add(playSelBtn);
        tableActions.add(addToPlBtn);
        tableActions.add(moveUpBtn);
        tableActions.add(moveDownBtn);
        tableActions.add(removeSelectedBtn);
        tableActions.add(clearViewBtn);

        topRow.add(titleBox, BorderLayout.WEST);
        topRow.add(tableActions, BorderLayout.EAST);

        configureTrackTable();
        JScrollPane tableScroll = new JScrollPane(trackTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(new Color(128, 128, 128, 50)));
        installFileDropTarget(tableScroll);
        installFileDropTarget(trackTable);

        JLabel dragHint = new JLabel("Tip: Drag & drop MP3, WAV, AIFF, or AU files/folders anywhere onto the track list, or double-click a song to play.");
        dragHint.setFont(dragHint.getFont().deriveFont(11f));
        dragHint.setForeground(new Color(130, 142, 165));

        center.add(topRow, BorderLayout.NORTH);
        center.add(tableScroll, BorderLayout.CENTER);
        center.add(dragHint, BorderLayout.SOUTH);
        return center;
    }

    private void configureTrackTable() {
        trackTable.setRowHeight(30);
        trackTable.setShowHorizontalLines(true);
        trackTable.setShowVerticalLines(false);
        trackTable.setFillsViewportHeight(true);
        trackTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        trackTable.getTableHeader().setReorderingAllowed(false);

        TableColumnModel cols = trackTable.getColumnModel();
        cols.getColumn(0).setMaxWidth(44);
        cols.getColumn(0).setPreferredWidth(38);
        cols.getColumn(1).setPreferredWidth(230);
        cols.getColumn(2).setPreferredWidth(150);
        cols.getColumn(3).setPreferredWidth(140);
        cols.getColumn(4).setMaxWidth(76);
        cols.getColumn(4).setPreferredWidth(64);
        cols.getColumn(5).setMaxWidth(84);
        cols.getColumn(5).setPreferredWidth(72);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        cols.getColumn(0).setCellRenderer(centerRenderer);
        cols.getColumn(4).setCellRenderer(centerRenderer);
        cols.getColumn(5).setCellRenderer(centerRenderer);
    }

    private JPanel buildNowPlayingPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 8, 12, 14));
        panel.setPreferredSize(new Dimension(285, 0));
        panel.setMinimumSize(new Dimension(250, 0));

        JPanel topCard = new JPanel(new BorderLayout(0, 8));
        topCard.setOpaque(false);

        JLabel header = new JLabel("NOW PLAYING");
        header.setFont(header.getFont().deriveFont(Font.BOLD, 11f));
        header.setForeground(new Color(130, 142, 165));

        JPanel infoStack = new JPanel();
        infoStack.setOpaque(false);
        infoStack.setLayout(new BoxLayout(infoStack, BoxLayout.Y_AXIS));

        nowTitleLabel.setFont(nowTitleLabel.getFont().deriveFont(Font.BOLD, 15f));
        nowArtistLabel.setFont(nowArtistLabel.getFont().deriveFont(13f));
        nowAlbumLabel.setFont(nowAlbumLabel.getFont().deriveFont(12f));
        nowAlbumLabel.setForeground(new Color(140, 150, 170));
        nowMetaLabel.setFont(nowMetaLabel.getFont().deriveFont(11f));
        nowMetaLabel.setForeground(BrandAssets.ACCENT_PRIMARY);

        infoStack.add(nowTitleLabel);
        infoStack.add(Box.createVerticalStrut(3));
        infoStack.add(nowArtistLabel);
        infoStack.add(Box.createVerticalStrut(2));
        infoStack.add(nowAlbumLabel);
        infoStack.add(Box.createVerticalStrut(4));
        infoStack.add(nowMetaLabel);

        topCard.add(header, BorderLayout.NORTH);
        topCard.add(visualizerPanel, BorderLayout.CENTER);
        topCard.add(infoStack, BorderLayout.SOUTH);

        // Mini recently played quick list
        JPanel recentBox = new JPanel(new BorderLayout(0, 6));
        recentBox.setOpaque(false);
        JLabel recentHdr = new JLabel("RECENTLY PLAYED");
        recentHdr.setFont(recentHdr.getFont().deriveFont(Font.BOLD, 11f));
        recentHdr.setForeground(new Color(130, 142, 165));

        recentMiniList.setFixedCellHeight(26);
        recentMiniList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        recentMiniList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Track t) {
                    setText("• " + t.getTitle() + " (" + t.getFormattedDuration() + ")");
                }
                setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
                return this;
            }
        });

        recentBox.add(recentHdr, BorderLayout.NORTH);
        recentBox.add(new JScrollPane(recentMiniList), BorderLayout.CENTER);

        panel.add(topCard, BorderLayout.NORTH);
        panel.add(recentBox, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildBottomDock() {
        JPanel dock = new JPanel(new BorderLayout(0, 4));
        dock.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(128, 128, 128, 55)),
                BorderFactory.createEmptyBorder(8, 16, 6, 16)
        ));

        // Progress bar row
        JPanel progressRow = new JPanel(new BorderLayout(10, 0));
        progressRow.setOpaque(false);
        elapsedLabel.setPreferredSize(new Dimension(52, 20));
        totalLabel.setPreferredSize(new Dimension(52, 20));
        totalLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        progressSlider.setEnabled(false);
        progressSlider.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        progressRow.add(elapsedLabel, BorderLayout.WEST);
        progressRow.add(progressSlider, BorderLayout.CENTER);
        progressRow.add(totalLabel, BorderLayout.EAST);

        // Transport + volume row
        JPanel controlsRow = new JPanel(new BorderLayout(12, 0));
        controlsRow.setOpaque(false);

        JPanel transportCenter = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 2));
        transportCenter.setOpaque(false);

        shuffleBtn.setToolTipText("Shuffle");
        prevBtn.setToolTipText("Previous track");
        playPauseBtn.setToolTipText("Play / Pause (Space)");
        stopBtn.setToolTipText("Stop");
        nextBtn.setToolTipText("Next track");
        repeatBtn.setToolTipText("Cycle repeat mode");

        styleControlButton(shuffleBtn, 36, 36);
        styleControlButton(prevBtn, 38, 36);
        styleControlButton(playPauseBtn, 50, 40);
        styleControlButton(stopBtn, 38, 36);
        styleControlButton(nextBtn, 38, 36);
        styleControlButton(repeatBtn, 38, 36);

        playPauseBtn.setBackground(BrandAssets.ACCENT_PRIMARY);

        transportCenter.add(shuffleBtn);
        transportCenter.add(prevBtn);
        transportCenter.add(playPauseBtn);
        transportCenter.add(stopBtn);
        transportCenter.add(nextBtn);
        transportCenter.add(repeatBtn);

        JPanel volumeBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        volumeBox.setOpaque(false);
        styleControlButton(muteBtn, 34, 32);
        muteBtn.setToolTipText("Mute / Unmute");
        volumeSlider.setPreferredSize(new Dimension(115, 24));
        volumeSlider.setToolTipText("Volume");
        volumeValueLabel.setPreferredSize(new Dimension(38, 20));
        volumeBox.add(muteBtn);
        volumeBox.add(volumeSlider);
        volumeBox.add(volumeValueLabel);

        // Spacer on left for balanced centering
        JPanel leftSpacer = new JPanel();
        leftSpacer.setOpaque(false);
        leftSpacer.setPreferredSize(new Dimension(195, 10));

        controlsRow.add(leftSpacer, BorderLayout.WEST);
        controlsRow.add(transportCenter, BorderLayout.CENTER);
        controlsRow.add(volumeBox, BorderLayout.EAST);

        // Status bar
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setOpaque(false);
        statusBar.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
        statusLabel.setFont(statusLabel.getFont().deriveFont(11f));
        statusBar.add(statusLabel, BorderLayout.WEST);

        JPanel centerStack = new JPanel(new BorderLayout(0, 4));
        centerStack.setOpaque(false);
        centerStack.add(progressRow, BorderLayout.NORTH);
        centerStack.add(controlsRow, BorderLayout.CENTER);

        dock.add(centerStack, BorderLayout.CENTER);
        dock.add(statusBar, BorderLayout.SOUTH);
        return dock;
    }

    private static void styleControlButton(javax.swing.AbstractButton btn, int w, int h) {
        btn.setPreferredSize(new Dimension(w, h));
        btn.setFocusable(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void initListeners() {
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });

        allTracksBtn.addActionListener(e -> {
            playlistList.clearSelection();
            controller.selectAllTracksView();
        });

        recentTracksBtn.addActionListener(e -> {
            playlistList.clearSelection();
            controller.selectRecentlyPlayedView();
        });

        playlistList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !updatingControlsProgrammatically) {
                Playlist selected = playlistList.getSelectedValue();
                if (selected != null) {
                    controller.selectPlaylist(selected);
                }
            }
        });

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { updateSearch(); }
            @Override
            public void removeUpdate(DocumentEvent e) { updateSearch(); }
            @Override
            public void changedUpdate(DocumentEvent e) { updateSearch(); }

            private void updateSearch() {
                String q = searchField.getText();
                clearSearchBtn.setVisible(q != null && !q.isEmpty());
                controller.setSearchQuery(q);
            }
        });

        clearSearchBtn.addActionListener(e -> {
            searchField.setText("");
            searchField.requestFocusInWindow();
        });

        trackTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    playSelectedRow();
                }
            }

            @Override
            public void mousePressed(MouseEvent e) { maybeShowContextMenu(e); }

            @Override
            public void mouseReleased(MouseEvent e) { maybeShowContextMenu(e); }

            private void maybeShowContextMenu(MouseEvent e) {
                if (!e.isPopupTrigger()) {
                    return;
                }
                int row = trackTable.rowAtPoint(e.getPoint());
                if (row >= 0 && !trackTable.isRowSelected(row)) {
                    trackTable.setRowSelectionInterval(row, row);
                }
                showTrackContextMenu(e.getComponent(), e.getX(), e.getY());
            }
        });

        recentMiniList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    Track selected = recentMiniList.getSelectedValue();
                    if (selected != null) {
                        controller.playTrackFromDisplayedList(selected);
                    }
                }
            }
        });

        // Seek bar: handle both click-to-seek and drag-to-seek cleanly
        progressSlider.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!progressSlider.isEnabled()) return;
                isUserSeeking = true;
                jumpSliderToMouseX(e.getX());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!progressSlider.isEnabled()) return;
                jumpSliderToMouseX(e.getX());
                double targetSec = (progressSlider.getValue() / 1000.0) * currentTrackTotalSeconds;
                isUserSeeking = false;
                controller.seekTo(targetSec);
            }

            private void jumpSliderToMouseX(int mouseX) {
                int width = Math.max(1, progressSlider.getWidth());
                double ratio = Math.max(0.0, Math.min(1.0, mouseX / (double) width));
                progressSlider.setValue((int) Math.round(ratio * 1000.0));
                elapsedLabel.setText(Track.formatSeconds(ratio * currentTrackTotalSeconds));
            }
        });

        progressSlider.addChangeListener(e -> {
            if (isUserSeeking && progressSlider.getValueIsAdjusting()) {
                double previewSec = (progressSlider.getValue() / 1000.0) * currentTrackTotalSeconds;
                elapsedLabel.setText(Track.formatSeconds(previewSec));
            }
        });

        shuffleBtn.addActionListener(e -> controller.toggleShuffle());
        prevBtn.addActionListener(e -> controller.playPrevious());
        playPauseBtn.addActionListener(e -> controller.togglePlayPause());
        stopBtn.addActionListener(e -> controller.stop());
        nextBtn.addActionListener(e -> controller.playNext());
        repeatBtn.addActionListener(e -> controller.cycleRepeatMode());
        muteBtn.addActionListener(e -> controller.toggleMute());

        volumeSlider.addChangeListener(e -> {
            if (!updatingControlsProgrammatically) {
                controller.setVolumePercent(volumeSlider.getValue());
                if (!volumeSlider.getValueIsAdjusting()) {
                    controller.savePersistedState();
                }
            }
        });
    }

    private void initKeyboardShortcuts() {
        JComponent root = getRootPane();

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("control F"), "focusSearch");
        root.getActionMap().put("focusSearch", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                searchField.requestFocusInWindow();
                searchField.selectAll();
            }
        });

        root.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "playPauseSpace");
        root.getActionMap().put("playPauseSpace", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!(getFocusOwner() instanceof JTextField)) {
                    controller.togglePlayPause();
                }
            }
        });

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "seekForward");
        root.getActionMap().put("seekForward", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!(getFocusOwner() instanceof JTextField) && currentTrackTotalSeconds > 0) {
                    double cur = (progressSlider.getValue() / 1000.0) * currentTrackTotalSeconds;
                    controller.seekTo(Math.min(currentTrackTotalSeconds, cur + 5.0));
                }
            }
        });

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "seekBack");
        root.getActionMap().put("seekBack", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!(getFocusOwner() instanceof JTextField) && currentTrackTotalSeconds > 0) {
                    double cur = (progressSlider.getValue() / 1000.0) * currentTrackTotalSeconds;
                    controller.seekTo(Math.max(0.0, cur - 5.0));
                }
            }
        });

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("control UP"), "volumeUp");
        root.getActionMap().put("volumeUp", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                controller.setVolumePercent(controller.getVolumePercent() + 5);
                controller.savePersistedState();
            }
        });

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("control DOWN"), "volumeDown");
        root.getActionMap().put("volumeDown", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                controller.setVolumePercent(controller.getVolumePercent() - 5);
                controller.savePersistedState();
            }
        });

        trackTable.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "playRow");
        trackTable.getActionMap().put("playRow", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                playSelectedRow();
            }
        });

        trackTable.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "deleteRows");
        trackTable.getActionMap().put("deleteRows", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                removeSelectedTracks();
            }
        });
    }

    private void installFileDropTarget(Component component) {
        new DropTarget(component, new DropTargetAdapter() {
            @Override
            @SuppressWarnings("unchecked")
            public void drop(DropTargetDropEvent dtde) {
                try {
                    dtde.acceptDrop(DnDConstants.ACTION_COPY);
                    if (dtde.getTransferable().isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                        List<File> dropped = (List<File>) dtde.getTransferable()
                                .getTransferData(DataFlavor.javaFileListFlavor);
                        importFilesAsync(dropped);
                        dtde.dropComplete(true);
                    } else {
                        dtde.dropComplete(false);
                    }
                } catch (Exception ex) {
                    dtde.dropComplete(false);
                    showStatus("Drag-and-drop failed: " + ex.getMessage(), true);
                }
            }
        });
    }

    private void showTrackContextMenu(Component invoker, int x, int y) {
        List<Track> selected = getSelectedTracks();
        if (selected.isEmpty()) {
            return;
        }
        JPopupMenu menu = new JPopupMenu();

        JMenuItem playItem = new JMenuItem("Play");
        playItem.addActionListener(e -> controller.playTrackFromDisplayedList(selected.get(0)));
        menu.add(playItem);

        JMenu addToMenu = new JMenu("Add to Playlist");
        for (Playlist pl : controller.getPlaylists()) {
            JMenuItem plItem = new JMenuItem(pl.getName());
            plItem.addActionListener(e -> {
                int added = controller.addTracksToPlaylist(pl, selected);
                showStatus("Added " + added + " track(s) to '" + pl.getName() + "'.", false);
            });
            addToMenu.add(plItem);
        }
        menu.add(addToMenu);

        if (controller.getViewMode() == ViewMode.PLAYLIST && controller.getSearchQuery().isBlank()) {
            menu.addSeparator();
            JMenuItem upItem = new JMenuItem("Move Up");
            upItem.addActionListener(e -> moveSelectedTrack(-1));
            JMenuItem downItem = new JMenuItem("Move Down");
            downItem.addActionListener(e -> moveSelectedTrack(1));
            menu.add(upItem);
            menu.add(downItem);
        }

        menu.addSeparator();
        JMenuItem removeItem = new JMenuItem("Remove from " + controller.getCurrentViewTitle());
        removeItem.addActionListener(e -> removeSelectedTracks());
        menu.add(removeItem);

        JMenuItem infoItem = new JMenuItem("Track Properties...");
        infoItem.addActionListener(e -> showTrackDetailsDialog(selected.get(0)));
        menu.add(infoItem);

        menu.show(invoker, x, y);
    }

    private void showTrackDetailsDialog(Track track) {
        String info = String.format(
                "Title: %s%nArtist: %s%nAlbum: %s%nFormat: %s%nDuration: %s%nSize: %s%nPlay Count: %d%nFile: %s",
                track.getTitle(),
                track.getArtist(),
                track.getAlbum(),
                track.getFormat(),
                track.getFormattedDuration(),
                track.getFormattedFileSize(),
                track.getPlayCount(),
                track.getFilePath()
        );
        JOptionPane.showMessageDialog(this, info, "Track Properties", JOptionPane.INFORMATION_MESSAGE);
    }

    private void playSelectedRow() {
        int row = trackTable.getSelectedRow();
        if (row >= 0) {
            Track track = tableModel.getTrackAt(row);
            if (track != null) {
                controller.playTrackFromDisplayedList(track);
            }
        }
    }

    private List<Track> getSelectedTracks() {
        int[] rows = trackTable.getSelectedRows();
        List<Track> selected = new ArrayList<>();
        for (int row : rows) {
            Track t = tableModel.getTrackAt(row);
            if (t != null) {
                selected.add(t);
            }
        }
        return selected;
    }

    private void promptAddSelectedToPlaylist() {
        List<Track> selected = getSelectedTracks();
        if (selected.isEmpty()) {
            showStatus("Select one or more tracks first.", true);
            return;
        }
        List<Playlist> playlists = controller.getPlaylists();
        if (playlists.isEmpty()) {
            promptCreatePlaylist();
            playlists = controller.getPlaylists();
        }
        if (playlists.isEmpty()) {
            return;
        }
        Playlist choice = (Playlist) JOptionPane.showInputDialog(
                this,
                "Add " + selected.size() + " selected track(s) to playlist:",
                "Add to Playlist",
                JOptionPane.PLAIN_MESSAGE,
                null,
                playlists.toArray(),
                playlists.get(0)
        );
        if (choice != null) {
            int added = controller.addTracksToPlaylist(choice, selected);
            showStatus("Added " + added + " track(s) to '" + choice.getName() + "'.", false);
        }
    }

    private void moveSelectedTrack(int delta) {
        int row = trackTable.getSelectedRow();
        if (row < 0) return;
        int target = row + delta;
        if (controller.moveTrackInActivePlaylist(row, target)) {
            trackTable.setRowSelectionInterval(target, target);
        }
    }

    private void removeSelectedTracks() {
        List<Track> selected = getSelectedTracks();
        if (selected.isEmpty()) {
            showStatus("Select tracks to remove.", true);
            return;
        }
        controller.removeTracksFromCurrentView(selected);
        showStatus("Removed " + selected.size() + " track(s) from " + controller.getCurrentViewTitle() + ".", false);
    }

    private void confirmAndClearView() {
        if (controller.getUnfilteredCountInCurrentView() == 0) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Clear all tracks from '" + controller.getCurrentViewTitle() + "'?",
                "Confirm Clear",
                JOptionPane.YES_NO_OPTION
        );
        if (choice == JOptionPane.YES_OPTION) {
            controller.clearCurrentView();
            showStatus("Cleared " + controller.getCurrentViewTitle() + ".", false);
        }
    }

    private void chooseAndImportFiles() {
        JFileChooser chooser = new JFileChooser(lastVisitedDirectory);
        chooser.setDialogTitle("Open Music Files");
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileFilter(new FileNameExtensionFilter("Audio Files (MP3, WAV, AIFF, AU)", "mp3", "wav", "aiff", "aif", "au"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File[] files = chooser.getSelectedFiles();
            if (files != null && files.length > 0) {
                lastVisitedDirectory = files[0].getParentFile();
                importFilesAsync(List.of(files));
            }
        }
    }

    private void chooseAndImportFolder() {
        JFileChooser chooser = new JFileChooser(lastVisitedDirectory);
        chooser.setDialogTitle("Select Music Folder");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File folder = chooser.getSelectedFile();
            if (folder != null) {
                lastVisitedDirectory = folder;
                importFilesAsync(List.of(folder));
            }
        }
    }

    private void importFilesAsync(List<File> files) {
        showStatus("Scanning audio files...", false);
        new SwingWorker<ImportResult, Void>() {
            @Override
            protected ImportResult doInBackground() {
                return controller.importFiles(files);
            }

            @Override
            protected void done() {
                try {
                    ImportResult result = get();
                    if (result.totalLoaded() == 0 && result.errors().isEmpty()) {
                        showStatus("No supported audio files (MP3, WAV, AIFF, AU) were found.", true);
                    } else if (!result.errors().isEmpty()) {
                        showStatus("Loaded " + result.totalLoaded() + " track(s) with "
                                + result.errors().size() + " error(s): " + result.errors().get(0), true);
                    } else {
                        showStatus("Loaded " + result.totalLoaded() + " track(s) ("
                                + result.newInLibrary() + " new in library).", false);
                    }
                } catch (Exception e) {
                    showStatus("Import failed: " + e.getMessage(), true);
                }
            }
        }.execute();
    }

    private void loadDemoPack() {
        showStatus("Generating sample audio pack...", false);
        new SwingWorker<ImportResult, Void>() {
            @Override
            protected ImportResult doInBackground() throws Exception {
                return controller.loadDemoTracks();
            }

            @Override
            protected void done() {
                try {
                    ImportResult result = get();
                    showStatus("Loaded " + result.totalLoaded() + " demo tracks into your library.", false);
                } catch (Exception e) {
                    showStatus("Could not generate demo tracks: " + e.getMessage(), true);
                }
            }
        }.execute();
    }

    private void importM3UPlaylist() {
        JFileChooser chooser = new JFileChooser(lastVisitedDirectory);
        chooser.setDialogTitle("Import M3U Playlist");
        chooser.setFileFilter(new FileNameExtensionFilter("M3U Playlist (*.m3u, *.m3u8)", "m3u", "m3u8"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                int count = controller.importM3U(chooser.getSelectedFile());
                if (count == 0) {
                    showStatus("No valid audio tracks found in the selected M3U file.", true);
                } else {
                    showStatus("Imported M3U playlist with " + count + " track(s).", false);
                }
            } catch (PlaylistStorageException e) {
                JOptionPane.showMessageDialog(this, e.getMessage(), "Import Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void exportM3UPlaylist() {
        JFileChooser chooser = new JFileChooser(lastVisitedDirectory);
        chooser.setDialogTitle("Export M3U Playlist");
        chooser.setSelectedFile(new File(controller.getCurrentViewTitle().replaceAll("[^a-zA-Z0-9_-]", "_") + ".m3u"));
        chooser.setFileFilter(new FileNameExtensionFilter("M3U Playlist (*.m3u)", "m3u"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File target = chooser.getSelectedFile();
            if (!target.getName().toLowerCase().endsWith(".m3u")) {
                target = new File(target.getParentFile(), target.getName() + ".m3u");
            }
            try {
                controller.exportActivePlaylistToM3U(target);
                showStatus("Exported playlist to " + target.getName(), false);
            } catch (PlaylistStorageException e) {
                JOptionPane.showMessageDialog(this, e.getMessage(), "Export Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void promptCreatePlaylist() {
        String name = JOptionPane.showInputDialog(this, "Enter playlist name:", "New Playlist", JOptionPane.PLAIN_MESSAGE);
        if (name == null) return;
        try {
            Playlist created = controller.createPlaylist(name);
            controller.selectPlaylist(created);
            showStatus("Created playlist '" + created.getName() + "'.", false);
        } catch (PlaylistStorageException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Playlist Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void promptRenamePlaylist() {
        Playlist target = controller.getViewMode() == ViewMode.PLAYLIST
                ? controller.getActivePlaylist()
                : playlistList.getSelectedValue();
        if (target == null) {
            showStatus("Select a playlist first to rename.", true);
            return;
        }
        String name = (String) JOptionPane.showInputDialog(
                this,
                "Rename playlist:",
                "Rename Playlist",
                JOptionPane.PLAIN_MESSAGE,
                null,
                null,
                target.getName()
        );
        if (name == null) return;
        try {
            controller.renamePlaylist(target, name);
            showStatus("Renamed playlist to '" + target.getName() + "'.", false);
        } catch (PlaylistStorageException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Playlist Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void promptDeletePlaylist() {
        Playlist target = controller.getViewMode() == ViewMode.PLAYLIST
                ? controller.getActivePlaylist()
                : playlistList.getSelectedValue();
        if (target == null) {
            showStatus("Select a playlist first to delete.", true);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Delete playlist '" + target.getName() + "'? (Audio files on disk will not be deleted.)",
                "Delete Playlist",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm == JOptionPane.YES_OPTION) {
            controller.deletePlaylist(target);
            showStatus("Deleted playlist '" + target.getName() + "'.", false);
        }
    }

    private void toggleTheme() {
        boolean nextDark = !controller.isDarkTheme();
        controller.setDarkTheme(nextDark);
        applyTheme(nextDark, true);
    }

    private void applyTheme(boolean dark, boolean updateTree) {
        try {
            UIManager.setLookAndFeel(dark ? new FlatDarkLaf() : new FlatLightLaf());
            UIManager.put("Button.arc", 12);
            UIManager.put("Component.arc", 12);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("Component.focusColor", BrandAssets.ACCENT_SECONDARY);
            UIManager.put("Component.focusedBorderColor", BrandAssets.ACCENT_SECONDARY);
            UIManager.put("Table.selectionBackground", dark ? new Color(66, 61, 96) : new Color(224, 218, 248));
            UIManager.put("Table.selectionForeground", dark ? new Color(242, 239, 252) : new Color(45, 40, 68));
            UIManager.put("List.selectionBackground", dark ? new Color(66, 61, 96) : new Color(220, 239, 235));
            UIManager.put("List.selectionForeground", dark ? new Color(242, 239, 252) : new Color(42, 46, 66));
            if (updateTree) {
                SwingUtilities.updateComponentTreeUI(this);
            }
        } catch (Exception ignored) {
        }

        Color baseBg = dark ? new Color(36, 34, 51) : new Color(249, 246, 252);
        Color chromeBg = dark ? new Color(44, 41, 62) : new Color(241, 236, 249);
        Color tableBg = dark ? new Color(40, 38, 57) : new Color(253, 251, 255);
        Color metaFg = dark ? new Color(158, 224, 214) : new Color(82, 158, 148);
        Color mutedFg = dark ? new Color(172, 165, 198) : new Color(118, 110, 145);

        if (rootPanel != null) rootPanel.setBackground(baseBg);
        if (headerPanel != null) headerPanel.setBackground(chromeBg);
        if (sidebarPanel != null) sidebarPanel.setBackground(chromeBg);
        if (centerPanel != null) centerPanel.setBackground(baseBg);
        if (nowPlayingPanel != null) nowPlayingPanel.setBackground(chromeBg);
        if (bottomDock != null) bottomDock.setBackground(chromeBg);

        trackTable.setBackground(tableBg);
        trackTable.setGridColor(dark ? new Color(60, 56, 84) : new Color(232, 226, 244));
        playlistList.setBackground(tableBg);
        recentMiniList.setBackground(tableBg);
        nowMetaLabel.setForeground(metaFg);
        nowAlbumLabel.setForeground(mutedFg);
        viewStatsLabel.setForeground(mutedFg);
        playPauseBtn.setBackground(dark ? new Color(102, 182, 170) : new Color(110, 196, 184));

        visualizerPanel.setDarkTheme(dark);
        themeToggleBtn.setText(dark ? "Pastel Light" : "Pastel Dusk");
        updateSidebarNavHighlight();
        refreshControlIcons();
    }

    private void updateSidebarNavHighlight() {
        boolean dark = controller.isDarkTheme();
        Color activeBg = dark ? new Color(66, 61, 96) : new Color(224, 218, 248);
        Color inactiveBg = UIManager.getColor("Button.background");
        ViewMode mode = controller.getViewMode();
        allTracksBtn.setBackground(mode == ViewMode.ALL_TRACKS ? activeBg : inactiveBg);
        recentTracksBtn.setBackground(mode == ViewMode.RECENTLY_PLAYED ? activeBg : inactiveBg);
    }

    private void refreshControlIcons() {
        Color iconColor = UIManager.getColor("Label.foreground");
        if (iconColor == null) {
            iconColor = Color.WHITE;
        }
        prevBtn.setIcon(BrandAssets.previousIcon(18, iconColor));
        stopBtn.setIcon(BrandAssets.stopIcon(16, iconColor));
        nextBtn.setIcon(BrandAssets.nextIcon(18, iconColor));
        updatePlayPauseIcon(controller.getPlaybackState());
        updateModeButtons(controller.isShuffleEnabled(), controller.getRepeatMode(),
                controller.getVolumePercent(), controller.isMuted());
    }

    private void updatePlayPauseIcon(PlaybackState state) {
        Color fg = Color.WHITE;
        playPauseBtn.setIcon(state == PlaybackState.PLAYING
                ? BrandAssets.pauseIcon(20, fg)
                : BrandAssets.playIcon(20, fg));
    }

    private void updateModeButtons(boolean shuffle, RepeatMode repeat, int volume, boolean muted) {
        Color normal = UIManager.getColor("Label.foreground");
        if (normal == null) normal = Color.LIGHT_GRAY;

        shuffleBtn.setSelected(shuffle);
        shuffleBtn.setIcon(BrandAssets.shuffleIcon(18, shuffle ? BrandAssets.ACCENT_PRIMARY : normal));
        shuffleBtn.setToolTipText(shuffle ? "Shuffle: On" : "Shuffle: Off");

        Color repeatColor = repeat == RepeatMode.OFF ? normal : BrandAssets.ACCENT_PRIMARY;
        repeatBtn.setIcon(BrandAssets.repeatIcon(18, repeatColor, repeat));
        repeatBtn.setToolTipText(repeat.getLabel());

        muteBtn.setIcon(BrandAssets.volumeIcon(18, muted ? new Color(239, 68, 68) : normal, muted, volume));
        volumeValueLabel.setText(muted ? "Mute" : volume + "%");

        updatingControlsProgrammatically = true;
        volumeSlider.setValue(volume);
        updatingControlsProgrammatically = false;
    }

    private void exitApplication() {
        controller.stop();
        controller.savePersistedState();
        dispose();
        System.exit(0);
    }

    @Override
    public void onLibraryUpdated() {
        List<Track> displayed = controller.getDisplayedTracks();
        tableModel.setTracks(displayed, controller.getCurrentTrack());

        viewTitleLabel.setText(controller.getCurrentViewTitle());
        double totalDur = 0.0;
        for (Track t : displayed) {
            totalDur += t.getDurationSeconds();
        }
        String filterNote = controller.getSearchQuery().isBlank() ? "" : " (filtered)";
        viewStatsLabel.setText(displayed.size() + " track(s)" + filterNote + "  •  Total " + Track.formatSeconds(totalDur));

        allTracksBtn.setText("All Music (" + controller.getLibraryTracks().size() + ")");
        recentTracksBtn.setText("Recently Played (" + controller.getRecentlyPlayed().size() + ")");

        boolean isPlaylistView = controller.getViewMode() == ViewMode.PLAYLIST
                && controller.getSearchQuery().isBlank();
        moveUpBtn.setEnabled(isPlaylistView);
        moveDownBtn.setEnabled(isPlaylistView);

        // Update sidebar playlists list
        updatingControlsProgrammatically = true;
        playlistListModel.clear();
        for (Playlist p : controller.getPlaylists()) {
            playlistListModel.addElement(p);
        }
        if (controller.getViewMode() == ViewMode.PLAYLIST && controller.getActivePlaylist() != null) {
            playlistList.setSelectedValue(controller.getActivePlaylist(), true);
        } else {
            playlistList.clearSelection();
        }
        updatingControlsProgrammatically = false;

        // Update mini recently played list
        recentMiniModel.clear();
        for (Track t : controller.getRecentlyPlayed()) {
            recentMiniModel.addElement(t);
        }
        updateSidebarNavHighlight();
    }

    @Override
    public void onPlaybackStateChanged(PlaybackState state, Track currentTrack, byte[] albumArt) {
        visualizerPanel.setPlaybackState(state);
        visualizerPanel.setAlbumArt(albumArt);
        tableModel.setActiveTrack(currentTrack);
        updatePlayPauseIcon(state);

        if (currentTrack == null) {
            nowTitleLabel.setText("Nothing Playing");
            nowArtistLabel.setText("Select a track or load Demo Pack");
            nowAlbumLabel.setText(" ");
            nowMetaLabel.setText(" ");
            progressSlider.setEnabled(false);
            currentTrackTotalSeconds = 0.0;
        } else {
            nowTitleLabel.setText(currentTrack.getTitle());
            nowArtistLabel.setText(currentTrack.getArtist());
            nowAlbumLabel.setText(currentTrack.getAlbum());
            nowMetaLabel.setText(currentTrack.getFormat() + "  •  "
                    + currentTrack.getFormattedDuration() + "  •  "
                    + currentTrack.getFormattedFileSize());
            currentTrackTotalSeconds = currentTrack.getDurationSeconds();
            totalLabel.setText(Track.formatSeconds(currentTrackTotalSeconds));
            progressSlider.setEnabled(currentTrackTotalSeconds > 0);
        }
    }

    @Override
    public void onPlaybackProgress(double currentSeconds, double totalSeconds, float[] bands) {
        visualizerPanel.updateSpectrum(bands);
        if (totalSeconds > 0) {
            currentTrackTotalSeconds = totalSeconds;
            totalLabel.setText(Track.formatSeconds(totalSeconds));
            progressSlider.setEnabled(true);
        }
        if (!isUserSeeking) {
            elapsedLabel.setText(Track.formatSeconds(currentSeconds));
            if (currentTrackTotalSeconds > 0) {
                int val = (int) Math.round((currentSeconds / currentTrackTotalSeconds) * 1000.0);
                progressSlider.setValue(Math.max(0, Math.min(1000, val)));
            } else {
                progressSlider.setValue(0);
            }
        }
    }

    @Override
    public void onModeChanged(boolean shuffleEnabled, RepeatMode repeatMode, int volumePercent, boolean muted) {
        updateModeButtons(shuffleEnabled, repeatMode, volumePercent, muted);
    }

    @Override
    public void onStatusMessage(String message, boolean isError) {
        showStatus(message, isError);
    }

    private void showStatus(String message, boolean isError) {
        statusLabel.setText(message);
        if (isError) {
            statusLabel.setForeground(controller.isDarkTheme()
                    ? new Color(244, 152, 160)
                    : new Color(204, 88, 102));
        } else {
            Color fg = UIManager.getColor("Label.foreground");
            statusLabel.setForeground(fg != null ? fg : Color.DARK_GRAY);
        }
    }
}
