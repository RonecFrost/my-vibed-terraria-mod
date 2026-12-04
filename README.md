# My Vibed Terraria Mod — 0.1.0-alpha

Clean standalone total-conversion prototype for Minecraft 26.1.2, NeoForge 26.1.2.128, Java 25. The previous Minecraft 1.21.1 subdivision code is preserved on archive/subdivision-mining; this mod is a new mod ID and is not an upgrade for old saves.

## Prototype
- Default Normal world preset is replaced with an upright strip; Terraria Strip is also listed explicitly. Make a **new world**.
- 8,400 east-west by 128 north-south, x -4192 through 4207, z -64 through 63. Buildable Y -1920 through 479 (2400 blocks). Dimension and barrier walls extend to Y 639, a 160-block buffer above construction. No vanilla world-border restriction. The exterior is empty beyond a continuous one-block barrier shell; no physical ceiling. Server-side player containment backs up the walls and prevents flying over them.
- Vanilla noise generator, biome source and surface materials remain. Extended depths use the vanilla noise router as-is, so deep terrain may be mostly solid and cave distribution is not Terraria-like yet. No custom blocks or Underworld generation yet. Nether/End remain available temporarily.
- Player height 2.97 blocks, approximately 1 block wide. Adjusted base reach, step height, movement, jump and safe fall distance in strip worlds. Vanilla mobs are not scaled in this build.
- B toggles smart mining. Hold attack to mine sequential ordinary blocks in a 2-wide, 3-high tunnel, using vanilla mining mechanics. Steep angles fall back to crosshair. Yellow selection outline; right-click retains ordinary targeting.
- Placement against barriers, placing outside the strip or at/above Y480, and breaking barrier blocks are blocked for ordinary player actions. Spectator and admin commands remain debug escape routes. World generation cross-chunk feature leakage, pistons, fluids, teleport edge cases and other non-player block changes need in-game verification.
- No subdivisions, fragments, hammers, custom textures, progression, or UI overhaul yet.

## Build
Java 25 + Gradle 9.2.1; gradle build. GitHub Actions publishes only successful builds. Strip geometry regression runs in check. CI compilation is not a world-loading test.

## Test in a disposable world
1. Create default Normal world. Confirm dimension bounds, normal terrain, spawning and height. Test chunk generation at depth before exploring far.
2. Check standing height, one-block stepping, movement, reach and a three-high tunnel.
3. B smart toggle, hold attack; verify vanilla crack animation, mining speed, drops, yellow target and right-click placement.
4. Teleport near north/south ends at surface and at depth; inspect barrier continuity and exterior. Attempt to place on barriers and above Y479; fly above build cap and try to cross. Test east/west ends too.
5. Reload world and test multiplayer with mod on server and client. Tall chunks may be costly; monitor memory and generation time.
