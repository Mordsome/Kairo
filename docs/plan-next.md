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

The newest public Kairo is 0.4.0 (0.4.1 and 0.4.2 were never published), the launcher 0.2.0, the addons addons-1.

## Step 1: finish 0.5.0

- [x] Privacy: author and committer, hooks, unpushed commits scanned, AI credit lines removed
- [ ] Backup bundles on another drive (made and verified; the owner picks the drive)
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
- [ ] AppImage: built by the launcher's release workflow (needs Linux), then tested
- [x] Test matrix below, except the launcher updating itself
- [x] Release files checked for private details (again once the private word list is filled in)
- [ ] The owner's OK, then publish: Kairo, KairoAddons, launcher; then test on the real releases
- [ ] New launcher pictures for its README and website (they are from before the Addons page), taken once 0.5.0's notes are out

### Test matrix

| # | Case | Result |
|---|---|---|
| 1 | Fresh start: the launcher installs both editions, first start, each addon on each edition, play | Pass. Both editions with every addon (Kairo 98 on its own, as it clashes with the other looks), by hand and through launcher 0.3.0 |
| 2 | Updating from Kairo 0.4.0, launcher 0.2.0, addons-1 | Pass. An install really played on 0.4.0 with launcher 0.2.0 and addons-1, taken over by launcher 0.3.0 |
| 3 | Kairo 0.4.0 updates itself to 0.5.0, both editions; its addons too | Pass. The published 0.4.0 jars, both editions. 0.4.0 updates only Kairo itself: its look addons keep working, the old Animations and Combat Effects ask to be updated |
| 4 | Launcher 0.2.0 updates a Kairo install to 0.5.0, then itself to 0.3.0 | Kairo and addons: pass, both editions. The launcher updating itself: **not tested**, it needs the signed release |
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

## Idea: Custom Backgrounds addon (the owner's, not planned yet)

- Many more menu backgrounds: animated ones, ones that react to the mouse, clicks or music, and your own pictures and GIFs.
- Kairo already takes a picture, a GIF or a panorama on the main menu. New for this: backgrounds from an addon (Kairo needs
  a new addon hook), one background per menu, and settings for each.
- Reduce motion shows a still picture; Fewer flashes tones down lightning and bursts; nothing moves while it can't be seen.
