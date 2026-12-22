[Wiki home](README.md) · [Project](../../README.md)

# Voice, narration and filters

Open **Options → BadBlocks** or run `/bbconfig`. These settings live in `config/badblocks-client.json` on your own computer.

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

## Content controls

| Setting | Scope | Effect |
| --- | --- | --- |
| NSFW | World host or server | Allows coarse personalities to swear. Enabled by default. |
| Censorship | Client | Masks recognized profanity and the custom banned list. |
| Streamer mode | Client | Masks only the banned list when full censorship is off. |
| Speech filtering | Client | Applies the active text filters to narration. |

Open **Options → BadBlocks → Censorship** to change the filters and save a comma-separated banned list. Filters cover mod messages, not unrelated chat. Dictionary matching can miss unusual spellings.

Use `/bbstream` to open the filters directly. For banned words only, enable Streamer Mode and turn full censorship off. If narration should respect the same filters, enable speech filtering.

The host can change NSFW in the private-world AI menu or with [operator commands](Help.md). Bedrock always stays polite.
