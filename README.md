# GROOV — Desktop Music Player

A local desktop music player built with **Java 21**, **Java Swing/AWT**, and the **Java Sound API** (`javax.sound.sampled`) with MP3 playback and ID3 tag support.

## Features
- **Open Music Files & Folders**: Supports `.mp3`, `.wav`, `.aiff`, `.aif`, and `.au` via file picker, folder scan, drag-and-drop, and built-in Demo Audio Pack generator.
- **Playlists & Persistence**: Create, rename, delete, and reorder playlists; import/export `.m3u` playlists; automatic persistence of library, playlists, recently played history, and settings via Java Serialization (`%APPDATA%\GROOVPlayer\library.ser`).
- **Playback Controls**: Play, Pause/Resume at exact position, Stop, Previous, Next, Seekable Progress Bar, and live 16-band Equalizer & Album Art / Animated Vinyl Visualizer.
- **Volume & Mute**: Real-time PCM volume scaling (`0–100%`) and Mute toggle.
- **Shuffle & Repeat**: Fisher-Yates shuffle queue with history stack for Previous, plus 3-state Repeat (`Off`, `Repeat All`, `Repeat One`).
- **Instant Search**: Real-time filtering by title, artist, album, format, or filename.
- **Recently Played**: Tracks played songs with play counts and timestamps across sessions.
- **Custom Logo & Themes**: Vector-rendered GROOV brand icon (`.ico` and multi-resolution window icons) with Pastel Light & Pastel Dusk theme toggle.

## Java Concepts Demonstrated
- **Object-Oriented Programming**: Modular `model`, `audio`, `storage`, `controller`, and `ui` packages.
- **Exception Handling**: Custom `AudioPlaybackException` and `PlaylistStorageException` with user-friendly error reporting.
- **Collections**: `ArrayList`, `LinkedList`, `ArrayDeque`, `Set`, and `Collections.shuffle`.
- **Multithreading**: Daemon audio streaming thread with lock/wait-notify pause synchronization, `SwingWorker` for non-blocking folder scans, and `SwingUtilities.invokeLater` for thread-safe UI updates.
- **File Handling & Serialization**: `ObjectOutputStream`/`ObjectInputStream` for application state and `BufferedReader`/`BufferedWriter` for `.m3u` playlist files.
- **Custom Graphics (AWT/Swing)**: `Graphics2D` anti-aliased custom icons, spinning vinyl disc, and live 16-band audio equalizer.

## Build & Run
```powershell
mvn test package
java -jar target\cadence-music-player-1.0.0.jar
```
