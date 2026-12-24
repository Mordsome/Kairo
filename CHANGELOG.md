# Changelog

## 0.6.0 (not released yet)

- **Minecraft 26.4 next to 26.3.** Every jar comes for both: `kairo-<version>.jar` for 26.3 and
  `kairo-mc26.4-<version>.jar` for 26.4, the same for Kairo Void and the three addons that come with Kairo.
- Kairo's settings, profiles and presets are the same on both, so a config can move between them.
- **Fixed:** updating from 0.4.x put the theme settings back to their defaults for anyone who had changed them but
  never finished the welcome setup (always joining a server from a shortcut, for example). A profile with anything
  changed in it is never treated as a new player's any more.
- For developers: `./gradlew build -Pmc=26.4`, versions in `versions/`. Classes that 26.4 only moved are swapped at
  build time (`versions/26.4.renames`); what really works differently is behind small classes with the same methods in
  `src/mc26.3` and `src/mc26.4` (package `port`, and a few mixins). Every build checks all mixins against that
  Minecraft without starting the game, and fails if a jar's name and its Minecraft range disagree.

## 0.5.0

Lighter jars, live previews, a new Visuals page for Kairo Void, and small fixes.

- **Each jar carries only what it uses:** plain Kairo has less code than 0.4.0 (its jar is 3.2 MB because of the real
  pictures; Kairo Void's is 9.3 MB). Animations, Combat Effects and Music are part addons with their own code (`kairo-addon-*-2.5.0.jar`, made for exactly Kairo 0.5.0). Kairo Void has
  Animations and Combat Effects built in; Music is an addon in both editions. A part for another Kairo version is
  skipped with a toast; settings stay where they were, so choices come back with the part. Kairo Void reaches the main
  menu faster and runs at more FPS in the test world (751 to 1079).
- **Kairo Void Visuals page:** a list beside its detail, 38 rows instead of 99 cards (related visuals share a row,
  each part keeps its own switch or style), fewer groups, Presets as a gallery, search that knows old names, an
  "N on" filter. Favourites, presets, share codes and configs carry over.
- **14 new Kairo Void visuals**, all off by default: Shield flare, Mace slam, Bow charge, Death and respawn, XP glow,
  Portal glow, Moon, Clouds, Constellations, Reactive sky, Elytra trails, Teleport warp, Afterimage and Companion.
  Clicking a quality level sets them; loading an older config never does. A shorter Void intro (8 seconds).
- **Live previews:** a 3D stage (picture in picture) with block, player, hand, practice zombie, end crystal, arrow and
  dropped-item scenes, drawn by the effects' own code in a scope of their own (light particles, impacts, trails and
  ripples never mix with the world's). 2D previews draw the real HUD (`HudSlice`), a chat box of their own and the
  real inventory screen. The sky and atmosphere pictures move. Screen effects get Peek (the menu fades while it's held
  or one of the effect's sliders is dragged); sounds get ▶ buttons. One preview at a time, only while on screen;
  Reduce motion and Fewer flashes respected.
- **Sockets (still version 1):** `AddonRegistrar.preview(id, Previewable)` and `scene(modId, Supplier)` give an
  addon's mod or Visuals tab a preview. Both are default methods, so older addons are untouched.
- **Improved Transparency:** see-through Kairo render types have their own pipelines for it (Your look: Hologram stopped the
  game there), and the Void sky keeps the depth of solid things, so it isn't painted over the ground near faint lights.
- **Updater:** looks through the recent releases for the newest one with a jar for this edition and this Minecraft
  version (still one request), checks the jar's mod id, version and ranges before using it, and swaps Kairo and its
  parts together or not at all. A Kairo that is only out for a newer Minecraft is shown as information.
- **Insane** adds light ribbons, floating motes, starfall, sky crystals, a weapon aura and footstep ripples, so it no
  longer looks like High. Only when you pick it; picking another level takes them off again.
- **Pixelify Sans** has wider spaces between words.
- **Fixes:** no HUD behind Kairo Void's menus; default HUD places stack clear of each other at any size (a game test
  checks 50% to 200%); Crosshair preview fits and is clipped; the full version everywhere; mod cards open settings
  without a gear; the PvP section is folded ("In PvP mode · n changed"); keybinds grouped with duplicate keys marked;
  the HUD layout editor hides switched-off mods behind an "Off (n)" menu; British spelling in setting names.

## 0.4.2 (not released on its own: part of 0.5.0)

- **Click on release for looks:** a menu look can ask for controls to act when the mouse button is let go over them
  instead of when it goes down (`MenuLook.clickOnRelease`), so a held control can stretch before it acts (Liquid
  Glass). Pressing holds it; letting go over it clicks; letting go anywhere else cancels. Reaches Kairo's buttons,
  tabs, rows, cards, toggles, chips, dropdowns and their lists, colour swatches, the ring's segments, the main menu's
  PvP pill and dock, and Minecraft's own buttons (plain, checkbox, cycle, image) while Kairo restyles them. Sliders,
  text fields, anything dragged, right and middle clicks, keys and addon home menus act on press as before. With
  any other look nothing changes. Sockets version still 1.

## 0.4.1 (not released on its own: part of 0.5.0)

For the new theme addons: more for menu looks, and readable text on them.

- **Text per surface:** a menu look can give text on one of its surfaces its own colour (`MenuLook.textColorOn`), so
  a look that draws a picked item as a solid dark block keeps its label readable. Kairo asks for it everywhere text
  sits on a surface it drew through the look: its buttons, tabs, lists, cards, the sidebar, popups, toasts, the
  ring (segments, centre, mode pill, key hints, which now follow the look instead of always being light) and the
  labels of Minecraft's own buttons.
- **Accent text on light looks:** the small accent-coloured lines on the main menu ("Welcome back", "Jump back in",
  "Quick join") darken until they read on a light look.
- **Liquid glass for looks:** `Shapes.liquidGlass` and `Shapes.liquidGlassSector` draw glass that bends the picture
  behind it near its edges, with a thin colour fringe, a gradient tint, a rim lit from a point (the cursor) and a
  soft glow. Without a screen open (the HUD) it draws without bending, so the world isn't blurred every frame.
- **The pointer for looks:** `dev.mordo.kairo.api.Pointer` tells a look where the cursor is and whether the left
  button is held, on Kairo's screens and Minecraft's own.
- Sockets version still 1 (everything only adds).

## 0.4.0

A lighter plain Kairo, new mods and fixes. Kairo Void keeps everything built in.

- **Animations and Combat Effects are addons (plain Kairo):** attack, mining and inspect animations, the swing trail
  and held item looks are now the **Animations** addon; hit particles, kill effects, damage numbers, the edge flash and
  the sound packs are the **Combat Effects** addon. Get them in the Kairo Launcher (Addons) or from
  Mordsome/KairoAddons. Without them those parts are gone from Visuals and Keybinds, but your choices are kept and
  come back with the addon. A one-time pop-up says where they went. Kairo Void has all of it built in.
- **Screenshots page:** every screenshot in a grid, newest first, with a Favourites tab. Click one to see it big with
  Copy, Open, Delete and a heart; arrows or the mouse wheel step through them, right-click a picture to favourite it.
  The ring's Screenshots segment opens it.
- **Reconnect (Mods):** a Reconnect button on Minecraft's "Disconnected" screen that joins the same server again, and
  an optional countdown that presses it for you (off by default; some servers don't allow rejoining automatically).
- **Drop Warning (Mods):** dropping netherite, diamonds, golden apples, totems, elytra, shulker boxes or anything
  enchanted asks first: drop it again within a few seconds to really drop it. Each kind can be switched off.
- **Ore Outline (Mods):** a thin outline in each ore's colour round ores you can see (no glow, nothing through walls),
  all ores or only diamonds, emeralds, gold and debris. Some servers have rules even about this: check them.
- **Menu and HUD size (Visuals → Size):** sizes for the ring and its menus, the main menu and the HUD. The menus also
  follow Minecraft's GUI Scale (and never get too small to read); the ring now starts a little smaller. The HUD starts
  at 130%, and its size scales the whole layout evenly (the gaps grow too, nothing runs into anything, nothing leaves
  the screen); the layout editor has − / + buttons for it.
- **Restart the game (Settings → About):** with the Kairo Launcher the game starts again by itself; started any other
  way the button closes it.
- **More ways into the menus:** Kairo, Mods, Visuals and Cosmetics buttons in the pause menu's corner and a Cosmetics
  button in the inventory (each with its own switch in Visuals → Menus), and a key for each page (Mods, Visuals,
  Cosmetics, Settings, Screenshots, HUD layout; unbound by default).
- **Mods search:** matching mods glide into place and new matches fade in, instead of every card popping in again.
- **Inventory fixes:** no more stray dots by the player preview, the furnace's (and blast furnace's and smoker's)
  flame and arrow no longer sit on grey boxes, and the recipe book button is glass like the slots.
- **Animated capes:** no more flicker with colours that change by themselves (Chroma, Gradient), and smoother movement.
- **Themes:** an addon's look now reaches every control (buttons, cards, fields, tabs, popups, toasts), not only the big
  panels, and themes are picked from pictures at the top of Visuals → Theme (Kairo Void: Interface → Themes). Each
  picture is drawn live by the theme. With the new **Themes** addon: Glass, Minimal, Retro and Neon.
- **A different menu than the ring (addons):** Right Shift can open an addon's menu instead of the ring (Visuals →
  Ring → Right Shift opens; Kairo Void: Interface → Menu style), and Back in every page leads there. The new
  **Command Bar** addon is a search bar with your ring sections as tiles: type to find any page, mod or setting.
- **Kairo 98 (addon):** all of Kairo as a late-90s desktop, Minecraft's inventories, hotbar, hearts and experience bar
  included, with a taskbar and Start menu in place of the ring. To make it possible a menu look can now set the text
  colour, draw a desktop behind the main menu, and repaint Minecraft's own GUI images (Kairo does the repainting in
  the game, so no Mojang image is shipped); Inventory glass and the Hotbar mod step aside while it does. Addons that
  don't go together say so, and only one of them loads. A look can also have working window buttons (close,
  minimise, maximise) and its own loading screen, and changing its colours repaints Minecraft's menus instantly, with
  no reload. Addons can add a tab of their own to Visuals.
- **Command Bar:** its tiles and results can be clicked as well as picked with the keys.
- **Loading screen in your colour:** a deep shade of your accent colour behind the wordmark, and the wordmark itself in
  the accent colour (both editions).
- **Kairo Void:** the "Kairo Void" start-up intro is gone; the game goes straight from the loading screen to the menu.
- **Addon sockets:** `unlock` for parts of plain Kairo that come with an addon, `hudLook` for HUD looks (the box
  behind every HUD mod and key; a menu look and a HUD look with the same id are one theme), and `homeMenu` for what
  Right Shift opens. Still sockets version 1.
- **Size sliders:** dragging Menu size no longer makes the menu jump between two sizes; it takes the new size when you
  let go.

- **Also in this release:** the parts of 0.3.0 that were finished after the 0.3.0 jars went out: Now Playing, Music
  Visualiser, Time Changer, Weather Changer, addon sockets, the real held item outline, and Kairo Void's starfall, sky
  crystals, world effects and new combat effects (listed under 0.3.0 below).

## 0.3.0

Mostly Kairo Void: new visuals that look nothing like vanilla (custom geometry and shaders, no particles), every one
switchable in Visuals and respecting Fewer flashes and Reduce motion.

- **Start-up intro (Void):** when the game opens, "Kairo" rises into place and "Void" pops in next to it with a ring of
  light. Once per launch, never when you leave a world; click to skip.
- **Custom sky (Void):** your own picture as the sky (a 2:1 panorama wraps all the way round), slowly turning, day and
  night or only one of them, with the sun, moon and stars kept on top if you like. Pictures live in
  `config/kairo-void/skies`.
- **Living aurora (Void):** ribbons of light winding across the whole night sky, with light running along them and
  brighter folds; colours: green and violet, your colour, rainbow or sunset. The old curtains are still a style.
- **Aura and line glyphs (Void):** orbiting cubes, light ribbons, prism shards or halo rings around you, and animated
  angular lines (ticks, brackets, runes) turning at your feet, waist and over your head. Only around your own player.
- **Through your own eyes (Void):** in first person your aura and glyphs spread out a few blocks round you (wide rings
  at your feet, one just below eye level, one high above), so the view is alive without anything in your face.
- **Light ribbons (Void):** long ribbons of light hanging and twisting in the air around you, like an aurora you walk
  through. They belong to places in the world, so you pass them as you travel; brightest at night, fainter by day.
- **Floating motes (Void):** small lights hanging in the air close around you that drift and slowly breathe.
- **Starfall (Void):** comets of light streak down from the sky all around you and land in rings of light that ripple
  out over the ground.
- **Sky crystals (Void):** huge crystals of light hover over the land here and there, slowly turning, with rings
  orbiting them, a beam down to the ground and a circle of light turning underneath.
- **Light particles (Void):** Kairo's effects (hits, kills, jumps, explosions, crystals, atmospheres, trails, emotes)
  and Minecraft's combat, death, potion and explosion particles are drawn as sparks, shards, orbs, rings, petals and
  flakes of light instead of pixel sprites. Ambient ones (torches, smoke, rain) stay as they are.
- **Pulse grid (Void):** waves of light sweep out from you over the land like a sonar scan, lighting the shape of the
  ground up as a mesh.
- **Light rivers (Void):** streams of light flow over the ground along winding paths and bend aside round your feet.
- **Sky shapes (Void):** vast shapes of light far up in the sky: tumbling wire polyhedra, gyroscopes of rings, gates.
- **Rift (Void):** a tear in the sky at a few places in the world: a crack of light with a dark gap opening and
  closing, rings leaning in round it and shards circling.
- **Footstep ripples (Void):** every step sends a ring of light over the ground; landing from a fall makes a big one.
- **Rush streaks (Void):** lines of light stream past when you sprint-jump or fall fast, and a ring bursts out when you
  break into a sprint.
- **Block shatter and place pulse (Void):** broken blocks burst into shards of light in their own colour (in place of
  Minecraft's crumbs); a block you place lights up along its edges and sends a frame of light outwards.
- **Weapon aura (Void):** rings of light and runes turn round your sword, axe or mace, drawing closed and warming to
  your colour as your attack charges (the same thing the crosshair indicator shows).
- **Kill streak crown (Void):** kills in a row build a crown of light over your head, one spike per kill.
- **Hit echo (Void):** a ghost of what you hit, drawn in rings of light, slides back the way it was knocked.
- **Everything starts off (Void):** on a new install every Void visual is off and Quality is Custom, so you switch on
  what you want (Favourites lists the main ones). Existing settings are kept.
- **Held item outline (both editions):** now a real outline of the same width all the way round, following the item's
  shape into its notches and gaps (it used to be a scaled-up copy, thick at the tips and missing in the corners).
- **Player trail (Void):** a fading ribbon, comet, twin streaks or prism trail behind you.
- **Your look (Void):** an outline, a glow or a hologram (see-through light with scan lines) on your own player only.
- **Hit impact (Void):** shards, a sigil, a cross slash, a star or rings of light where your hit lands; bigger on crits.
- **Animated damage markers (Void):** numbers punch in with a slash behind them, stack into combos (×3), get spikes and a
  CRIT tag on critical hits, and break into slices as they fade.
- **Cinematic kill (Void):** after a kill a drawing (white with black outlines, black with white lines, or in your
  colour) spreads out from the kill like a wave of ink across the world, then draws back into it. Slow and smooth or
  sharp and quick; with Fewer flashes it's always the smooth, calm grey one.
- **Block overlay (Void):** brackets, a scan, a hologram grid or a pulse on the block you look at, in place of the
  outline. It glides and reshapes smoothly from one block to the next and fades in and out (on by default as brackets).
- **Nametags (Void):** Glass, Neon, Hologram or Shimmer styles for players' names, shown exactly when Minecraft shows
  them (nothing through walls that vanilla wouldn't show), and optionally your own name in F5.
- **Music emotes (both editions):** two emotes that play your own song (OGG or WAV, up to 5 minutes, only you hear it)
  while you dance to it. Set the song's BPM and a beat offset so the dance lands on the beat; pick the dance, including
  two new ones made for it (Beat bounce and Beat step, also on the Dances page). A new Music page on the wheel.
- **Now Playing (both editions, Windows):** a HUD mod showing the song your PC is playing (Spotify, YouTube or anything
  in a browser, any player Windows' media controls know): album cover, title, artist, app, a progress bar and the time,
  each with its own switch; card or one-line layout; long titles scroll. Display only.
- **Music Visualiser (both editions, Windows):** a HUD mod with bars, mirrored bars, a wave, dots or a ring moving to
  the sound your PC plays (all sound, or only while music plays), with options for count, size, round edges, colours,
  animation, sensitivity, caps and glow.
- Both music mods are off by default. While one is on (and only then) Kairo runs a small bundled PowerShell helper that
  reads Windows' media controls and the level of the PC's sound output; nothing is recorded or sent anywhere.
- **Time Changer and Weather Changer (both editions):** the time of day (a fixed hour or a fast day and night) and the
  weather (clear, rain, thunderstorm) you see, whatever the world really has. Only your own picture changes.
- **Addons (both editions):** Kairo can now be extended by small separate addon mods (from Mordsome/KairoAddons, by
  hand or through the Kairo Launcher). First socket: menu looks, chosen in Visuals (Menu look), plus extra mods.
  Addons only add things, so they work together; an addon that doesn't fit or breaks is skipped and Kairo carries on.
- New "You" group in Void's Visuals; every new effect has its own card with its options.
- **Favourites (Void):** Visuals opens on a Favourites tab with the most important effects already in it (hand
  animations, held item glow, blades, aura, glyphs, ribbons, motes, aurora, cosmic sky, block overlay, light
  particles, hit impacts, damage markers, cinematic kill, trail). Right-click any card to add or remove it.
- Dev: `-Pvulkan` starts dev runs on Minecraft's Vulkan backend, `-Pnokairo` without Kairo (to tell a Kairo problem
  from a Minecraft or driver one), and a backend comparison tour (`build/tour-vk`).

## 0.2.0

Both editions.

- **Wallpaper colours:** like Material You, the theme can come from your main menu background. A custom image, GIF
  (first frame) or panorama gives 4 to 6 swatches (Minecraft's panorama and the Void scene have built-in ones), shown
  in Visuals → Theme (Void: Interface → Wallpaper colours), the background picker and the first-run colour step.
  Click one to use it; **Use wallpaper colours** follows the background when it changes. Read once per picture, cached.
- **Theme tints:** **Tint backgrounds** gives panels, popups, toasts, Minecraft's restyled menus and HUD boxes a dark
  tone of your colour; **Tint text** gives main text a very light tint and secondary text a softer one. Both have a
  strength slider. Text is kept at WCAG 4.5:1 contrast or better. Void keeps its flat style.
- **Per mod:** **Follow theme colours** (every mod with colours) and **Tinted background** (every mod with a
  background), built on the existing accent system.
- **Look codes** carry the colours and tint settings, never the wallpaper.
- **CPS label:** editable (`CPS` by default; empty shows just `8 | 6`).
- **Show CPS in Keystrokes:** the mouse buttons show Label, CPS or Both (small label above the number). The CPS box
  hides while Keystrokes shows it (optional); the layout editor and the PvP layout handle both.
- **Panel edge light:** the light running along the top of big panels has its own switch (Visuals → Menus).
- **Updates (opt-in, off by default):** "Check for updates on GitHub" in the first-run setup and Settings → About.
  Once per launch it asks GitHub for the latest release (nothing about you is sent); a newer version shows a notice
  on the main menu and an Update button with the release notes in Settings → About. Update downloads your edition's
  jar over HTTPS, checks it against `SHA256SUMS.txt` and swaps it in after the game closes. Nothing installs without
  a click.
- **Config:** profiles from 0.1.0 load unchanged (config v2): the tints start off for them, and the panel edge light
  stays off if Living menus was off.
- First-run setup has nine steps (the updates step is new).

## 0.1.0 (first public release)

A visuals-only client for Minecraft Java 26.3 (Fabric + Sodium). No cheats, no automation, nothing extra sent to servers.

- **Menus:** Right Shift ring menu (pick 3 to 8 segments), glass panels for mods, visuals and settings, a first-run
  welcome setup, and five main menu styles (Kairo, Dock, Orbit, Custom widget home screen, Minecraft).
- **HUD:** 25+ mods with a drag-and-drop layout editor (multi-select, undo/redo), PvP mode with its own layout and settings.
- **Visuals:** 10 attack and 7 mining animations, weapon inspect (V), swing trail, held item shimmer and outline,
  11 colour filters and screen effects, hit and kill effects, jump, landing, speed lines and explosion effects.
- **Cosmetics:** capes (some animated), wings, hats (with fit sliders and animated cat ears), bandanas, trails and
  emotes with a hold-to-pick wheel. Only you see them.
- **Colours:** every colour can be static, chroma or a gradient through up to 5 colours.
- **Emotes:** 37 emotes in four pages (Dances, Reactions, Poses, Moves) and up to 12 favourites; the wheel has tabs and
  scrolls between pages, right-click favourites an emote. New: Floss, Disco, Robot, Headbang, Shuffle, Wiggle, Laugh,
  Cry, Point, Think, Angry, Excited, Meditate, Hero pose, Kneel, Flex, Victory, Lounge, Front flip, Cartwheel, Jump for
  joy, Levitate. A small burst of light when an emote starts.
- **More visuals (both editions):** kill effects Shatter, Void implosion and Ascend; five sound packs (hit, crit and
  kill sounds); projectile trails and a ring where ender pearls land; item physics with an optional glow under rare
  items; a real bloom; motion blur that follows how fast you turn; share codes for your whole look (Copy my look,
  Paste a look); the living ring and living menus.
- **Safety:** a photosensitivity warning in the first-run setup, and **Fewer flashes**, which tones down explosion and
  hit flashes, lightning, the totem blast, the hologram flicker and the low-health beat.
- **Kairo Void welcome:** shows what Void adds next to plain Kairo, then a look (presets) and how much effect you
  want (Low to Insane), the menu style, a HUD and cosmetics.
- **Kairo Void** (second jar, same code): flat dark-grey menus with one accent, the same cosmetics and emotes, PvP mode,
  quality presets (Low to Insane), energy slashes with heat haze (double on crits), impact shockwaves, white hit flash,
  hit-stop, totem pop blast, a cosmic night sky (nebula, galaxy, ringed planet, shooting stars), aurora, richer
  sunsets, depth fog, and the Stage main menu. Later in 0.1.0: energy blades on the weapon instead of full-screen slashes,
  a card-grid Visuals panel, nine atmospheres, glowing HUD styles, keystroke ripples, living menus and a living ring.
- Mod colours follow the accent until changed; **Accent on every mod** option.
- Void: visuals on/off switch (ring Effects segment, J, Visuals page), presets, crystal styles and crystal pop,
  picture cards for atmospheres, a drawn space scene instead of the panorama, and Stage / Simple / Minecraft menus.