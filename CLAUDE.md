# Kairo (client)

A visual, client-side-only Fabric client for Minecraft 26.3 and 26.4 (Java 25, Mojang names), in two editions from one
codebase: **Kairo** (glass menus) and **Kairo Void** (flat dark menus, heavy visuals). No cheats, nothing extra sent to
servers. GPL-3.0. Never bundle Sodium or other mods, never ship Mojang images.

- Source sets: `main` (shared), `void`, `animations`, `combatEffects`, `music` (parts, loaded through `kairo:part`),
  `gametest`.
- Build: `./gradlew build` (jars in `build/libs`, parts in `build/libs/parts`) for Minecraft 26.3;
  `./gradlew build -Pmc=26.4` for 26.4 (the same folders inside `build/mc26.4`). `-Pmc=26.4` works with every task.
  Add `--project-cache-dir .gradle/mc26.4` to it: without that, building one version throws away the other one's
  compiled classes (never its jars), which also breaks a game that is running from them.
- Minecraft versions: `versions/<line>.properties` says what each is built with. Shared code stays in `src/<source set>`;
  only a class that really differs moves out of it into `src/mc26.3/<source set>/java` and `src/mc26.4/<source set>/java`.
  `versions/26.4.renames` swaps names 26.4 only moved, in a copy of the code (`old=new`, or `old=new in ClassA,ClassB`);
  the classes in package `port` have the same methods for both and hide what works differently, so use those
  (`port.Hud`, `Passes`, `Gui`, `Widgets`, `Sounds`, `Pipelines`, `PortScreen`, `Targets`, …) instead of the game's.
  `MixinCheckTest` (part of every build) checks every mixin against that Minecraft without starting the game, and
  `checkJarNames` fails the build if a jar's name and its Minecraft range disagree.
- Run: `./gradlew runClient` (Kairo), `./gradlew runVoidClient` (Kairo Void); `-Pparts=animations,combat-effects` and
  `-Pmusic` add part addons to plain Kairo.
- Test: `./gradlew runClientGameTest` and `runClientGameTest -Pvoid`. Flags are empty files in `build/` (for example
  `build/tour-050`); screenshots land in `build/run/clientGameTest/screenshots`. Look at them. `build/tour-050` plus
  `build/tour-050-first` runs the first start (warning, intro moment by moment, setup, finish, and the swap for
  Minecraft's own first screen) and logs `CHECK first start`.
- The first start (`gui/welcome`): `FirstStart` runs "Before we start", the intro (`Intro`: `KairoIntro`, Void's
  `VoidIntro` via `EditionStyle.intro()`) and `SetupScreen`. Intros use Minecraft's own sounds only. Nothing may make
  an `ItemStack` before the first world (check `PreviewRenderer.itemsReady()`).
- `-Pvulkan` / `-Popengl` choose the graphics backend of any run. 26.4 takes Vulkan by itself, 26.3 OpenGL: test both on
  both, and never call OpenGL or Vulkan directly (`NoRawGraphicsTest`).
- More flags: `build/tour-screens` opens every container and most of Minecraft's own pages in Kairo's look (run it on
  each version); `build/tour-host` opens a world on port 25599 for a second game to join. Both versions save their
  screenshots in the same folder, and each run empties it: copy them out to compare.
- Pictures: every choice (presets, atmospheres, skies, filters, styles, menus, HUD presets) shows a real in-game
  picture, shot by the picture test in one fixed scene: `./gradlew runClientGameTest -Ppictures
  -Pparts=animations,combat-effects`, then `./gradlew runClientGameTest -Ppictures -Pvoid`. Run both before every
  release. `./gradlew build` fails (`checkPictures`) if one is missing. Never draw pictures by hand.
  The addons' launcher pictures (each addon's `preview.jpg` in KairoAddons) come from the same scene: add
  `-PaddonPreviews=<KairoAddons\addons> -Pmusic -Paddons=<the four addon jars>` to the first command. Addons give
  their own mods a picture with `AddonRegistrar.picture(id)` (see KairoAddons' SPEC.md, "Previews"). The same run
  shoots each addon theme's card for Look → Themes into the addon (`assets/kairo/pictures/theme/addon/<look id>.jpg`).
  Kairo 98 needs a run of its own (it doesn't go with the other look addons).
- Nobody loses settings: keep every setting id; old configs, HUD layouts, favourites and share codes must load.
- UI text: short, plain English, British spelling. Respect Reduce motion and Fewer flashes.
- Text files use LF.
- Unit tests (the updater): `./gradlew test`, also part of `./gradlew build`.
- The running plan and checklist is `docs/plan-next.md` (0.5.0's details: `docs/plan-0.5.0.md`).

## The three repos, and the release order

Kairo is three GitHub repos that ship together and must match (names "Kairo" and "Kairo Void", colours ice #7FD8FF,
violet #B07BFF and the logo's orange #FF9A52, the same ring logo, Outfit and JetBrains Mono, the same addon names and
summaries, full version numbers like "0.5.0"):

- **Mordsome/Kairo**: the client. One codebase builds `kairo-<v>.jar`, `kairo-void-<v>.jar` and the three part addons
  (`kairo-addon-animations/combat-effects/music-<2.minor.patch>.jar`), all attached to the Kairo release.
- **Mordsome/KairoAddons**: the addon catalogue (`SPEC.md` is the contract). Its `addons-N` release lists every addon;
  the part addons' jars are taken from the Kairo release, not rebuilt.
- **Mordsome/KairoLauncher**: the desktop launcher. It installs Kairo and Kairo Void from Kairo's releases and addons
  from the latest `addons-N`, and reads release notes for Home.

### Jar names (fixed, never change them)

| Jar | Name |
|---|---|
| For Minecraft 26.3 | `kairo-<version>.jar`, `kairo-void-<version>.jar`, `kairo-addon-<part>-<version>.jar` |
| For any newer Minecraft | `kairo-mc26.4-<version>.jar`, `kairo-void-mc26.4-<version>.jar`, `kairo-addon-<part>-mc26.4-<version>.jar` |

`26.4` is the Minecraft line (26.4.1 is on it too). Kairo 0.4.0's updater and launcher 0.2.0 don't check the Minecraft
version, but they only match the first kind, so they never take a jar for a newer one. A name like
`kairo-0.6.0+26.4.jar` would break that. Both repos have a test that runs the old rules over the new names.

### Release order

Release in this order, every one published (never a draft: the updaters only see published releases):
1. Kairo `v<version>` (both client jars + the three part jars + `SHA256SUMS.txt`)
2. KairoAddons `addons-N` (takes the part jars from that Kairo release)
3. Kairo Launcher `v<version>` (signed builds)

Git: commit as `Mordsome <169396653+Mordsome@users.noreply.github.com>`, never a real name, email or local path. No
`Co-Authored-By` or "Generated with" lines in commits, tags, pull requests or release notes. Local `pre-commit`,
`commit-msg` and `pre-push` hooks check this: never skip them. Nothing is pushed, tagged or published without the
owner's OK for that release.
