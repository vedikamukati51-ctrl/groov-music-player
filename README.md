# GROOV — Desktop Music Player

A clean, syllabus-aligned local desktop music player built with **Java 21**, **Java Swing/AWT**, and the **Java Sound API** (`javax.sound.sampled`) with WAV and MP3 playback.

## Features (Topic 11 — Roll No. 296)
- **Open Music Files & Folders**: Add `.wav`, `.mp3`, `.aiff`, and `.au` files via file picker, folder scan, drag-and-drop, or the built-in **Demo Tracks** button.
- **Playlists**: Create, rename, and delete playlists, add/remove songs, and persist everything across restarts.
- **Playback Controls**: Play, Pause, Stop, Previous, Next, Seekable Progress Bar, and Volume Slider (`0–100%`).
- **Shuffle & Repeat**: Shuffle queue (`Collections.shuffle`) and 3-state Repeat (`Off`, `All`, `One`).
- **Search & Recently Played**: Live search filter and persistent Recently Played list.
- **Pastel Swing GUI & Custom Icon**: Built with standard Java Swing components in a soft pastel palette with a custom `Graphics2D` logo and `.ico` application icon.

## Technologies Used
- **Java 21** (OOP, Exception Handling, `ArrayList`, `Thread`, `File` I/O, `ObjectOutputStream`/`ObjectInputStream` Serialization)
- **Java Swing & AWT** (Pure Swing components with custom pastel styling, no external UI library)
- **Java Sound API (`javax.sound.sampled`)** + **MP3SPI** (WAV & MP3 audio playback)
- **Apache Maven** (Build & Executable JAR) + **JDK `jpackage`** (Windows `.exe`)

## Run
```powershell
mvn test package
java -jar target\groov-music-player-1.0.0.jar
```
