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
- [ ] Docs: release notes from 0.4.0, READMEs, KairoVoid README, both websites, launcher docs
- [ ] Builds: both jars, three parts, addons-2, installer, AppImage
- [ ] Test matrix below
- [ ] Release files checked for private details
- [ ] The owner's OK, then publish: Kairo, KairoAddons, launcher; then test on the real releases

### Test matrix

| # | Case | Result |
|---|---|---|
| 1 | Fresh start: the launcher installs both editions, first start, each addon on each edition, play | |
| 2 | Updating from Kairo 0.4.0, launcher 0.2.0, addons-1 | |
| 3 | Kairo 0.4.0 updates itself to 0.5.0, both editions; its addons too | |
| 4 | Launcher 0.2.0 updates a Kairo install to 0.5.0, then itself to 0.3.0 | |
| 5 | Mismatched addon: the game starts, the addon is off, a toast says so | |
| 6 | Old launcher 0.2.0 reads the new addons list | |
| 7 | A pretend release with 26.3 and 26.4 jars: Kairo 0.4.0 and 0.5.0, launcher 0.2.0 and 0.3.0 | |
| 8 | A pretend release with only 26.4 jars: the same four | |
| 9 | An update cut off halfway: the old version still starts | |
| 10 | Release files: no private details | |

## Later

- Storm sky preview without rain and lightning, no preview for the kill-streak crown, icons for Nametags and Sound pack.
