# Kairo: what's next

The running checklist for all three repos. No local paths, names or emails in this file. Each step is its own release
and starts only when the owner says so. One OK covers one release.

| Step | What | Release |
|---|---|---|
| 1 | Fixes, then Stage 7 | Kairo 0.5.0, addons-2, launcher 0.3.0 |
| 2 | Minecraft 26.4 | Kairo 0.6.0, the next addons release, launcher 0.4.0 |
| 3 | PvP HUD mods: Item Counter, Potion Effects, Scoreboard | Kairo 0.7.0 |
| 4 | Easy addon publishing, then Overload and Liquid Glass | the next addons release |
| 5 | Halcyon in the launcher | launcher 0.5.0 |

Not now: the Kairo server, the cape redesign, new Kairo Void visuals.

The newest public Kairo is 0.5.0 (0.4.1 and 0.4.2 were never published), the launcher 0.3.0, the addons addons-2.

## Step 1: finish 0.5.0

- [x] Privacy: author and committer, hooks, unpushed commits scanned, AI credit lines removed
- [x] Backup bundles on another drive
- [x] Updater knows the Minecraft version, checks the jar, swaps all or nothing
- [x] Launcher picks jars by edition and Minecraft version; one list of versions; never changes an install's Minecraft
- [x] Jar names fixed in SPEC.md and every CLAUDE.md, old rules tested against the new names
- [x] Pixelify Sans spaces, Insane different from High, Kairo Lite gone
- [x] Leaving Insane for another level takes its own effects off, also after changing something (Low stayed at a third of its frame rate)
- [x] Docs: release notes from 0.4.0, READMEs, KairoVoid README, both websites, launcher docs
- [x] Builds: both jars, three parts, addons-2, installer
- [x] Full screen menus (Look → Menus, off by default), both editions, with Kairo 98's title bar kept on screen
- [x] From the owner's own test: 3D previews stay inside their list when scrolled, theme cards have an even outline,
  the ring map and its menu move smoothly
- [x] Second round of the owner's test: short corner names are never cut off, "Get more themes" works (the plus opens the
  addons' page on GitHub, "How to get them" shows its steps)
- [x] Look -> Colour -> Use an accent colour: off makes the menus white and grey, accent-only mod colours white on black
- [x] Custom Backgrounds, a new addon in addons-2: 14 scenes, your own pictures, a background per menu, and on Kairo's windows, the ring, pause menu and inventory; Kairo's new `backdrop` and `menuBackdrops` sockets
- [x] Back from "More main menu options" and "Choose a background" leads to Look again, also in a world
- [ ] AppImage: built by the launcher's release workflow, same app inside as the Windows one; still to be started on a real Linux PC
- [x] Test matrix below, except the launcher's restart into its own update
- [x] Release files checked for private details (again once the private word list is filled in)
- [x] Published 24 December 2026: Kairo 0.5.0, addons-2, launcher 0.3.0; Kairo and Kairo Void 0.4.0 update themselves from the real release
- [ ] New launcher pictures for its README and website (they are from before the Addons page), taken once 0.5.0's notes are out

### Test matrix

| # | Case | Result |
|---|---|---|
| 1 | Fresh start: the launcher installs both editions, first start, each addon on each edition, play | Pass. Both editions with every addon (Kairo 98 on its own, as it clashes with the other looks), by hand and through launcher 0.3.0 |
| 2 | Updating from Kairo 0.4.0, launcher 0.2.0, addons-1 | Pass. An install really played on 0.4.0 with launcher 0.2.0 and addons-1, taken over by launcher 0.3.0 |
| 3 | Kairo 0.4.0 updates itself to 0.5.0, both editions; its addons too | Pass. The published 0.4.0 jars, both editions. 0.4.0 updates only Kairo itself: its look addons keep working, the old Animations and Combat Effects ask to be updated |
| 4 | Launcher 0.2.0 updates a Kairo install to 0.5.0, then itself to 0.3.0 | Kairo and addons: pass, both editions. The launcher updating itself: 0.2.0 finds, downloads and accepts the signed 0.3.0 from the real release; the restart into it is still to be checked on an installed launcher |
| 5 | Mismatched addon: the game starts, the addon is off, a toast says so | Pass. The game starts, the addon is skipped and named |
| 6 | Old launcher 0.2.0 reads the new addons list | Pass. All 7 listed, installed and updated |
| 7 | A pretend release with 26.3 and 26.4 jars: Kairo 0.4.0 and 0.5.0, launcher 0.2.0 and 0.3.0 | Pass. All four take the 26.3 jar |
| 8 | A pretend release with only 26.4 jars: the same four | Pass. All four stay on what they have; 0.5.0 says 0.6.0 is out for Minecraft 26.4 |
| 9 | An update cut off halfway: the old version still starts | Pass. Cut-off download: nothing changed. Game killed before the swap: finished the next time it closed. Locked jar: nothing changed (unit test) |
| 10 | Release files: no private details | Pass for the jars, addons and installer. The AppImage is built on GitHub, so it is checked there |

## Later

- Storm sky preview without rain and lightning, no preview for the kill-streak crown, icons for Nametags and Sound pack.
- Outfit at small sizes: some spaces between words are almost gone ("Normal mode").
- An old Animations or Combat Effects 1.0.0 put into Kairo Void's mods folder by hand hides the built-in one.
- Insane halves the frame rate compared with High (about 490 and 990 in the test world): see which effect costs most.

## Step 2: Minecraft 26.4 (Kairo 0.6.0, launcher 0.4.0)

How: one codebase, built once per Minecraft version (`-Pmc=26.4`), with the few classes that differ in `src/mc26.3` and
`src/mc26.4`. No extra build plugin, no second project, and shared code can't drift apart.

- [x] Build for two versions: `versions/`, jar names, ranges, separate build folders
- [x] The build fails if a jar's name and its range disagree
- [x] Mixin check without starting the game (90 classes, 405 targets; all fit 26.3)
- [x] CI builds both and makes one release with all ten jars
- [x] Fabric Loader, Loom, Fabric API and Sodium versions for 26.4.1 in `versions/26.4.properties`
- [x] Compile against 26.4.1 and fix what the compiler and the mixin check find
- [x] By hand: which local each `@ModifyVariable` takes, `@ModifyConstant`, shaders, Kairo 98's repainted images
- [x] Game tests on both versions: full tours, 14 new visuals, Look, Minecraft's screens; 26.4 on Vulkan (its default) and OpenGL, 26.3 on both too
- [x] Updating from 0.4.0 and 0.5.0 keeps every setting, on 26.3 and in a 26.4 copy (found and fixed: skipped welcome setup)
- [x] Joining a 26.3 and a 26.4 server, both editions
- [x] Addons: optional jar per Minecraft version in the catalogue (`SPEC.md`), launcher 0.2.0 still reads the 26.3 one
- [x] Addons: each one tested on 26.4 before its range says so
- [x] Launcher 0.4.0: pick the Minecraft version for a new Kairo install; "Make a 26.4 copy"
- [x] Launcher 0.4.0: screens looked at, played for real on both versions
- [x] Launcher launch tests: both editions on both versions, plain and with every addon; updates; 26.4 copy
- [ ] Later: the README banner and the social preview still say "Minecraft 26.3"
- [ ] Later: Minecraft's Friends and Other Players screens in Kairo's look (they keep Minecraft's own frame on both versions)
- [x] Release notes, READMEs, websites
- [ ] Release order: Kairo 0.6.0 and the addons minutes apart (Animations, Combat Effects and Music only load with their own Kairo), then launcher 0.4.0 (it offers 26.4, so that jar must be out)
