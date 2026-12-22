[Wiki home](README.md) · [Project](../../README.md)

# Commands and troubleshooting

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

## Common questions

**Why is the AI button grey?** It is available inside a private single-player world. A dedicated server uses its own [configuration](Configuration.md). Sharing the world over LAN also disables the button.

**Why did my reply go to everyone?** After an expired session or a successful negotiation, ordinary chat is public again. During a conversation, nearby players can still see the exchange. Use `/badblocks status` before replying if unsure.

**Why did the block refuse after calming down?** Anger and permission are separate. Check [conversations](Conversations.md) for ways to repair the relationship.

**Why can't I mine bedrock?** Check exclusions, protection, the permission window and the hoe tier. Hold attack for the full duration. See [Bedrock](Bedrock.md).

**How do I report a bug?** Include the mod version, Minecraft version, Fabric Loader and API versions, operating system, world type, reproduction steps and relevant log lines. Redact secrets and personal chat before posting to [GitHub Issues](https://github.com/RubyHorizon/BadBlocks/issues).
