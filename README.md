# MineGate Forge 26.3

Server-side Forge mod port of the supplied MineGate Paper plugin.

## Target
- Minecraft 26.3
- Minecraft Forge 66.1.13
- Java 25
- ForgeGradle 7.x

## Build
Use JDK 25 and Gradle 9.3.1:

```bash
gradle --no-daemon clean build
```

The output JAR is written to `build/libs/`.

A GitHub Actions workflow is included. Push the project to a GitHub repository and run **Actions → Build MineGate Forge → Run workflow**. The resulting JAR is uploaded as the `MineGate-Forge-26.3` artifact.

## Install
1. Install the exact Forge 26.3 / 66.1.13 server.
2. Copy the generated JAR into the server's `mods` directory.
3. Start the server once. MineGate creates `config/minegate/config.yml`.
4. Stop the server and set `telegram.token` and `telegram.chat-id`.
5. Start the server again.

This is a server-side mod: clients do not need to install MineGate.

Aternos does not normally allow uploading arbitrary custom mod JARs. The mod must be available in Aternos' supported mod catalogue to be used there; otherwise use a host that allows custom mod files.

## Telegram setup
1. Create a bot with [@BotFather](https://t.me/BotFather).
2. Add the bot to your Telegram group.
3. Put the bot token and numeric group chat ID in `config/minegate/config.yml`.
4. Make sure the bot can read group messages (privacy settings may need adjusting in BotFather).

## Ported functionality
- Telegram long polling; no public webhook required.
- Minecraft-to-Telegram and Telegram-to-Minecraft chat bridge.
- Read-only mode, per-player cooldown, message length limit.
- Join, quit, death, server start and server stop notifications.
- Telegram `/help` and configured custom commands.
- Telegram reply mapping and Minecraft hover text for known replies.
- Network operations on background threads; game actions are queued onto the server thread.
- Configured server commands, including online player listing.

## Validation status
The source port has been adapted to the Forge event model and includes a CI build workflow. It has **not yet been compiled or smoke-tested** against a live Forge 66.1.13 dedicated server in this environment. Treat it as a development build until the CI build succeeds and it has been tested on a disposable server.
