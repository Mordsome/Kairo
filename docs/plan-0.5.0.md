# Kairo 0.5.0: plan and checklist

Branch `update-0.5.0` of Mordsome/Kairo, cut from `main` (0.4.0). The prompt is the source of truth; this file is the
plan and the running checklist, so a new session can carry on.

## Part 0: nothing lost

- [ ] Commit the unreleased local work on the branch first: "Kairo 0.4.1" (text per surface, liquid glass, Pointer) and
      "Kairo 0.4.2" (click on release), from the local copies, keeping what GitHub changed at the 0.4.0 release
      (`build.yml`, `CHANGELOG.md`, the 0.4.0 notes). Includes the Kairo Addons session's test tours.

## Part 1: each jar only carries what it uses

What moves where (checked in 0.4.2: `voidJar` repacks `main`; 55 `Edition.isVoid()` in 24 files):

| Source set | Holds |
|---|---|
| `main` | Everything shared: menus, mods, HUD, cosmetics, the addon sockets, `AudioDecoder`, Kairo's own glass look |
| `void` | `Void*` renderers, `VoidSettings`, `VoidPresets`, `VoidVisualsPage`, `VoidPanorama`, `VoidLook`, Void's flat look, the `void_*` shaders and Void-only assets, `kairo-edition.txt` |
| `animations` | `HandAnimations`, `HeldGlow`, `HeldOutline`, `GlintTint`, the swing / inspect parts of `FirstPersonItemMixin` and `LivingEntitySwingMixin` |
| `combatEffects` | `HitFx`, `KineticNumbers`, kill effects, the edge flash, the hit sound packs |
| `music` | `NowPlayingHud`, `VisualizerHud`, `MediaHelper`, `kairo-media.ps1`, `MusicEmotes` and the two music emotes |

- Jars: `kairo-<v>.jar` = `main`. `kairo-void-<v>.jar` = `main` + `void` + `animations` + `combatEffects`.
  `kairo-addon-animations-<a>.jar`, `kairo-addon-combat-effects-<a>.jar`, `kairo-addon-music-<a>.jar` = the source set
  + its own `fabric.mod.json` and mixin config.
- **Parts, not sockets:** a new internal entrypoint `kairo:part` (a `KairoPart` interface in `main`, in an internal
  package, not part of the sockets). Kairo loads every `kairo:part` at start-up: built into the Void jar, or from a part
  addon jar. A part registers into small hooks in `main` (for example "draw the first-person hand", "a hit landed",
  "extra HUD elements", "extra emotes", "the edition's look"). Shared code never names a class from another set;
  the 55 `isVoid()` checks become an `EditionStyle` hook that `void` fills (Kairo's own style is the default).
- Settings stay where they are (`GameVisuals`, `HitSounds`, `VoidSettings`, HUD element ids), so choices survive a
  missing part. `Features.has()` = that part's code is loaded. Locked settings stay hidden while it's missing.
- **Part versions** (written into SPEC.md, "Kairo parts"): `2.<kairo minor>.<kairo patch>`, so Kairo 0.5.0's parts are
  2.5.0, 0.5.1's are 2.5.1, and every one is above the old 1.0.0. Each part jar says the exact Kairo version it was
  built with (`custom.kairo:part.kairo`). No hard Fabric dependency on that version (that would stop the game): a
  mixin config plugin applies the part's mixins only when Kairo's version and edition match, Kairo skips a part that
  doesn't match, and one toast says to update it in the Kairo Launcher.
- Old Animations 1.0.0 / Combat Effects 1.0.0 (unlock-only): `unlock()` is ignored, nothing appears without code
  behind it, one toast asks to update them.
- The one-time "moved to addons" pop-up also names Music, in both editions. Without the Music part nothing musical
  appears anywhere (Mods, HUD editor, emote wheel, Cosmetics) and the helper never starts.
- Release workflow: also builds the three part jars and lists them in `SHA256SUMS.txt`. The in-game updater keeps
  picking `kairo-<v>.jar` / `kairo-void-<v>.jar` by name, and updates a part jar it finds in `mods` from the same
  release.
- Cleanup: remove dead code and leftovers; the render test becomes dev-only (`fabric.development`). Switched-off
  effects cost nothing per frame or tick; shaders, textures and GIFs load on first use.
- Measure before and after, both editions: jar size, time to the main menu, FPS in the same test world (a game test
  that logs them). Numbers go in the release notes.

**Done.** Results (same PC, test world from `PerfTour`, no frame limit, no vsync; one run each, so FPS is rough):

| | 0.4.2 | 0.5.0 |
|---|---|---|
| `kairo-<v>.jar` | 2,045,696 bytes | 1,751,458 bytes (-14%) |
| `kairo-void-<v>.jar` | 2,035,152 bytes | 2,085,469 bytes (holds Void, Animations and Combat Effects as nested jars) |
| Part jars | none | Animations 57 KB, Combat Effects 44 KB, Music 67 KB |
| Kairo: main menu / FPS | 29.6 s / 409 | 37.8 s / 402 (main menu time swings with the Gradle run; same FPS) |
| Kairo Void: main menu / FPS | 38.8 s / 751 | 20.2 s / 1079 |

Checked: plain Kairo has no Void, Animations, Combat Effects or Music classes and no Void shader errors; Kairo Void
loads its three parts; an Animations 2.5.0 + old Combat Effects 1.0.0 + Music 2.4.2 mix starts, skips Music with one
toast and leaves combat effects locked.

## Part 2: Kairo Void's Visuals page

```
| Groups        | Rows (about 45% wide)            | Detail                                   |
| Favourites    | [icon] Energy blades   [on] [♥]  | [ live preview, about 16:9 ]             |
| Presets       | [icon] Hit particles   [on] [♥]  | Energy blades                    [on]   |
| Combat        | ...                              | Full description, not cut off            |
| Hand          |                                  | Options (sliders, choices, pictures)     |
| World / Sky   |                                  |                                          |
| You / Screen  |                                  |                                          |
| CLIENT        |                                  |                                          |
| Interface     |                                  |                                          |
```

- Header: master switch (J), the "N on" pill (click: only what's on), Low / Medium / High / Insane, search (searches
  everything; "All" goes).
- One row per setting. Atmosphere and Crystal style are single rows whose detail is a picture picker. Presets: a
  picture gallery with Copy my look / Paste a look buttons at the top.
- Groups: Favourites, Presets, Combat (+ crystals), Hand, World (+ Nametags), Sky (Atmosphere, Cosmic sky, Aurora,
  Custom sky, Starfall, Sky crystals, Sky shapes, Rich sunsets, Depth fog), You, Screen; then Client > Interface as one
  page with sections, addon tabs as sections.
- Rows and the detail pane are drawn with the themed surfaces, so menu looks style them; every visual stays a
  searchable item for the Command Bar.

**Done**, with the merge from `Kairo-0.5.0-visuals-merge.md`: 68 effect rows became 31 (Combat 8, Hand 5, World 7,
Sky 3, You 4, Screen 4); Fewer flashes moved to Interface → Motion. Checked with `Update050Tour` (build/tour-050) in
both editions.

## Part 3: live previews

- **The stage:** a picture-in-picture 3D view (like the Cosmetics player) with its own camera, slow turn, drag to turn,
  and a clock. A scene puts things in it (a block on a small floor, the player, a first-person hand, a dummy, an end
  crystal, an arrow, a dropped item) and runs a loop (break and place, run in place, swing, get hit).
- **Same code as in the world:** effects get a small "where and when" context (position, direction, time, the camera)
  instead of reading the live world; the world calls them with the real one, the stage with the scene's. Particles and
  bursts spawn into the stage's own list, drawn with the same renderer.
- 2D previews: Hotbar, Saturation, Chat, Inventory and the Interface items draw the real widget; atmosphere and sky
  pictures animate. Screen effects get a Peek button (menu fades while held or while one of its sliders is dragged).
  Sounds get a play button.
- One preview at a time, only while visible; Reduce motion and Fewer flashes respected.
- New optional socket for addon previews (sockets stay version 1).
- Order: the stage with Block shatter first, **screenshot to you**, then player, hand and dummy scenes, then the rest.
- **Done.** Not shown in a preview: the kill-streak crown, and speed lines and motion blur (Peek shows them only while
  you move or turn). Shockwaves, Cinematic kill and Totem blast are triggered by Peek instead.

## Part 4: small fixes

- [ ] Void: no HUD behind the ring and Kairo's pages
- [ ] Default HUD positions never overlap at any HUD size (checked by a test at 50% to 200%)
- [ ] Crosshair preview scaled to fit and clipped
- [ ] Same full version in the corner and the footer
- [ ] Mods: the whole card opens settings, no gear
- [ ] "In PvP mode · n changed", folded
- [ ] Keybinds under headers, duplicate keys marked
- [ ] HUD editor: switched-off mods hidden, an "Off (n)" menu

## Part 5: docs and releases

- [ ] 0.5.0 everywhere, changelog, release notes (with the numbers), README, KairoVoid README, FEATURES, site
- [ ] The two jars and three part jars to the owner; wait for OK
- [ ] Merge, tag `v0.5.0`, release; KairoAddons `addons-N`; launcher check

## Checks after every part

`./gradlew build`, `runClient`, `runVoidClient`, client game tests in both editions, `Update050Tour` screenshots of
every changed page, looked at before a part is done. No setting id changes; 0.4.x configs, layouts, favourites and
share codes load unchanged.
