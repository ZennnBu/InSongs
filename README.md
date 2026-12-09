# InSongs

Premium Minecraft Fabric 26.2 MP3 player with a black, thin-white and shiny-gold interface.

## Features
- Scans `.minecraft/MusicPlayer/Music` for MP3 files.
- Open the in-game player with **O**.
- Play/pause, previous/next, volume and rescan controls.
- Synchronized bottom-center captions using timestamped LRC files.
- Optional LRCLIB lookup when a matching local LRC file is missing.
- Local lyrics go in `.minecraft/MusicPlayer/Lyrics` (same base filename as the MP3).

## Requirements
Minecraft 26.2, Fabric Loader 0.19.3+, Fabric API 0.161.1+26.2 and Java 25.

## Build
Run `gradle build`. The JAR is in `build/libs/`.
