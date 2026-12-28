# Vanilla Fight (Fabric, Minecraft 26.3)

## Build the .jar
Easiest, on GitHub: make a repository, upload everything in this folder (including the hidden `.github` folder),
open the Actions tab, wait for "build", and download `vanillafight-jar`.

On a PC: install JDK 25 and Gradle 9.6.0, then run `gradle build`. The jar is in `build/libs/`.

## Install
Install Fabric Loader for 26.3, then put Fabric API and this jar in your `mods` folder.
In multiplayer the server and every player need the mod.

## Controls (change them in Options > Controls)
| Key | Action |
|---|---|
| V | Switch Fight / Mining mode |
| Left click | 4-hit combo. Hold Space on the 4th hit: uppercut (on ground) or downslam (in air) |
| R | Rush Barrage (8s cooldown) |
| Z | Sky Launcher (10s) |
| X | Ground Slam (12s) |
| C | Comet Kick (9s) |
| G | Overdrive ultimate (60s) |
| Left Alt | Dash (1.5s) |
| H (hold) | Block hits from the front |
| N / B | Choose emote / play emote |

Emotes: Wave, Bow, Clap, Dance, Sit, T-Pose, Point, Flex. Walking cancels an emote.
Press F5 to see your own animations.
