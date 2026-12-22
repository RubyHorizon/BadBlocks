[Wiki home](README.md) · [Project](../../README.md)

# AI providers

Local dialogue is enabled by default. AI adds improvised speech and interprets the player's tone. The server checks mining permission and runs combat independently.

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

## Connection checklist

1. Confirm that the server process can read the selected environment variable. The default name is `BADBLOCKS_API_TOKEN`. An explicit token saved through the menu disables that lookup.
2. Start a new conversation in Survival. Wait for the sparks to clear before replying.
3. If the provider fails, check [troubleshooting](Help.md). Switch to offline mode to play without a provider.

## Request limits

| AI field | Default | Effect |
| --- | --- | --- |
| `timeoutSeconds` | 10 | Maximum wait per request, clamped to 2–45 seconds |
| `intervalSeconds` | 3 | Minimum interval per player, clamped to 1–300 seconds |
| `dailyLimit` | 1000 | Shared request count for the running provider instance |
| `concurrency` | 4 | Simultaneous requests, clamped to 1–16 |

The example above uses a longer timeout than the default. These limits are held in memory. Use provider billing controls for a spending cap.

**Privacy** · External requests can include chat history, transcripts, past insults, tools and world context. Tell players before enabling an external service. Local censorship does not filter outgoing requests.
