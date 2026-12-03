# Subdivision Mining — 0.1.3-alpha

Standalone Minecraft Java 1.21.1 / NeoForge 21.1.268 / Java 21 prototype. No Ant Farm dependency.

Press B (rebindable) to cycle Standard, Precision, Smart. Hold the normal attack button.
- Standard: vanilla breaking; breaking a partial block returns its remaining fragments if the tool is correct.
- Precision: mine one of eight half-block cubes by aiming at it. Untouched blocks remain vanilla; partial masks have matching baked geometry and collision.
- Smart: excavate the nearest reachable tile of a two-tile-wide, four-tile-high horizontal tunnel, using server-side raycasts. Steep vertical aiming falls back to precision. No instant area destruction.
- Supports stone, cobblestone, dirt, deepslate, iron ore, coal ore, diamond ore. Other materials require Standard mode.
- Stone now drops cobblestone fragments; legacy stone fragments still work. Eight matching fragments combine in a crafting table into one ordinary equivalent (stone -> cobblestone, deepslate -> cobbled deepslate, ore -> raw iron/coal/diamond). No fortune or silk touch bonuses on fragments; each tile consumes normal tool wear.
- No mixed materials, player resizing, ramps, fluids or sideways gravity yet. No subdivision XP. No dedicated mining crack animation. Server-side validation is experimental; third-party claim compatibility not verified.

Build: Java 21, Gradle 8.12, Python 3. Run `gradle build`. Generated baked models omit internal tile faces. The GitHub Actions workflow uploads a JAR and publishes a prerelease only after a successful build.

## Test checklist
1. Fresh creative world: B to Precision; remove all eight tiles from a stone block; check ray targeting and collision, including all faces.
2. Survival with stone pickaxe: mine iron ore in eight fragments; craft raw iron, smelt. Try an incorrect tool, verify no ore drops.
3. Mine some tiles and switch Standard: remaining fragment count must match. Save and reload.
4. Smart mode: hold attack at a wall, verify tunnel clearance and sequential mining. Turn, stop, resume, change tools; check tool wear.
5. Dedicated server: install mod on both ends, verify two players cannot duplicate fragments by hitting the same tile.
6. Use disposable test worlds. Gameplay not verified by compilation alone.

## 0.1.1 changes
- Yellow selection outline uses the same target selector as the server, including smart mode. A yellow preview also marks a valid empty cell when holding a fragment.
- Right-click an exposed internal face of a partial block with a matching fragment to refill that cell. As of 0.1.2, fragments can start new parent blocks in adjacent air; only exact matching materials can refill a partial block. Filling the eighth cell restores the corresponding vanilla block.
- Fragment item models are small textured 3D cubes (quarter of normal GUI area). Existing block and item IDs are preserved.
- Check that a fully restored block has its original state/material, mismatched fragments do not place, no placement intersects a player, and the smart highlight follows the next tile. Claim protection and gameplay remain unverified for this revision.

## 0.1.2 changes
- Mining input renews a short server-side lease; the server advances mining on player ticks. Releasing attack sends a stop request. Packet jitter no longer resets progress after a single missed input tick.
- Precision clips occupied half-cube geometry individually. Smart falls back to precision when its tunnel scan finds no reachable cell. The yellow preview is rendered independently of vanilla block outlines.
- Right-click with a fragment to start a subdivision in adjacent air, including on the outside of a different material. Empty cells inside a partial parent block accept only its exact material. No mixed-material parent blocks. Cobblestone never restores stone. Legacy stone fragments can still restore stone; regular stone mining still yields cobblestone.
- Client and server must both update. Test holding attack stationary and while moving, stop/restart, all six placement faces, smart highlight with and without a vanilla hit, and the stone/cobblestone mismatch.

## 0.1.3 changes
- Precision and smart mining now both use the vanilla original block destroy progress multiplied by eight, with fractional carry between consecutive pieces of the same parent. No fixed two-tick floor and no creative instant-break bypass in subdivision modes. Creative still does not consume durability or drop items. Standard mode stays vanilla.
- At most one tile per server tick; very fast tools may take eight ticks for all eight tiles even when vanilla can break a full block faster. No carry across changed targets, tools, modes, or interrupted sessions except normal continuation of the same parent.
- Regression checks run during Gradle check. Test in survival and creative using bare hands on dirt, different pickaxe tiers on stone, and compare against normal mining without changing other conditions. No changes to placement, materials, or highlights.
