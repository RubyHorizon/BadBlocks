[Wiki home](README.md) · [Project](../../README.md)

# Reputation and combat

A peaceful harvest after permission earns **+1**. Defeating the original living block costs **2** reputation points. The message shows the event value. Other blocks weigh it according to distance and type.

| Who hears about it in the same dimension? | Weight |
| --- | --- |
| Same type within 16 blocks | ×3 |
| Same type beyond 16 and up to 100 blocks | ×1.5 |
| All other blocks | ×0.5 |

Only one weight applies per event. Defeating a living oak log contributes −6 to a nearby oak log, −3 to one 50 blocks away and −1 to a nearby stone. A different dimension is unaffected.

High trust can let you skip some new encounters. A bad reputation can make blocks hostile immediately. At very low trust a block can recruit up to six allies, depending on space and available neighbors.

## When the ore starts swinging

![A redstone ore mob with boxing gloves inside a mine](images/redstone.png)

| Anger | What to expect |
| --- | --- |
| 0–20 | Conversation |
| 21–40 | Angry particles when visuals are enabled |
| 41–80 | Spitting when the block has a clear shot |
| 81–100 | Eligible blocks can leave their position and attack |

Blocks with inventories or other block entity data stay in place. Living blocks use Minecraft combat AI. Use the correct mining tool for full damage. Unsuitable attacks deal one damage. Defeating the original mob rolls block loot at its death location. Summoned helpers do not duplicate that loot.

[Bedrock](Bedrock.md) stays at zero anger.
