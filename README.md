# BadBlocks

<img src="fabric/src/main/resources/assets/badblocks/icon.png" width="128" align="right" alt="An angry stone block">

A Fabric survival mod where the block gets a say. Finish mining a block and it can stop the break, ask what you are building, remember an insult or come after you on foot. Negotiate in normal chat or use optional local speech recognition.

**Minecraft Java 26.4.1 · Fabric Loader 0.20.1+ · Fabric API · Java 25**

**[Open the BadBlocks Wiki](docs/wiki/README.md)** · [Player guide](docs/wiki/Conversations.md) · [Server settings](docs/wiki/Configuration.md) · [Troubleshooting](docs/wiki/Help.md)

## Installation

1. Back up your world. Install Fabric Loader for Minecraft 26.4.1.
2. Place the BadBlocks Fabric JAR and a compatible Fabric API in `mods/` on the server and every client. The development build uses Fabric API 0.170.0+26.4.1.
3. Optionally install Simple Voice Chat on both sides. Text chat works without it.
4. Start a world once to create the configuration files. Local rules work immediately. Enable a chat provider for improvised conversations.

This repository currently ships Fabric. There is no Forge or Bukkit build.

### Dedicated Linux servers

Use the same BadBlocks JAR on every platform. Install it with Fabric API in the server's own `mods/` directory. From the directory containing the Fabric launcher, start the server as the account that owns its world files. Adjust the launcher filename and memory budget as needed.

```sh
java -version
java -Xmx4G -jar fabric-server-launch.jar nogui
```

Review the Minecraft EULA on first launch. The server requires acceptance before it can create a world. Keep the working directory consistent across restarts. Allow the server account to write `config/` and the world's `data/` directory. Persist both configuration and world files on container hosts. Look for `BadBlocks ready` after world startup.

The server needs no microphone, sound device, Whisper runtime, speech model or desktop session. If using a provider, configure it on the server and make its token available to the service account. A system service does not automatically inherit variables from an interactive shell.

## Playing

- In survival, finish a normal mining attempt. The block stays in place and the outline marks your conversation partner. Creative bypasses negotiations.
- Reply in regular chat within six blocks by default. Nearby players within 30 blocks see both sides. Type `!` to return to public chat. Outside a session, ordinary messages go to normal chat.
- Orbiting sparks mean the block is waiting for a response. After permission, mine again with a suitable tool within 30 seconds. Leaving range can revoke permission.
- A block type has a shared temperament. Individual blocks vary in manner and motivation. Some appreciate kindness, some expect a trade, and a minority respond to sustained pressure. A grudge can take several sincere exchanges to repair. Lower anger alone never grants permission.
- At 41 anger, blocks can spit. At 81, eligible blocks can become living mobs. Bring the proper mining tool. Unsuitable attacks deal one damage. Defeating the original mob rolls block loot. Nearby allies can join against players with very poor reputations.

### Bedrock

Tap bedrock to start talking. It stays calm and never swears. Share personal thoughts and respond to its ideas. With AI, two distinct meaningful insights can be enough when the block agrees. Offline mode uses three distinct substantive replies. Once permitted, **hold attack with a diamond or netherite hoe**. Mining uses obsidian hardness and the hoe's tier speed. At normal speed this takes about 9.4 or 8.35 seconds respectively. Each successful break drops one bedrock under normal drop rules. The first unlocks a challenge in the Husbandry tab.

Server owners can disable the interaction by adding `minecraft:bedrock` to `excludedBlocks`. Allowing bedrock removal can open paths into the void or through dimension boundaries.

## AI and moderation

In a private single-player world open **Options → BadBlocks → AI**. Cycle between offline, OpenAI-compatible API and Claude Code. Enter the API base URL including the provider's version prefix, model ID and token for a custom provider. Select **Save** to apply changes. A blank token field keeps the existing token. An explicit token overrides environment lookup and is stored in the local file. The AI page is disabled in multiplayer, including worlds shared over LAN.

On a dedicated server edit `config/badblocks.json` and run `/badblocks reload`. Merge these fields into the generated file. Replace the example address and model, and set `BADBLOCKS_API_TOKEN` in the server process environment.

```json
{
  "nsfw": false,
  "ai": {
    "enabled": true,
    "claudeCode": false,
    "apiUrl": "https://example.org/v1",
    "model": "your-model-id",
    "tokenEnv": "BADBLOCKS_API_TOKEN",
    "timeoutSeconds": 20,
    "intervalSeconds": 3,
    "dailyLimit": 1000,
    "concurrency": 4
  }
}
```

The OpenAI adapter appends `/chat/completions` unless already present. The model must return structured JSON following the supplied system prompt. HTTPS is required by default. Use `allowHttp` only for a trusted local endpoint. Provider fees may apply. Rate limits are per player for the interval and per running server for the daily budget and concurrency.

Claude Code mode reads `env.ANTHROPIC_BASE_URL`, `env.ANTHROPIC_MODEL` and `env.ANTHROPIC_AUTH_TOKEN` from `~/.claude/settings.json` on the host. Create an empty `~/.claude/badblocks-opt-in` file to authorize this integration. The adapter uses HTTPS and the Messages API. Never commit tokens, local configuration or world saves.

| Setting | Scope | Effect |
| --- | --- | --- |
| NSFW | World host or server | Allows coarse personalities to swear. Enabled by default. |
| Censorship | Client | Masks recognized profanity and the custom banned list. |
| Streamer mode | Client | Masks only the banned list when full censorship is off. |
| Speech filtering | Client | Applies the active text filters to narration. |

Open **Options → BadBlocks → Censorship** to change the filters and save a comma-separated banned list. Filters cover mod messages, not unrelated chat. Dictionary matching can miss unusual spellings.

## Voice and accessibility

Under **Voice input**, enable recognition and select the game language, automatic detection or a specific language. The client downloads and verifies the engine and a multilingual model on first use. Tiny Q5 is approximately 32 MB and Base approximately 148 MB. Files are cached under `whisper/`. Use the microphone test, then speak through Simple Voice Chat during a dialogue. Whisper mode in Simple Voice Chat is ignored. For short phrases or strong accents, choose a specific language.

Recognition runs locally. Voice chat still transmits audio according to its own settings. The transcript is sent to the game server and shared like a typed reply. **Block narration** has its own enable switch, rate, volume, own-dialogue filter and preview.

| Client | Recognition | Narration |
| --- | --- | --- |
| Windows x64 | whisper.cpp CLI | Windows SAPI |
| Linux x64 and ARM64 with glibc | Whisper JNI | eSpeak NG or eSpeak |
| macOS Intel and Apple Silicon | Whisper JNI | System voice via `say` |

On Linux and macOS the optional client worker runs in a separate process using Minecraft's Java installation. The mod downloads [Whisper JNI 1.7.1](https://repo.maven.apache.org/maven2/io/github/givimad/whisper-jni/1.7.1/) and verifies its SHA-256 digest. If the system speaker is unavailable, the client tries Minecraft's narrator. Fallback voices may ignore rate adjustments.

Debian and Ubuntu **clients** need `libgomp1` for recognition and `espeak-ng` for adjustable speech. If the menu reports `libgomp.so.1`, install the missing package and toggle voice input off and back on. Dedicated servers need neither package.

The interface supports English, Russian, Ukrainian, German, French, Spanish, Polish, Brazilian Portuguese, Simplified Chinese and Japanese. AI replies use the speaker's game locale. Bystanders see the original reply.

## Server configuration and storage

| Field | Default | Purpose |
| --- | --- | --- |
| `enabled`, `visuals`, `narrator`, `persist` | true | Gameplay, effects, narration tags and world persistence |
| `excludedBlocks` | [] | Exact IDs or trailing wildcards such as `minecraft:oak_*` |
| `excludedWorlds` | [] | Dimension IDs such as `minecraft:the_nether` |
| `permissionSeconds`, `conversationSeconds` | 30, 60 | Mining window and chat inactivity timeout |
| `maxDistance`, `maxActiveBlocks` | 6, 256 | Dialogue range and active encounter limit |
| `maxHistory` | 14 | Recent lines per relationship, 0–20. Existing files retain their value. |
| `angerDecaySeconds`, `angerDecayAmount` | 5, 2 | Anger recovery while idle |
| `spitCooldownTicks`, `spitDamage`, `attackDamage` | 55, 1, 3 | Combat tuning |
| `voices` | Built-in profiles | Map block IDs to `trait` for AI and `hello` and `hint` for offline dialogue |

A consensual harvest earns +1 reputation. Defeating a living block costs 2. Within the same dimension, each event contributes once. The same type within 16 blocks receives a 3× weight, the same type within 100 receives 1.5×, and other encounters receive 0.5×. Trusted players can skip new negotiations for ordinary blocks.

World data lives in `<world>/data/`. The files `badblocks-v2.json`, `badblocks-reputation.json` and `badblocks-dialogues.json` hold anger, reputation and relationships. Up to 4,096 relationships are indexed by dimension, position, block ID and player UUID. A replacement of the same type at the same position inherits the memory. The last offense is stored separately from recent lines. Setting `persist` to false stops disk reads and writes for these records. It does not erase existing files.

**Privacy:** Tell players before enabling an external provider. Requests include dialogue history, recent offenses, reputation, held tool and environmental context. Local censorship changes what a client displays. It does not redact server storage or API requests. Client preferences live in `config/badblocks-client.json`.

## Commands

| Command | Use |
| --- | --- |
| `/bb <text>` or `/badblocks say <text>` | Explicit dialogue reply |
| `/badblocks status`, `/badblocks personality` | Inspect an active encounter |
| `/bbconfig`, `/bbstream` | Client settings and censorship |
| `/badblocks nsfw on`, `/badblocks nsfw off` | Operator profanity policy |
| `/badblocks reload` | Operator configuration reload |

## Troubleshooting

- **AI unavailable** — Check the host log for HTTP errors, the provider's model ID, credentials, response format and request limits. A failed request grants no permission. Retry or select offline mode.
- **No voice input** — Check Simple Voice Chat connectivity, Windows x64 support, model download and microphone activation. Test while connected to a world.
- **Words are still hidden** — Check both client filters and the server policy. Bedrock and polite personalities avoid profanity even with NSFW enabled.

## Build and test

Use JDK 25. On Windows run the following from the repository root.

```powershell
.\gradlew.bat clean build
.\gradlew.bat :fabric:runClient
.\gradlew.bat :fabric:runServer
```

On Linux and macOS use `./gradlew clean build`, `./gradlew :fabric:runClient` or `./gradlew :fabric:runServer`. The build runs common tests and produces the mod in `fabric/build/libs/`. The `common` project contains dialogue, provider and reputation logic. The `fabric` project handles game events, entities, rendering, settings and optional voice integration.

Developed by **RubyHorizonTeam**, **Shershnyaga_**, **GAZZETTE_** and **Leni_Iva**. [Source and issues](https://github.com/RubyHorizon/BadBlocks)
