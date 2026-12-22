[Wiki home](README.md) · [Project](../../README.md)

# Installation and hosting

Back up your world before installing this alpha. Bedrock mining can open holes into the void.

## Client and single-player

1. Set up Minecraft Java **26.4.1** with Java **25** and Fabric Loader **0.20.1 or later**.
2. Install Fabric API for this Minecraft version. The development build uses 0.170.0+26.4.1.
3. Put one BadBlocks Fabric JAR in the instance's `mods/` directory. Remove older copies from that directory.
4. Launch Fabric and open a Survival world. Look for **Options → BadBlocks**. No API key is needed for local play.

For [voice input](Voice.md), also install Simple Voice Chat. The project currently ships Fabric only.

## Dedicated server

Install matching mod versions on the server and each client. The server handles conversations, world changes and AI credentials. Clients handle microphones, narration and display filters.

On Linux, start in the server directory with the actual launcher filename and a suitable memory limit.

```sh
java -version
java -Xmx4G -jar fabric-server-launch.jar nogui
```

Review the Minecraft EULA before starting a world. Give the service account write access to the world and configuration directories. Persist both across container replacements. The server needs no audio packages or desktop.

After world startup, check for **BadBlocks ready** in the log. Edit [server settings](Configuration.md) and run `/badblocks reload` as an operator. For multiplayer voice, install and configure Simple Voice Chat on both sides.

## Build from source

From the repository root with JDK 25, run `./gradlew clean build` on Linux or macOS, or `.\gradlew.bat clean build` on Windows. The installable JAR is under `fabric/build/libs/`. Use the same wrapper with `:fabric:runClient` or `:fabric:runServer` for development.
