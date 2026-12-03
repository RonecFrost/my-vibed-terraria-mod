# Subdivision Mining — 0.1.0-alpha

Standalone Minecraft Java 1.21.1 / NeoForge 21.1.268 / Java 21 prototype. No Ant Farm dependency.

Press B (rebindable) to cycle Standard, Precision, Smart. Hold the normal attack button.
- Standard: vanilla breaking; breaking a partial block returns its remaining fragments if the tool is correct.
- Precision: mine one of eight half-block cubes by aiming at it. Untouched blocks remain vanilla; partial masks have matching baked geometry and collision.
- Smart: excavate the nearest reachable tile of a two-tile-wide, four-tile-high horizontal tunnel, using server-side raycasts. Steep vertical aiming falls back to precision. No instant area destruction.
- Supports stone, cobblestone, dirt, deepslate, iron ore, coal ore, diamond ore. Other materials require Standard mode.
- Eight matching fragments combine in a crafting table into one ordinary equivalent (stone -> cobblestone, deepslate -> cobbled deepslate, ore -> raw iron/coal/diamond). No fortune or silk touch bonuses on fragments; each tile consumes normal tool wear.
- No fragment placement, mixed materials, player resizing, ramps, fluids or sideways gravity yet. No subdivision XP. No dedicated mining crack animation. Server-side validation is experimental; third-party claim compatibility not verified.

Build: Java 21, Gradle 8.12, Python 3. Run `gradle build`. Generated baked models omit internal tile faces. The GitHub Actions workflow uploads a JAR and publishes a prerelease only after a successful build.

## Test checklist
1. Fresh creative world: B to Precision; remove all eight tiles from a stone block; check ray targeting and collision, including all faces.
2. Survival with stone pickaxe: mine iron ore in eight fragments; craft raw iron, smelt. Try an incorrect tool, verify no ore drops.
3. Mine some tiles and switch Standard: remaining fragment count must match. Save and reload.
4. Smart mode: hold attack at a wall, verify tunnel clearance and sequential mining. Turn, stop, resume, change tools; check tool wear.
5. Dedicated server: install mod on both ends, verify two players cannot duplicate fragments by hitting the same tile.
6. Use disposable test worlds. Gameplay not verified by compilation alone.
