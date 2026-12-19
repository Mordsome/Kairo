# Kairo 0.5.0: plan and checklist

Branch `update-0.5.0` of Mordsome/Kairo, cut from `main` (0.4.0). The prompt is the source of truth; this file is the
plan and the running checklist, so a new session can carry on.

## Part 0: nothing lost

- [x] Commit the unreleased local work on the branch first: "Kairo 0.4.1" (text per surface, liquid glass, Pointer) and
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

- [x] Void: no HUD behind the ring and Kairo's pages
- [x] Default HUD positions never overlap at any HUD size (checked by a test at 50% to 200%)
- [x] Crosshair preview scaled to fit and clipped
- [x] Same full version in the corner and the footer
- [x] Mods: the whole card opens settings, no gear
- [x] "In PvP mode · n changed", folded
- [x] Keybinds under headers, duplicate keys marked
- [x] HUD editor: switched-off mods hidden, an "Off (n)" menu

## Part 5: docs and releases

- [ ] 0.5.0 everywhere, changelog, release notes (with the numbers), README, KairoVoid README, FEATURES, site
- [ ] The two jars and three part jars to the owner; wait for OK
- [ ] Merge, tag `v0.5.0`, release; KairoAddons `addons-N`; launcher check

## Checks after every part

`./gradlew build`, `runClient`, `runVoidClient`, client game tests in both editions, `Update050Tour` screenshots of
every changed page, looked at before a part is done. No setting id changes; 0.4.x configs, layouts, favourites and
share codes load unchanged.

# 0.5.0 part 2: the polish (all three repos)

The prompt is `Kairo-0.5.0-polish-prompt.md` (the owner's Downloads). Plan approved 2026-12-11. This session works all
three repos. Release order: Kairo v0.5.0, then KairoAddons `addons-2`, then Kairo Launcher v0.3.0, all published, only
after the owner's OK on both client jars, the three addon jars, the launcher's installer and AppImage, and the test
matrix below.

| Repo | Folder | Branch | Notes |
|---|---|---|---|
| Mordsome/Kairo | Desktop\Kairo-repo | `update-0.5.0` | not pushed yet |
| Mordsome/KairoLauncher | Desktop\KairoLauncher | `update-0.3.0` | from `main` (0.2.0), nothing local was missing from GitHub |
| Mordsome/KairoAddons | Desktop\KairoAddons | `update-addons-2` | the folder was not a git repo: committed as it was on `addons-wip`, merged into `update-addons-2`; Liquid Glass and Overload stay on `addons-wip` (later release) |

Local addons builds need `libs/kairo-0.5.0.jar` and `libs/parts/` (the three part jars + `SHA256SUMS.txt`) from
Kairo's build or release.

## Checklist

- [x] P1 Same names, colours (ice #7FD8FF, violet #B07BFF, orange #FF9A52), logo, fonts, addon names/summaries and full
      versions in the client, launcher, catalogue and both websites
- [x] P1 CLAUDE.md in each repo (what it is, how it links to the other two, build/test, release order)
- [x] P3 Picture test: one fixed scene; a JPEG (~480x270) for every preset, atmosphere, sky, filter, menu style, HUD
      preset and setup card; Void-only pictures only in the Void jar; build fails on a missing picture; lazy loading;
      drawn art deleted
- [x] P3 One preview frame everywhere (16:9 in Void's detail, same strip height elsewhere, "Drag to turn" chip)
- [x] P3 World-wide effects: real picture + Hold to peek (Sky, Sky wonders, Atmosphere, Ambient lights, Colour filter,
      Lens, Motion, presets, Fullbright, Time and Weather Changer)
- [x] P3 One switch per Void row; parts become pickers with None/Vanilla mapped to the old switches
- [x] P3 Fixes: Armor Status, Now Playing, Totem Pops/Changer (player popping a totem, ▶), Movement & world framing,
      Animations hand scene, no "drag to turn" on floors, Void list hearts on every row, distinct row icons, no mode
      card in Void's Visuals sidebar
- [x] P2 "Before we start" (replaces Minecraft's accessibility onboarding; language, accessibility, narrator kept)
- [x] P2 Kairo intro (spark, ring, burst, title) and Kairo Void intro (rift, atmosphere cuts, slam); vanilla sounds;
      skippable; follows Fewer flashes / Reduce motion on replay
- [x] P2 Setup: three steps + finish per edition; Settings → About → Play the first start again; finished players never
      see it again
- [x] P4 HUD style: shared or per mod, the HUD style card and page, migration that changes nobody's HUD
- [x] P5 Launcher: two addon switches, addon previews, edition patch notes, rail labels, no Kairo Lite, Void warning
      look, addons update with Kairo, 0.3.0 + changelog
- [x] P6 Addons: catalogue (parts from Kairo's release, real texts, icons, previews), SPEC (preview field, preview
      socket rules), other addons still work (release itself in P7)
- [ ] P7 Docs (Kairo, launcher, KairoVoid README, both websites), hand-over, release, update test on real releases

## Test matrix (results)

| # | Case | Result |
|---|---|---|
| 1 | Fresh start: launcher installs both editions, first start, each addon on each edition, play | |
| 2 | Updating from Kairo 0.4.x, launcher 0.2.0, addons-1 | |
| 3 | Manual install, in-game updater updates Kairo and its addons | |
| 4 | Mismatched addon: game starts, addon off, toast | |
| 5 | Old launcher 0.2.0 reads the new catalogue | |

Notes on P2: the intro's armour sample and the finish's floor wait for the first world (Minecraft can't make items
before it). The Void cuts are real in-game pictures of each atmosphere (an atmosphere needs a world, so the menu panorama
can't show one). Kairo Void's rift is the Rift sky effect drawn flat, with the same shape and glows. The "Before we start"
narrator line is Kairo's own words (Minecraft's says Enter turns the narrator on; here Enter plays the intro).
Run the first start's tour with build/tour-050 and build/tour-050-first.

Notes on P4: the HUD style is a card (first in HUD) whose switch is "one style for all". HUD mods' seven settings read
it through `Setting.follows` and keep their own saved values. The move from 0.4 runs once (`hud_style.moved`): new
players start shared, players whose HUD mods match start shared with those values, anyone else each-own. A mod made
with its own defaults (the Music Visualiser) and never changed keeps its own style. Test: build/tour-050-hudstyle logs
`CHECK hud style`.

Notes on P3: style tiles keep their small square layout but crop round the subject. "One switch per row": parts with a
style picker lost their own switch (None/Vanilla in the picker is off); parts that are only on or off keep a switch.
Nametags and Sound pack keep icons (nothing to photograph). First-person hand previews show the item only, as Minecraft
does.

Notes on P6: the addons' launcher pictures come from the picture test (`-PaddonPreviews`), one run per look addon,
because Kairo 98 doesn't go together with Plastic Menus, Themes or Command Bar. Addons give their own mods and tabs a
picture with `AddonRegistrar.picture(id)`; Kairo 98 (now 1.1.0) uses it for its Visuals tab.

# 0.5.0 part 3: a shorter Void intro and 14 new Void visuals

The prompt is `Kairo-Void-new-visuals-prompt.md` (the owner's Downloads); plan approved 2026-12-13. Before P7.
All Void only, off by default. A quality level changes them only when the player clicks a level
(`VoidSettings.chooseQuality`), never when a saved level loads.

- [x] The intro: rift 0-2.5 s, five cuts to 4.05 s, slam 4.4 s, button 5 s, carries on at 8 s
- [x] Groundwork: the level rule, `Try it`, the picture test
- [x] Clouds, Moon, Constellations, Reactive sky
- [x] Shield flare, Mace slam, Bow charge, Death and respawn
- [x] XP glow, Portal glow
- [x] Elytra trails, Teleport warp, Afterimage, Companion
- [x] Checks: each one in game, Sodium, master switch, levels, old configs, frame rate; docs

Rows: 31 became 38 (Shield flare, Mace slam, Death and respawn, XP glow, Portal glow, Reactive sky, Companion). Checked in
game with `NewVisualsShots` (build/tour-050 and build/tour-050-new, sections `config clouds sky portals menu modes fps
world you combat death`): each visual, its row and preview, Fewer flashes, Reduce motion, PvP mode, Improved Transparency,
Visuals off, with and without Sodium 0.9.2, and an older config. Frame rate in the same spot: Low 850, Medium 745,
High 570, Insane 530 (595 without the new ones). New pictures only: `build/pictures-new` with the picture test.

Still open from the earlier parts: Nametags and Sound pack have an icon instead of a picture, the kill-streak crown has no
preview, and Part 5 / P7 (versions are set; the KairoVoid README, websites, test matrix, hand-over and release are left).

# 0.5.0 part 4: the Look tab, corner buttons and live sky previews

The prompt is `Kairo-0.5.0-Look-tab-prompt.md` (the owner's Downloads); plan approved 2026-12-16
(`Kairo-0.5.0-look-tab-plan.md` in the owner's work folder). Before P7. Both editions, plus KairoAddons.
Decisions: an addon theme keeps your colour (it becomes part of that theme's edits); icon tiles with a live preview
above count as controls; without a world the Atmosphere preview has no particles in the air.

- [x] L1 Settings: panel_style, panel_radius, panel_border, ring_style, menu_font, corner_backgrounds, corner_icons,
  ring_corners, look_theme, theme_edits; sections LOOK and PROFILES; the once-only migration (ring, corners, theme)
- [x] L2 Panels and the ring follow panel_style / ring_style instead of the edition; Corners, Borders, Outline ring
- [x] L3 Look page (Themes, Colour, Wallpaper, Ring and corners, Menus, HUD, Size and motion, Share look, addon tabs);
  Visuals loses CLIENT / INTERFACE, gets `Colours, ring and menus`; the toast; every link and search opens Look
- [x] L4 Themes: built in (Kairo 1, Void 11), addon pairs, edits kept per theme, Undo, Reset, Your look right now
- [x] L5 Corner buttons on the ring screen (keys, narrator, fade); HomeMenu.Context.corners()
- [x] L6 Look → Ring and corners: the real ring drawn small, drag and drop, the Enter menu, Hidden tray
- [x] L7 Live sky preview (Void): own camera and target, Day / Night, Try it, fallback, cost; still tiles
  - Minecraft's sky and clouds (a cloud renderer of its own, Void's cloud style), Void's sky pass, sky shapes, 30 fps
    cap, freed after 1 s, still tiles, fallback. Air from `Atmospheres.air` in a particle engine of its own (with a
    world). Reactive sky's preview loops its ripple and glow.
  - Not in the preview: Storm's rain streaks and lightning bolts (they are the world's weather and entities, not
    particles); the Storm preview shows its sky.
- [x] L8 Atmosphere: None row + 3 × 3; no lone tile in any Void picker
- [x] L9 Presets page (Void): one levels list, Moods, Yours (file, picture, codes KPRESET1-), Hold to try
- [x] L10 Picture test: theme cards, sky-only views, levels and moods; old pictures deleted
- [x] L11 KairoAddons: SPEC.md, catalogue texts, theme pictures, each addon checked with Look and corners
- [x] L12 Update050Tour, migration tests, GPU memory over 50 opens, keys and narrator, FEATURES, release notes,
  test matrix

Look test matrix (2026-12-19, both editions unless marked):

| Check | Result |
|---|---|
| `./gradlew build` (with checkPictures) | passes |
| `runClientGameTest`, Kairo and Kairo Void | pass |
| Update050Tour and LookShots (all parts) | pass, screenshots looked at |
| Migration: old default ring, own ring, Client fonts off, Look notice, colour, v3 + backup | pass |
| Sky previews holding textures after 50 opens (Void) | 0 |
| Hold to try puts every setting back, trying file gone (Void) | pass |
| Presets keys: arrows, Tab, Enter (Void) | pass |
| A full corner refuses a seventh section | pass |
| Addon theme cards shot into the addons (Glass, Minimal, Retro, Neon, Plastic, Kairo 98) | done |
| Kairo 98: Start menu has the ring's and the corners' sections; no corners on its taskbar | pass |
| Command Bar: tiles and search find every section, corners too | pass |
| Themes and Plastic Menus: corner buttons in their style; Ring style says it comes from the theme | pass |
| KairoAddons `./gradlew catalogue` (7 addons) | passes |

Known: Pixelify's word gaps are small; High and Insane level pictures look alike. Kairo 98 needs a picture run of its
own (it doesn't go with the other look addons).
