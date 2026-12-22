[Wiki home](README.md) · [Project](../../README.md)

# Server configuration and world data

The host creates `config/badblocks.json` when a world starts. Back it up, edit the relevant keys and run `/badblocks reload`. For connection settings see [AI providers](AI.md).

## Example exclusions

Merge these entries into the root object. This disables negotiations for bedrock, all IDs beginning with `minecraft:oak_` and the entire Nether.

```json
{
  "excludedBlocks": ["minecraft:bedrock", "minecraft:oak_*"],
  "excludedWorlds": ["minecraft:the_nether"]
}
```

## Settings reference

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

The current build uses a fixed 30-block dialogue radius even when `chatRadius` differs. Melee timing follows Minecraft mob behavior. The legacy `attackCooldownTicks` field should remain positive.

## Custom block profile

Add the following entry inside `voices`, replacing the ID with a registered block ID. Existing entries override built-in defaults.

```json
{
  "example:marble": {
    "trait": "A proud sculptor who respects careful work",
    "hello": "What are you carving?",
    "hint": "statue"
  }
}
```

Use a lowercase hint. Offline matching looks for it in the player's reply. Localized fallback lines can replace the greeting. Blocks without profiles still participate unless excluded.

## Backups

Stop the server before copying or restoring world files. Keep the three BadBlocks data files with the matching world backup. After a restore, check an existing relationship and verify the host log before reopening the server.
