# SignOff

Client-side Fabric performance mod for Minecraft 26.4. It removes client ticks and rendering work with no visible result.

## Features

- **Idle sign ticks** — Skips client ticks for signs and hanging signs.
- **Static decoration ticks** — Skips client ticks for item frames, glow item frames, paintings, and leash knots.
- **Idle container and bell ticks** — Skips client animation ticks for closed chests, ender chests, closed shulker boxes, and idle bells.
- **Distant visual block-entity ticks** — Skips client ticks for distant visual block entities such as chests, bells, campfires, conduits, spawners, and vaults past `visual-tick-distance`.
- **Idle armor stand ticks** — Skips client ticks for idle marker armor stands.
- **Ambient animation fast path** — Uses a lighter path in `ClientLevel.doAnimateTick` for block-state, air-block, and biome particle checks.
- **Sign text render distance** — Skips sign text rendering past `sign-text-distance`.
- **Block-entity draw distance** — Skips drawing decorative block entities such as chests, shulker boxes, bells, banners, and pots past `block-entity-draw-distance`.
- **Decoration entity draw distance** — Skips drawing armor stands, item frames, paintings, and leash knots past `decoration-entity-distance`.
- **Particle distance and per-tick cap** — Drops new particles past `particle-distance` and caps new particles at `max-particles-per-tick` per tick.
- **Hidden-object culling** — Skips drawing block entities and entities that solid blocks fully hide.
- **Name tag draw distance** — Hides name tags past `max-name-tag-distance`.

## Config

The first start creates `config/signoff.properties`. Changes load at startup. Boolean keys disable only on `false`; `0` disables a distance or limit check. Missing keys use their defaults.

| Key | Default | Effect |
| --- | --- | --- |
| `optimize-signs` | `true` | Skip client ticks for signs and hanging signs. |
| `optimize-static-decorations` | `true` | Skip client ticks for item frames, glow item frames, paintings, and leash knots. |
| `skip-idle-block-entities` | `true` | Skip idle client tick work for closed chests, ender chests, closed shulker boxes, and idle bells. |
| `visual-tick-distance` | `64` | Skip distant visual block-entity ticks past this distance from the player. |
| `sign-text-distance` | `64` | Stop sign text rendering past this distance from the camera. |
| `optimize-idle-armor-stands` | `true` | Skip client ticks for static marker armor stands. |
| `optimize-animate-tick` | `true` | Use the ambient animation fast path. |
| `block-entity-draw-distance` | `48` | Skip drawing decorative block entities past this distance from the camera. |
| `decoration-entity-distance` | `64` | Skip drawing decoration entities past this distance from the camera. |
| `particle-distance` | `24` | Drop new particles past this distance from the camera. |
| `max-particles-per-tick` | `256` | Cap new client particles per tick. |
| `max-name-tag-distance` | `48` | Stop drawing name tags past this distance from the camera. |
| `cull-hidden-objects` | `true` | Skip drawing block entities and entities hidden behind full solid blocks. |

## Install

Requires Minecraft 26.4, Fabric Loader 0.20.1 or newer, and Java 25. Put `signoff-1.0.0.jar` in the client `mods` folder.

*This mod used AI in its creation. See the [detailed README](https://github.com/Enti81/SignOff/blob/b1165669518688ccee39427494d56d308a2c5b75/README.md) for full details.*
