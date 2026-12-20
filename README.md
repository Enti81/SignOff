# SignOff

SignOff is a strictly client-side Fabric performance mod for Minecraft 26.4. It removes client work that has no visible result.

The mod has no server entrypoint, no server mixins, and no server code. You do not need to install it on a server. Server logic stays vanilla.

## Features

### 1. Idle sign ticks

Vanilla gives every sign and hanging sign a block-entity ticker. On the client, that tick only checks whether an editor has walked too far away. It does not draw sign text and it does not handle the editor.

SignOff cancels client-side ticker registration for signs and hanging signs. The server still runs the normal sign tick, so sign editing and the editor timeout work as vanilla. In singleplayer, the integrated server keeps its normal ticker; only the client ticker is removed.

### 2. Static decoration ticks

Item frames, glow item frames, paintings, and leash knots are block-attached entities. Their tick method only runs maintenance code on the server. On the client it is empty.

SignOff skips that client tick. Entity movement interpolation still runs, and map data still comes from the server.

### 3. Idle container and bell ticks

Closed chests, ender chests, and fully closed shulker boxes keep a client-side ticker even when their lid is not moving. Idle bells also keep a client-side ticker.

SignOff cancels the lid animation work when a chest is fully closed, cancels the shulker box animation when it is closed and settled, and cancels the bell tick when it is not shaking or resonating.

### 4. Distant visual block entity ticks

These block entities have client-side visual tickers: chests, ender chests, shulker boxes, bells, enchanting tables, campfires, conduits, spawners, trial spawners, vaults, animated heads, and potent sulfur.

SignOff skips their client tick when they are farther than `visual-tick-distance` from your player. The default is 64 blocks. Ticks resume when you come closer. Campfire and conduit client ticks only spawn local particles or update the block animation. Beacons, end gateways, and jukeboxes are not included because their client ticks affect things that can be seen or heard from farther away.

### 5. Idle armor stand ticks

Marker armor stands with no gravity are often used to hold hologram text. When such a stand is stationary, has no vehicle, is not hurt, has no status effects, and is not in fire, water, lava, or powder snow, its client tick does no visible work.

SignOff skips the client tick for those stands. Normal entity work such as position interpolation and tick counts still runs. Other armor stands keep the normal tick. The guard also reads the block at the stand's position each tick, so water, lava, or powder snow there stops the skip.

### 6. Ambient animation fast path

`ClientLevel.animateTick` runs random samples around the player each tick. It checks blocks, fluids, and biome ambient particles.

SignOff makes four small changes to this path: it reuses the block state for the fluid check, skips the empty `animateTick` call for air blocks, skips the particle lookup and full-block collision check for biomes that have no ambient particles, and caches the per-biome ambient particle result. The visible result is unchanged.

### 7. Sign text render distance

`sign-text-distance` hides sign text past the set distance. The wood sign itself stays. The default is 64, which matches vanilla and does not change the look. Set it to 32 or 48 to save more work in sign-heavy areas, or set it to 0 to never hide text.

### 8. Block-entity draw distance

`block-entity-draw-distance` sets the farthest distance at which decorative block-entity visuals are drawn. The default is 48 blocks; vanilla draws most block entities up to 64 blocks. Set it to 0 to disable the limit.

This applies to chests (including trapped and copper chests), ender chests, shulker boxes, bells, enchanting tables, lecterns, campfires, conduits, spawners, trial spawners, vaults, skulls and heads, banners, decorated pots, brushable blocks, copper golem statues, and shelves.

Signs are not in this list because sign text has its own setting. Beacons, end gateways, structure blocks, pistons, and test instance blocks are also not limited, because their renderers can show things at long range or through blocks. Globally rendered block entities are never skipped.

This is a render-only skip. The blocks and block entities still exist, and server logic is unchanged. Many of these blocks are drawn by their block-entity renderer, so they are not visible past the distance.

### 9. Decoration entity draw distance

`decoration-entity-distance` skips drawing armor stands, item frames (including glow item frames), paintings, and leash knots when their center is farther than the set distance from the camera. The default is 64 blocks; set it to 0 to disable the limit.

Vanilla draws these entities up to a limit based on render distance and entity distance scaling. Other entities, such as players, mobs, and item entities, are not affected. This is render-only: the entity still exists, still ticks, and can still be hit.

### 10. Particle distance and per-tick limit

`particle-distance` (default 24 blocks) stops new particles from being created when their spawn point is farther than this distance from the camera. `max-particles-per-tick` (default 256) rejects new particles after this many particles have been added in one client tick, until the next tick.

Existing particles are not removed; they finish their normal life. Vanilla already drops many normal particles past 32 blocks. These settings add a camera distance limit and a hard per-tick cap in the client particle engine. Set either value to 0 to disable it.

### 11. Hidden-object culling

`cull-hidden-objects` (default `true`) skips drawing block entities and entities when solid blocks block every view of them.

- A check casts 15 rays from the camera to points on the object's box: the center, eight inset corners, and six face centers. An object is hidden only when every ray hits a block with `isSolidRender()`. Glass, water, leaves, fences, and other partial or clear blocks never hide an object.
- Objects closer than 4 blocks are never hidden.
- Block entities that are never hidden: beacon, end gateway, structure block, piston, test instance block, and globally rendered block entities.
- Entities that are never hidden: players, passengers, vehicles, invisible entities, entities with a custom name, glowing entities, leashed entities, and the camera entity.
- A visible result is kept while the camera position and target box do not move. A hidden result is rechecked after 400 ms. If the check budget is used up while the view is unchanged, the cached hidden result is kept.
- Check work is capped at about 8,000 checks per second and 40 ms of check time per second. If a chunk along a ray is not loaded, the check gives no result and the object stays drawn.
- If the camera or target box moves, old results are not reused as hidden. The object stays drawn until a new check finishes.

A hidden object still exists and can still be hit; only its drawing is skipped. When a wall is removed, the object is drawn again after its next check. That is fast in normal scenes and can take longer when thousands of objects are hidden at once. Set `cull-hidden-objects=false` to disable the check.

### 12. Name tag draw distance

`max-name-tag-distance` (default 48 blocks) stops name tags from being drawn when their entity is farther than this distance from the camera. The entity, its name, and its other visuals are unchanged. Sign text uses `sign-text-distance` instead. Set it to 0 to disable the limit.

## Client benchmarks

### Sign ticks

Test setup:

- Minecraft 26.4 client, Fabric Loader 0.20.1, Java 25.
- Singleplayer flat world with **57,600 oak signs** in 225 chunks.
- Render distance 12, player at the center, no movement.
- Each number is the average time of `Level.tickBlockEntities` over 200 client ticks.
- Both rows used the same mod build; the control row has `optimize-signs=false`.
- The client and server ran on the same machine.

| Mode | Client tickBlockEntities (200-tick windows) | Median |
| --- | --- | --- |
| SignOff disabled (`optimize-signs=false`) | 8.85, 7.47, 7.70, 8.63, 8.13 ms | 8.13 ms |
| SignOff enabled | 1.90, 0.88, 1.13, 1.07 us | 1.1 us |

The block-entity tick time fell by about **99.98%** in this test. One disabled run was an outlier (81.9 s) and is excluded. The other five windows were consistent. This is a synthetic worst case with a wall of 57,600 signs. A normal world with a few hundred signs will see a much smaller gain. The number is the block-entity tick portion, not total frame time. FPS depends on how much of the frame that portion takes.

The client benchmark used a temporary timing mixin. The final jar does not contain it.

### Idle armor stands and ambient animation

Test setup:

- Minecraft 26.4 client, Fabric Loader 0.20.1, Java 25.
- Singleplayer flat world at 20 ticks per second, player at the world spawn, no movement.
- World contents: 2,016 idle marker armor stands, 2,016 static block displays, and 16,128 interaction entities.
- Each number is the average time per client tick over 100-tick windows. Window 1 of each run is excluded as warm-up.
- A temporary timing mixin measured entity tick time by type and `ClientLevel.animateTick` time. The final jar does not contain it.

**Idle armor stands.** Two separate client runs with `optimize-idle-armor-stands=false` and `=true`:

| Mode | Armor stand tick time per client tick (median) |
| --- | --- |
| Off | 18.5 ms |
| On | 0.8 ms |

Idle armor stand tick time fell from 18.5 ms to 0.8 ms per client tick, about **96% less**, in this test. This is a synthetic case with 2,016 marker armor stands. A normal hologram setup with a few dozen stands will save much less total time.

**Ambient animation.** One client run with `optimize-animate-tick` switched off and on every 100 ticks (six off windows, seven on windows):

| Mode | `ClientLevel.animateTick` time per client tick (median) |
| --- | --- |
| Off | 0.211 ms |
| On | 0.180 ms |

Ambient animation time fell from 0.211 ms to 0.180 ms per client tick, about **15% less** (0.031 ms saved per tick), in this test. This is only the ambient animation sample time, not total frame time.

The empty interaction tick skip and the static display tick skip were also tested. Their time savings were below the test noise, and the static display skip was slightly slower. Both were left out of the mod. The static decoration, idle container and bell, distant visual, and sign text distance features have not been separate tick-time benchmarks.

### Frame time: hidden objects, draw distance, particles, and name tags

Test setup:

- Minecraft 26.4 client window, Fabric Loader 0.20.1, Java 25.
- Singleplayer flat world, render distance 12, simulation distance 12, entity distance scaling 1.0, VSync off, frame limit 260 FPS.
- Fixed camera at (0, -55, 0), facing +Z. No movement.
- Scene:
  - A 73 × 101 stone slab at y = -56.
  - 4,185 chests under the slab, out of view behind it.
  - 3,440 chests on two open wings from z = 20 to 62, at x = -34 to -15 and x = 15 to 34.
  - 577 campfires: 500 near the camera (x = -12 to 12, z = 5 to 24) and 77 farther away (x = -5 to 5, z = 25 to 31).
  - 189 armor stands under the slab, out of view.
  - 112 armor stands with visible "Hologram" name tags at x = -13 to 13, z = 46 to 60.
  - 350 plain armor stands at x = -24 to 24, z = 66 to 92.
- Each run has 15 seconds of warm-up, then 15 seconds of measurement.
- FPS is measured frames divided by measured seconds. Frame time is the time between the starts of two client ticks. Work time is `Minecraft.getFrameTimeNs()`: the render part of the frame through the swapchain blit, before final command submit, present, and frame limiter. It is not the full frame time.
- Both modes used the same build. **Baseline** has the 7 tick features on and the 6 new settings off (`0` or `false`). **Defaults** uses the new defaults: `48`, `64`, `24`, `256`, `48`, `true`.
- The runs alternated between baseline and defaults. A temporary test mixin opened the world, locked the camera, and recorded frame times. The final jar does not contain it.

Three baseline/default pairs:

| Pair | Mode | FPS | Frame avg (ms) | Frame p50 (ms) | Frame p95 (ms) | Work avg (ms) | Work p50 (ms) | Work p95 (ms) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | Baseline | 44.06 | 22.69 | 19.30 | 29.52 | 16.61 | 16.33 | 18.30 |
| 1 | Defaults | 76.47 | 13.08 | 10.83 | 20.25 | 8.86 | 8.80 | 9.71 |
| 2 | Baseline | 37.60 | 26.60 | 29.43 | 33.08 | 19.82 | 19.40 | 22.22 |
| 2 | Defaults | 75.69 | 13.21 | 10.63 | 21.29 | 8.86 | 8.60 | 10.97 |
| 3 | Baseline | 37.77 | 26.48 | 29.54 | 33.21 | 19.63 | 19.30 | 21.27 |
| 3 | Defaults | 78.50 | 12.74 | 10.39 | 20.26 | 8.55 | 8.40 | 9.64 |

Results across the three pairs:

- Average FPS: **39.8 baseline, 76.9 defaults** (about 1.9 times).
- Median FPS: **37.8 baseline, 76.5 defaults**.
- FPS changed by **+73%**, **+101%**, and **+108%** in the three pairs.
- Average work time fell from **18.7 ms to 8.8 ms** per frame (about 53% less).

Baseline frame rate changed between runs (37.6 to 44.1 FPS), so compare pairs, not single runs. Pair 1 had the fastest baseline and still showed a large gain.

Isolated modes (one run each, same scene and method):

| Mode | FPS | Frame avg (ms) | Work avg (ms) |
| --- | --- | --- | --- |
| Baseline (runs 2 and 3 range) | 37.60 to 37.77 | 26.48 to 26.60 | 19.63 to 19.82 |
| Hidden-object culling only | 51.11 | 19.57 | 13.87 |
| Draw distance, name tag limit, and particle limits (no hidden culling) | 53.44 | 18.71 | 13.47 |
| Particle limits only | 37.45 | 26.70 | 19.86 |
| All defaults (three runs) | 75.69 to 78.50 | 12.74 to 13.21 | 8.55 to 8.86 |

What the test shows:

- Hidden-object culling and the draw distance limits gave most of the gain in this scene. Each helped on its own, and together they helped more than either one alone.
- Particle limits alone showed no clear frame-rate change in this test (37.45 FPS, inside the baseline range). The test did not count how many particles were rejected, so no particle-count result is claimed.
- In a separate run with temporary skip counters (not in the final jar), hidden culling skipped all 4,185 hidden chests and all 189 hidden armor stands in every measured frame after warm-up.
- Screenshot comparison of the baseline and defaults runs showed that the farther name tags were no longer drawn.

This is a heavy synthetic scene built to show the features. Normal worlds have far fewer hidden or distant objects, so normal gains will be much smaller. There is no general FPS promise.

With the defaults, the look changes:

- Listed block-entity visuals are not drawn past 48 blocks.
- Decoration entities are not drawn past 64 blocks.
- New particles are not created past 24 blocks, and at most 256 new particles are added per tick.
- Name tags are not drawn past 48 blocks.
- Objects hidden behind full solid blocks are not drawn.

Set the matching distance or limit to `0`, or set `cull-hidden-objects=false`, to get the vanilla view back. The tick features do not change the look.

### What this means in normal play

The tick benchmark numbers are saved client-tick time. Normally, one client tick runs 20 times per second, so a saving of 0.2 ms per tick is about 4 ms per second. These estimates scale linearly from the benchmark counts.

- **Normal base** (about 100 signs, 20 idle marker stands, and ambient animation): the measured tick features save about 0.2 ms per client tick, or about 4 ms per second. That is about 0.4% of the CPU frame budget, and only if the CPU is the limit.
- **Many idle armor stands**: about 8.8 us saved per stand per tick. 100 stands save about 0.9 ms per tick (about 18 ms per second); 500 stands save about 4.4 ms per tick (about 88 ms per second).
- **Many signs**: about 0.14 us saved per sign per tick. 1,000 loaded signs save about 0.14 ms per tick (about 3 ms per second).
- **Ambient animation**: about 0.03 ms per tick, or about 0.6 ms per second.
- **Frame-time scene (hidden objects and distance limits)**: defaults raised average FPS from 39.8 to 76.9 and cut render work from 18.7 ms to 8.8 ms in this heavy synthetic scene. Expect much less in normal play. The gain needs objects that are hidden behind solid blocks or beyond the set distances.

A normal scene with few hidden or distant objects will not see the frame-time gain. A storage room full of hidden chests, a dense campfire area, or a hologram wall with many name tags will see more. If the graphics card is the limit, hidden-object culling can still save CPU drawing work, but FPS may not change.

## Config

The first start creates `config/signoff.properties`:

```properties
optimize-signs=true
optimize-static-decorations=true
skip-idle-block-entities=true
visual-tick-distance=64
sign-text-distance=64
optimize-idle-armor-stands=true
optimize-animate-tick=true
block-entity-draw-distance=48
decoration-entity-distance=64
particle-distance=24
max-particles-per-tick=256
max-name-tag-distance=48
cull-hidden-objects=true
```

- `optimize-signs`: skip client ticks for signs and hanging signs. Only `false` disables it.
- `optimize-static-decorations`: skip client ticks for item frames, glow item frames, paintings, and leash knots. Only `false` disables it.
- `skip-idle-block-entities`: skip client tick work for closed chests, closed shulker boxes, and idle bells. Only `false` disables it.
- `visual-tick-distance`: skip client ticks for the visual block entities listed above when they are farther than this many blocks. Set to `0` to disable the distance check.
- `sign-text-distance`: hide sign text farther than this many blocks. The default `64` matches vanilla. Set to `0` to never hide text.
- `optimize-idle-armor-stands`: skip client ticks for static marker armor stands. Only `false` disables it.
- `optimize-animate-tick`: use the faster path for client ambient animation samples. Only `false` disables it.
- `block-entity-draw-distance`: skip drawing the listed block-entity visuals farther than this many blocks. Default `48`. Set to `0` to disable the limit.
- `decoration-entity-distance`: skip drawing armor stands, item frames, paintings, and leash knots farther than this many blocks. Default `64`. Set to `0` to disable the limit.
- `particle-distance`: reject new particles whose spawn point is farther than this many blocks from the camera. Default `24`. Set to `0` to disable the distance check.
- `max-particles-per-tick`: reject new particles after this many new particles in one client tick. Default `256`. Set to `0` to disable the cap.
- `max-name-tag-distance`: do not draw name tags farther than this many blocks. Default `48`. Set to `0` to disable the limit.
- `cull-hidden-objects`: do not draw block entities and entities when every view ray is blocked by full solid blocks. Default `true`. Set to `false` to disable it.

If an older config has only some of the keys, the missing keys use their defaults. Extra keys are ignored.

## Safety

- Strictly client-side. No block, item, NBT, packet, or server logic changes.
- Client tick skips only remove work that does nothing on the client, is visual-only, or is outside the normal block-entity render distance.
- Sign editing and the editor timeout stay on the server and run as vanilla.
- Sign text distance changes only what you see when you lower it. The default keeps the vanilla look.
- The armor stand skip needs every check to pass: marker, no gravity, no vehicle, not dead, not on fire, not in water, lava, or powder snow, not freezing, not hurt recently, no status effects, and almost no movement. It also checks the block at the stand's position each tick.
- The ambient animation fast path keeps the normal calls and random order for non-air blocks and for biomes that have ambient particles.
- Draw distance skips only change drawing. Blocks, block entities, and entities still exist and can still be hit. Many block-entity visuals disappear completely past the distance because their renderer draws the whole object.
- Name tag distance only stops drawing the tag. The entity and its name are unchanged.
- Particle limits only reject new client particles. Existing particles finish normally. Server logic is unaffected.
- Hidden-object culling hides an object only after 15 rays from the camera to its box are all blocked by full solid-render blocks. Partial and clear blocks never hide anything. It never hides players, named entities, glowing entities, leashed entities, invisible entities, passengers, vehicles, or the camera entity. Beacons, end gateways, structure blocks, pistons, test instance blocks, and globally rendered block entities are excluded. Checks have a time cap, start after 4 blocks, fail open on unloaded chunks, and do not reuse hidden results after the camera or target box moves. A hidden result becomes eligible for a recheck after 400 ms, within the per-second check budget.
- No Fabric API dependency. Fabric Loader only.

## Install

1. Install Fabric Loader 0.20.1 or newer for Minecraft 26.4.
2. Put `signoff-1.0.0.jar` in the client `mods` folder.
3. Start the game.

Do not install it on a server. The mod is marked client-only and has no server features.

## Build

Use JDK 25:

```bash
./gradlew build
```

The mod jar is written to `build/libs/signoff-1.0.0.jar`.

Run the tests with:

```bash
./gradlew test
```

## Verified

- `./gradlew clean test build` passes. Unit tests cover the distance check and check that the mod metadata and mixin config are client-only.
- The final jar has 13 client mixins and no test or benchmark classes.
- Frame-time tests: 3 paired baseline/default runs and 3 isolated runs (hidden culling only, distance limits only, particle limits only) in a real Minecraft 26.4 client window completed with no mixin errors. A temporary test mixin opened the world, fixed the camera, and recorded frame times; it is not in the final jar.
- The final smoke test loaded the benchmark world with the final jar and 13 client mixins: SignOff was active, the player joined, 13 mixin target classes were exported, and the log had no mixin errors. The run created the default config with all 13 keys. The test script closed the client after the world loaded.
- Earlier client smoke tests loaded a large test world (2,016 idle marker armor stands, 2,016 block displays, 16,128 interactions, signs, a chest, a bell, a campfire, and a conduit) with SignOff active and no mixin or tick errors.
- A dedicated server starts with the mod jar present and does not load SignOff.
- A real player did not edit signs, open containers, or play the game during the tests. Widgets and HUD stay as they were.
- The tests did not remove walls while hidden objects were cached, move the camera around corners, or change config values while the game was running. Those paths were checked by code review only.
- The tests did not measure normal gameplay worlds. The frame-time numbers come from one heavy synthetic scene.

## License

MIT. See `LICENSE`.
