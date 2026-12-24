# Kairo: full feature guide

Everything Kairo and Kairo Void can do, in detail. Back to the [README](../README.md).

A visuals-focused client for **Minecraft Java 26.3 and 26.4** (Fabric): animated glass menus, HUD mods and PvP visual tweaks.
Visual and client-side only. No cheats, no automation, nothing extra sent to servers.

By Mordsome.

Features: its own main menu (with Singleplayer and Multiplayer screens) and a matching restyle of Minecraft's
other menus, a Right Shift ring menu, glass panels for mods and settings, a HUD with a drag-and-drop layout editor,
25 mods, a PvP mode that layers its own settings on top of yours, a totem changer, custom sounds, cosmetics and emotes.

## Kairo Void

A second jar built from the same code: **Kairo Void**, the dark, PvP-focused edition. The menus are flat dark grey
with one accent colour you pick (violet by default) and no glass; it has the same cosmetics and emotes as Kairo.
What it adds is in the game itself, every part of it switchable in Visuals:

- **Visuals panel (since 0.5.0):** a list of compact rows (icon, name, switch, heart) beside the detail of the one you
  pick: its picture, what it does in full, and its options. Groups: Favourites, Presets (see below), Combat, Hand,
  World, Sky, You and Screen, then **Colours, ring and menus**, which opens Look (since 0.5.0 the theme, the ring,
  the HUD's look, menus, size and motion live there, in both editions). Related visuals share
  one row (38 rows): Hit effects, Hit feel, Kills, Crystals, Weapon light, Held item, Ambient lights, Block effects,
  Sky, Sky wonders, Aura, Movement effects, Lens and Motion each have one switch for the whole row (on while any part
  is on; off and on again brings back the same parts) and a switch or style picker per part in the detail. Atmosphere
  and Crystal style are picked from pictures. At the top: the switch for every visual (J), the "N on" pill (click it
  to see only what's on), Low / Medium / High / Insane and a search that looks through every row, part and option
  ("rift" opens Sky wonders with Rift lit). Every setting id is the same as before, so configs, share codes, presets
  and favourites carry over; a star on an old row moves to its new row.
- **Combat:** your weapon glows with energy when you swing and leaves a short streak of light (brighter on critical
  hits); a ripple bends the picture where your hit lands; what you hit flashes white; the picture holds for a split
  second on strong hits (only the picture, the game keeps running); hit colour, extra crit sparks; golden rays and a
  slow ripple when a totem saves you.
- **Atmospheres:** Blizzard (snow settles on the tops of blocks), Galaxy, Blood moon, Inferno, Sakura dream, Toxic,
  Abyss (light rippling over the ground), Synthwave and Storm (rain and lightning). Each changes the sky, fog and
  colours and brings its own weather particles. Only on your screen.
- **Interface:** HUD mods glow (Glow, Neon or Pulse, where a light runs round each box), keystrokes pop and ripple,
  menus have drifting light behind them, and the Right Shift ring is just the ring, breathing, with lights orbiting it.
- **Sky:** at night a nebula band, a turning spiral galaxy, a ringed planet, twinkling stars and shooting stars, aurora
  curtains in the north; deeper sunrises and sunsets; distant land fading into a sky-coloured haze.
- **New in 0.5.0**, all off until you turn them on or click a quality level, all only on your screen:
  - **Shield flare** (Combat): a honeycomb of light on your shield while it's raised (or only when you block), lit
    outwards from the side the hit came from.
  - **Mace slam** (Combat): a smash cracks the ground with light, shards fly up and a wave rolls out, bigger the further you
    fell. A slider for the shards.
  - **Bow charge** (Hand, Weapon light): light gathers at the arrow's tip as you draw a bow or load a crossbow, rings close when
    it's full, and it bursts when you let go.
  - **Death and respawn** (Combat): three switches. Shatter breaks the last thing you saw into shards; the restyled death screen
    has the same message, score and buttons as Minecraft's; the respawn beam brings you back in light.
  - **XP glow** (World): orbs as Motes or Stars that trail behind as they fly to you, and a ring when you level up.
  - **Portal glow** (World): a slow vortex in Nether portals; a deeper starfield with light rising on End portals and gateways.
  - **Moon** (Sky): Glowing crescent, Ringed moon, Eclipse or Blood moon, with size and halo. It keeps the moon's phase.
  - **Clouds** (Sky): Soft glow or Neon edges on Minecraft's own clouds, Fancy and Fast.
  - **Constellations** (Sky wonders): star pictures in thin lines at night, their names on if you like.
  - **Reactive sky** (Sky): a ripple of light on a kill, a slow golden glow when a totem saves you.
  - **Elytra trails** (You, Movement effects): Ribbons, Contrails or Sparks from the wingtips, yours only or everyone's, with a
    burst on each rocket.
  - **Teleport warp** (You, Movement effects): the spot you left falls in on itself and light bursts where your ender pearl
    lands. The screen warp and the Landing ring (it was in Projectile trails) have their own switches.
  - **Afterimage** (You, Player trail): fading copies of you as you run.
  - **Companion** (You): an Orb, Crystal or Wisp by your shoulder. It pulses when you hit and turns gold when a totem saves
    you. Hidden in first person unless you turn that on.
  - **Comfort:** Fewer flashes turns bursts and the shatter into fades; Reduce motion takes away the screen warp and rolling
    waves; PvP mode hides the companion and afterimages and keeps the rest small.
- **Presets page** (Visuals → Presets, since 0.5.0): three tabs of picture cards.
  - **Effect levels:** Low, Medium, High and Insane, the same as the buttons at the top of Visuals.
  - **Moods:** Void, Frostbite, Hellfire, Nebula, Sakura, Retrowave, Abyssal, Venom, Bloodline, Thunder and Clean:
    the theme (in Look → Themes) with its atmosphere and crystal style.
  - **Yours:** New preset saves every visual as you have it now, with a picture of your screen. Rename it, update it
    from what you have on, retake its picture, share it as a code (`KPRESET1-…`; Paste a code takes one, or a look
    code) or delete it (click twice).
  - Each preset lists what it changes (on in your colour, off struck through, what it leaves as yours dim). **Use this
    preset**, **Copy to Yours**, or **Hold to try**: the menu fades, the world shows the preset while you hold, and
    letting go puts every setting back exactly (even if the game closes while you hold).
  - Keys: the arrows move between cards, Tab switches tabs, Enter uses one; the narrator reads each card.
- **Crystals:** end crystals as Prism (glowing glass with orbiting rings), Void core, Plasma or Hologram, and a pop of
  light, a ring and a ripple when one explodes.
- **Visuals on / off:** the Effects segment on the ring, the J key or the switch at the top of Visuals turns every
  visual off for plain Minecraft (and back on), keeping all your choices.
- **Main menu:** three styles. Stage (your player in a spotlight with dust in the beam, a glossy floor that reflects
  them, a slow camera drift and an emote now and then), Simple (just the name and a column of words), and Minecraft's
  own title. Behind every menu without a world, a drawn space scene replaces the panorama: nebulae, stars, a galaxy,
  a ringed planet and drifting crystal shards.
- **PvP mode** works the same as in Kairo.

New in 0.3.0, all drawn with Kairo's own geometry and shaders (no vanilla particles), all only on your screen:

- **Custom sky** (World & sky): your own picture as the sky. A wide 2:1 panorama wraps all the way round (any picture
  works). Show it day and night or only one of them, set its brightness (it always darkens at night), let it turn
  slowly, and keep the sun, moon, cosmic sky and aurora on top of it. **+** adds a picture; they live in
  `config/kairo-void/skies`.
- **Aurora** (World & sky): Living ribbons (bands of light winding across the whole night sky, light running along them,
  brighter where they fold, slowly drifting and breathing) or the old Curtains in the north; colours green and violet,
  your colour, rainbow or sunset; a brightness slider.
- **Aura** (You): orbiting cubes of light (bright edges, faint faces), light ribbons spiralling round you, prism shards
  or halo rings with lights running round them; colour (yours, rainbow, colour and white, or custom), size and speed.
- **Line glyphs** (You): animated angular lines turning round you: rings of ticks, chevrons, brackets and little runes at
  your feet, round your waist and over your head, writing themselves in and out.
- **Player trail** (You): a fading light ribbon, a comet tail, twin streaks or a rainbow prism ribbon behind you, with a
  length setting.
- **Your look** (You): an outline (Minecraft's own glowing outline in your colour), a glow (a soft shell of light) or a
  hologram (your skin as see-through light with scan lines). Only ever on your own player (F5, the inventory, the
  menu), never on other players. Auras, glyphs and trails also only go round you. In first person (on by default) the
  aura and glyphs spread out a few blocks round you: wide glyph rings at your feet, one turning just below eye level
  and a big slow one high above, so the view is alive without anything in your face.
- **Light ribbons** (World & sky): long ribbons of light hanging and twisting in the air, a few blocks above the ground,
  bright along their lower edge with light running along them, like an aurora you walk through. They belong to places
  in the world, so you pass them as you travel; they fade out near you and far away. Colours as the aurora, an amount
  slider, and "Also by day" (fainter in daylight).
- **Floating motes** (World & sky): small lights hanging in the air close around you (never inside blocks or right in
  front of your eyes), drifting a little and slowly breathing.
- **Starfall** (World & sky): comets of light streak down from the sky all around you at a slant, each with a bright
  head and a long fading tail, and land in rings of light that ripple out over the ground while a spike of light sinks
  back into it. An amount slider; colours as the ribbons. None land closer than a couple of blocks.
- **Sky crystals** (World & sky): huge crystals of light hovering over the land here and there in the world, slowly
  turning and bobbing, with two rings orbiting each, a beam running down to the ground and a broken circle of light
  turning underneath. They belong to places, so you can walk up to one.
- **Pulse grid** (World & sky): every few seconds a wave of light sweeps out from you over the land, and where it passes
  the ground's own shape lights up as a mesh (hills, steps, treetops) before going dark again behind it.
- **Light rivers** (World & sky): streams of light flowing over the ground along winding paths that follow the land,
  with light running along them. They belong to places in the world and bend aside round your feet.
- **Sky shapes** (World & sky): vast shapes of light far up in the sky, a few to every horizon: a tumbling wire
  polyhedron with another turning inside it, a gyroscope of rings, or a great gate.
- **Rift** (World & sky): a tear in the sky at a few fixed places: a jagged crack of light with a dark gap opening and
  closing down its middle, rings of light leaning in round it and shards slowly circling.
- **Block shatter** and **Place pulse** (World & sky): a broken block bursts into shards of light in its own colour
  inside a frame of light flying apart (Minecraft's crumbs are skipped; sounds and drops are untouched). A block you
  place lights up along its edges and sends a frame of light outwards.
- **Footstep ripples** (You): every step sends a ring of light over the ground; sprinting leaves a line of them, and
  landing from a fall makes a big one with spokes.
- **Rush streaks** (You): lines of light stream past you along the way you move when you sprint-jump or fall fast, and
  a ring bursts out when you break into a sprint.
- **Weapon aura** (Combat): three rings of light with little runes turn round the blade of the sword, axe or mace in
  your hand (first person). They draw themselves closed and warm from grey to your colour as your attack charges, and
  lights run round them when it's ready. It shows only the attack cooldown, like the crosshair indicator.
- **Kill streak crown** (Combat): kills in a row build a crown of light over your head, one spike per kill (up to ten).
  It fades 12 seconds after the last kill. In first person it floats wide above you.
- **Hit echo** (Combat): a ghost of what you hit, drawn in rings of light, slides back the way it was knocked and fades.
- **Light particles** (Combat): Kairo's effects (hit and kill effects, jumps and landings, explosions, crystal pops,
  atmospheres, projectile and cosmetic trails, emote bursts) and Minecraft's combat, death, potion and explosion
  particles become sparks, shards, orbs, rings, petals and flakes of light instead of pixel sprites. Ambient particles
  (torches, smoke, rain, block breaking) stay as they are.
- **Hit impact** (Combat): shards, a sigil, a cross slash, a star burst or rings of light where your hit lands, bigger on
  critical hits.
- **Damage markers** (Combat, with Damage numbers on): numbers punch in with a little tilt while a slash of light wipes
  behind them, drift up and away, and break into slices as they fade. Hits on the same target stack into one marker
  with a combo count; critical hits are bigger, in gold and your colour, with spikes and a CRIT tag.
- **Cinematic kill** (Combat): when you get a kill the world becomes a drawing for a moment: white with black outlines,
  black with white lines, or tinted in your colour. Outlines come from where distance jumps, where surfaces fold and
  where colours change sharply; your hand stays as it is. It always fades in and out over a third of a second (never a
  flash), and with Fewer flashes it's a calm grey drawing instead of a white one.
- **Block overlay** (World & sky): an animated overlay on the block you look at: corner brackets that breathe, a band of
  light scanning up it, a hologram grid, or frames pulsing outwards. It takes the outline's place, glides and reshapes
  smoothly from one block to the next and fades in and out (Glide between blocks; with Reduce motion it settles faster).
  High contrast outlines stay vanilla.
- **Nametags** (World): Glass (a line of your colour under the name), Neon (a flowing colour and glowing bars),
  Hologram (brackets and a scan line) or Shimmer (a light sweeping across). Minecraft still decides when a name shows
  and whether it shows through walls; the light around it never shows through blocks. Optionally your own name in F5.

Void keeps its own settings (`config/kairo-void`). Both jars use the mod id `kairo`, so install one or the other.

Mod colours that use the accent (HUD values, hotbar selection, cape) follow it until you pick your own; Look →
Colour → **Use an accent colour** off makes the menus plain white and grey and those mod colours white on black (colours
you picked for a mod stay, and your accent is kept for when it's back on); **Accent on every mod** makes every mod colour use it, and each mod's own **Follow theme colours** does the
same for just that mod (both editions). See [Theme and wallpaper colours](#theme-and-wallpaper-colours).

## Photosensitivity warning

Both editions have flashing lights, bright bursts of colour, screen shakes and fast-moving effects (Kairo Void has
far more of them). A very small number of people can have a seizure when they see flashing lights or patterns, even
with no history of epilepsy. If you or anyone in your family has had seizures or epilepsy, talk to a doctor before
playing. Stop playing right away if you feel dizzy or sick, or notice blurred vision, eye or muscle twitches, or
confusion.

The first-run setup shows this warning and lets you pick **Fewer flashes**, which tones down every flash: explosion
and hit flashes, lightning (storms and the lightning kill effect), the totem blast, the hologram crystal's flicker and
the low-health beat. You can change it any time (Look → Size and motion; before 0.5.0 Visuals → Motion), together
with **Reduce motion**.

## The first start

The first time the game starts, Kairo opens with a short warning page, an intro and three setup steps.

- **Before we start** (in place of Minecraft's own first screen): the photosensitivity warning, play or skip the intro,
  the language, accessibility and narrator.
- **The intro**, with Minecraft's own sounds. Esc, Space or Skip leaves it at any point, and it moves on to setup by
  itself. It follows **Fewer flashes** and **Reduce motion**.
  - **Kairo:** a spark draws the glass ring, it bursts, and the HUD mods appear in their real places.
  - **Kairo Void** (about 8 seconds): a rift tears open (0 to 2.5 s); five hard cuts through Blizzard, Inferno, Sakura
    dream, Synthwave and Blood moon, each shorter than the last, on a quickening heartbeat (2.5 to 4 s); a blade slashes
    the last one and KAIRO VOID slams in over the galaxy (4 to 8 s).
- **Setup:** three steps and a finish. Kairo: your colour, the main menu and HUD, comfort. Kairo Void: a look, how much
  effect (Low, Medium, High or Insane), comfort.

Play it again from Settings → About.

## Live previews

Since 0.5.0, visuals and mods show a live preview at the top of their settings (in Kairo's Visuals, at the top of a
section; in Kairo Void, beside the list). Only one runs at a time, only while you can see it, and they follow
**Reduce motion** and **Fewer flashes**.

- **3D scenes**, drawn by the same code that draws the effect in the world: a block that breaks and is placed again
  (Block shatter, Place pulse, Block overlay, Block Outline, Ore Outline), a player running and jumping (trails, aura,
  glyphs, your look, footsteps, rush streaks, jump effects), your first-person hand (attack, mining and inspect
  animations, swing trail, energy blades, weapon aura, held item glow, Item Scale), a practice zombie that takes hits
  and dies (hit particles, impacts, crit sparks, hit colour, hit echo, white flash, hit-stop, damage numbers, kill
  effects), a raised shield taking hits, a mace smash, a bow being drawn, you gliding, teleporting, respawning and
  gathering XP, a totem pop (Totem Pops, Totem Changer), an end crystal, an arrow in flight and items falling. Drag to
  turn the scenes that turn.
- **2D previews**: Hotbar and Saturation show your real HUD, zoomed in. Chat shows a few sample lines in a chat box
  of its own, with your timestamps, stacking and background (your real chat is never touched). Inventory shows your
  inventory with the glass panel. Look shows your whole HUD (HUD, Size and motion) and a sample menu (Menus).
- **Live sky** (Kairo Void, since 0.5.0): Sky, Sky wonders, Reactive sky and Atmosphere show the real sky, drawn by
  the same code as in the world for a camera of their own: Minecraft's sky and clouds, the Void sky, crystals, shapes,
  rifts and starfall, at night by default (the Day / Night chip switches). With a world, an atmosphere's air shows too
  (snow, ash and embers, petals, spores), in a particle list of the preview's own. Reactive sky plays its kill ripple
  and totem glow on a loop (Try it plays them in the world). A change shows straight away. It draws at most 30 times
  a second at its own size, follows the quality level, and is freed a second after it leaves the screen; if it ever
  fails it shows the picture test's sky picture and says so once in the log. Atmosphere tiles are still frames from
  the same renderer (None, then a 3 × 3 grid).
- **Peek** (colour filter, bloom, vignette, grain, cinema bars, colour fringes, motion blur, low health, Fullbright,
  Time and Weather Changer; in Kairo Void also Totem blast, Hit feel and Kills): hold it, or drag one of the
  effect's sliders, and the menu fades away to show the real effect on the world. While you hold it, Low health
  shows as if you were on two hearts, and Totem blast, the hit ripple and Cinematic kill play again and again.
- **▶ buttons** play your hit, critical hit, kill and hurt sounds (Hit Sounds, sound packs) and the totem pop sound.

## Visuals: in game

Right Shift → Visuals now has two groups: **In game** (below) and **Client** (theme, glass, motion, menus, buttons).
Everything here only changes what your own screen draws.

- **Animations:** 10 attack animations (Vanilla, Smooth, Slash, Chop, Stab, Spin, Flip, Swirl, Punch, Sweep) and 7
  mining animations (Vanilla, Sideways, Smooth, Hammer, Drill, Circle, Saw), picked from tiles that show each motion
  path on hover. "Attack animation length" slows the swing down (up to 3x) and "Mining swing length" sets seconds per
  mining swing; both are looks only: hits, cooldowns and mining speed don't change, and nothing extra is sent. A
  glowing **swing trail** (accent colour or rainbow) can follow the blade.
- **Screen effects:** 11 colour filters (Cinematic, Warm, Cold, Vibrant, Dreamy, Noir, Retro, Neon, Vaporwave, Sunset,
  Matrix) with a strength slider, plus saturation, contrast, glow, vignette (black or your colour), chromatic
  aberration, film grain, cinema bars, motion blur and a red low-health pulse. They apply to the world and your hand,
  not to the HUD or menus.
- **Hit effects:** particles on what you hit (Sparks, Crits, Magic, Hearts, Stars, Flames, Soul fire, Blood) and a
  kill effect where it dies within 5 seconds of your last hit (Lightning, Firework, Soul rising, Poof, Totem burst,
  Hearts, Blood splash, Vortex, Shatter, Void implosion, Ascend), with an optional sound. Purely client-side particles and sounds.

## Cosmetics and emotes

Right Shift → Cosmetics (the sixth ring segment) opens the wardrobe: a rotating preview of your player (drag to turn) and
a tile grid per category. Cosmetics are drawn only on your own player, on your screen.

- **Capes:** 16 built-in designs (Kairo, Gradient, Sunset, Ocean, Galaxy, Aurora, Flames, Frost, Rainbow, Stripes,
  Checker, Carbon, Neon grid, Cherry blossom, Lava, Midnight), two recolourable colours, or any image of your own.
  Ocean, Aurora, Flames, Lava, Galaxy, Rainbow and Neon grid are animated (and move in the wardrobe tiles too).
- **Wings:** Angel, Dragon, Bat, Seraph (three pairs), Energy (glowing line art with a travelling pulse), Demon,
  Phoenix, Crystal and Skeletal (bones with a ghostly membrane), with two colours, size, flap speed, rainbow and glow.
  They flap faster while you move.
- **Hats:** Crown, Halo, Top hat, Party hat, Witch hat, Cat ears, Bunny ears, Horns, Headphones, Sunglasses, Cowboy hat, Beanie.
  Every skin is different, so hats have fit sliders: height, forward/back, size and tilt. Cat ears also have spacing,
  angle and size, and come alive (optional): a slow sway, a quick flick every few seconds, lying back while you run.
- **Bandanas:** Headband, Ninja band (with tails), Pirate bandana, Face bandana, Scarf, Neckerchief; two colours and a
  solid / stripes / dots pattern.
- **Trails:** Hearts, Sparkles, Flames, Soul flames, Notes, Snow, Totem, Enchant, Clouds, Cherry petals, Rainbow dust,
  Electric; amount and "only while moving".
- **Emotes:** 41 emotes in five pages, plus your favourites. Hold **B**, point at an emote and let go to play it (or
  tap B and click one); scroll, Tab or the tabs above the wheel change the page, and right-click adds an emote to your
  favourites (up to 12, the wheel's first page). The wardrobe's Emotes tab lists them by page; right-click a tile to
  favourite it there too.
  - Dances: Dance, Zombie, Floss, Disco, Robot, Headbang, Shuffle, Wiggle, Beat bounce, Beat step.
  - Reactions: Wave, Clap, Cheer, Salute, Bow, Facepalm, Shrug, Laugh, Cry, Point, Think, Angry, Excited.
  - Poses: Sit, Lie down, Dab, T-pose, Meditate (floating), Hero pose, Kneel, Flex, Victory, Lounge.
  - Moves: Backflip, Spin, Front flip, Cartwheel, Jump for joy, Levitate.
  - Music: two music emotes. Each plays your own song (OGG or WAV, up to 5 minutes, added with **+** in the wardrobe's
    emote options; only you hear it, on the Jukebox/Note Blocks volume) while you dance to it. Give it a name, the song's
    BPM (60 to 200) and a beat offset so the dance lands on the beat, and pick the dance: Beat bounce (fist pumps and a
    dip on every beat) or Beat step (a step to the side on every beat) are made for it, or any of the looping dances.
    The dance starts right away and lines up with the beat again the moment the song starts playing.

  A small burst of light in your colour marks the start (Emote sparkle, can be turned off). The camera swings to the
  front (or back, or stays, in the options) and moving, jumping, attacking or taking damage ends the emote. Emotes are
  only visible to you.

## Visuals: more in game

- **Held item look** (Visuals → Animations): Shimmer (an enchantment sheen on whatever you hold), Outline (a
  crisp rim around the item's shape in the shimmer colour) or both, and the **shimmer colour**: vanilla, your colour, rainbow or a custom colour. The colour also applies
  to enchanted items everywhere.
- **Inspect** (V, change it in Visuals → Animations): show off the item in your hand like in shooters: Look over,
  Twirl, Toss & catch or Flourish. Attacking, using, mining or switching items stops it.
- **Movement & world:** jump effects (Dust puff, Shockwave ring, Sparkles, Flames, Hearts, Cloud, Soul), a bigger one
  when you land from a height, speed lines at the screen edges while sprinting, flying or falling fast, and explosion
  styles (Shockwave, Inferno, Firework, Magic, Void) with optional camera shake (your view only, not your aim) and a
  white flash.
- **Hit effects:** a hit flash in your colour at the screen edges, and floating damage numbers above what you hit.
- **Kill effects** also include Shatter (it breaks into cubes in your colour), Void implosion (everything is pulled
  into one point, then bursts out; in Kairo Void with a ripple) and Ascend (a column of light rises).
- **Sound packs** (Visuals → Hit effects, or Hit Sounds in Mods): Arcade, Crystal, Heavy, Void or Bubble, a matching
  sound for your hits, your critical hits and your kills. All generated by the client.
- **Projectile trails:** arrows, tridents, ender pearls, snowballs, eggs and potions leave a trail (your colour,
  rainbow, flame, magic, cloud or sparkle), for everyone's projectiles or only yours, and a ring of light where an
  ender pearl lands.
- **Item physics:** dropped items lie flat on the ground (blocks sit on it), each turned its own way, and tumble while
  they fall. Optional soft glow under rare items in their rarity colour. Only the drawing changes.
- **Bloom:** the bright parts of the picture (sky, fire, lava, lamps, glowing effects) are blurred wide and added back,
  so light bleeds softly. **Motion blur** can follow how fast you turn ("Blur only when turning", on by default), so
  standing still stays sharp.
- **Share look** (Look → Share look): **Copy my look** puts one code with your
  colours, buttons and every visual on the clipboard; **Paste a look** wears a code a friend sent. Keybinds, HUD
  positions and anything personal are never in it.
- **Living ring and living menus** (both editions, Look → Ring and corners, and Look → Menus): the ring breathes,
  lights orbit it and the centre pulses; drifting light moves behind the menus. **Panel edge light** (Look → Menus) is the short light running along the top edge of big panels, with its own switch.

## Colours

Every colour setting has three modes in its picker: **Static**, **Chroma** (a rainbow at the saturation and brightness
of your colour) and **Gradient** (flows through 2 to 5 colours you pick), with a speed slider. Your accent colour can
move too, and everything that uses it follows.

## Theme and wallpaper colours

Like Material You on Android, the client can take its colours from your main menu background.

- **Swatches:** with a custom image, GIF (its first frame) or panorama as the background, Kairo reads 4 to 6 colours
  from it (the picture is shrunk, its colours grouped, and each group scored by how much of the picture it covers and
  how colourful it is; near-greys only count when the whole picture is grey). Minecraft's panorama and Kairo Void's
  space scene have built-in palettes. They show in Look → Colour, in
  the background picker of the main menu settings, and in the first-run colour step. Click one to make it your theme
  colour. Colours are read once per picture in the background, never every frame.
- **Use wallpaper colours:** the theme colour follows your background: change the wallpaper and the client changes
  with it (to the same swatch position you picked). A colour you set by hand stays until the background changes.
- **What the theme colours:** the accent (buttons, toggles, the ring highlight, HUD values that follow the accent);
  with **Tint backgrounds** the glass panels (Kairo) or flat panels (Kairo Void), popups, toasts, the restyled
  Minecraft menus and HUD boxes take a dark tone of it; with **Tint text** main text takes a very light tint and
  secondary text a softer one. Each tint has a strength slider. Kairo Void keeps its flat style; only the colours change.
- **Per mod:** every mod with colours has **Follow theme colours** (its colours use the theme colour, even ones you
  picked) and every mod with a background has **Tinted background** (off: the neutral grey background).
- **Readable:** text is kept at WCAG 4.5:1 contrast or better against its panel; if a tint would lower it, the text
  is made lighter automatically. Swatches are adjusted to a lightness that reads well on dark panels.
- **Look codes** carry your colours and tint settings, never the wallpaper itself. Wearing a friend's look switches
  off "Use wallpaper colours" so their colours stay.
- Profiles from 0.1.0 keep exactly the look they had: the tints start off there (one switch turns them on).

## Look

Since 0.5.0, everything about how Kairo looks is on one page, **Look** (on the ring, where Settings was; Settings moved
to a corner). In both editions:

- **Themes:** a whole look in one click, from real pictures. Kairo has its own; Kairo Void has 11 (Void, Frostbite,
  Hellfire and the rest); each pair of a menu look and HUD look from an addon is a theme too. A theme keeps the
  changes you make to it; **Undo** puts back what you had before a pick, **Reset** takes the theme as it comes, and
  "Your look right now" says which theme you wear and whether you changed it.
- **Colour:** your colour, named swatches, wallpaper colours and the tints.
- **Wallpaper:** the main menu's style and background.
- **Ring and corners:** the real ring drawn small with the ring screen's corners around it. Drag a section onto the
  ring (3 to 8, number keys follow the order), into a corner, or to Hidden; or click one (or Tab to it and press
  Enter) for a menu of where it can go. The ring style (Glass, Flat or Outline; an addon theme draws its own), the
  living ring, and the corner buttons' backgrounds and icons.
- **Menus:** a live sample of a menu; **Full screen menus** (off by default: the pages fill the whole screen instead
  of a window in the middle); panel style, glass, corners and borders; buttons; the **font** (Outfit,
  Pixelify or Minecraft's); Minecraft's own menus and the pause buttons; menu sounds.
- **HUD:** how every HUD mod looks, with your whole HUD in small.
- **Size and motion:** menu, main menu and HUD size, animation speed, Reduce motion and Fewer flashes.
- **Share look:** Copy my look and Paste a look.
- A page for each addon's tab (Kairo 98's, say). Search in Mods and the Command Bar find Look's settings too.

**Corner buttons:** the ring screen shows sections in its corners too (Settings and Screenshots top left, Waypoints and
Emotes top right, Profiles bottom left, by default). They fade in with the ring, Tab moves through them, Enter opens
one, and the narrator says each. A ring you made yourself before 0.5.0 stays as it was: Look and every section not on
it go to the corners, so nothing is lost. A profile with "Client fonts" off gets Minecraft's font.

## Ring menu

Look → Ring and corners picks what the Right Shift ring shows: 3 to 8 of Mods, Look, Settings, PvP Mode, Visuals,
Layout, Cosmetics, Waypoints, Emotes, PvP options, Profiles and Screenshots. Number keys follow the order.

**Settings → Keybinds** lists every key under headers (Menus, Visuals, Cosmetics, then one per mod). A key used for
two things is marked on both, saying what else uses it. In Kairo Void the HUD stays hidden behind the ring and
Kairo's pages.

## Loading screen

Minecraft's red Mojang loading screen is replaced by a deep navy one with the Kairo wordmark and a slim accent progress line (start-up and every resource reload).

## Main menu

Kairo replaces the title screen (Look → Wallpaper → "Client main menu" turns it off). Styles (gear on the main
menu, or the welcome setup): Kairo, Dock, Orbit, **Custom** and Minecraft. The settings only show what the chosen style
uses (button order and cards are Kairo-only). **Custom** is your own home screen made of widgets on a 12x8 grid: clock,
client name, buttons (any menu entry, as a bar or a square), recent worlds, servers you pick, one big server, your skin in
3D with your cosmetics, a PvP switch, stats and your own text. Press **Edit** (top left): drag widgets to move them, drag
the corner to resize, x to remove, the gear for options, **Add widget** for more.

- The vanilla panorama behind glass rows for Singleplayer, Multiplayer, the client menu, Options and Quit
  (keys: ↑/↓ + Enter, or 1–5), a PvP mode pill, and two cards: **Jump back in** (your last world) and
  **Quick join** (your first server, pinged live).
- **Singleplayer**: world cards with icons, mode and last played; search (just start typing), Play, Edit, Delete
  (with a confirmation) and Create.
- **Multiplayer** (view as List, Compact or Tiles; the eye hides server addresses, handy when streaming): your servers with their icon, coloured MOTD, signal bars and player count; Join, Edit, Delete,
  Add server, Direct connect and Refresh (F5).
- Every other Minecraft menu (options, world creation, pause menu...) gets rounded dark-glass buttons, text fields,
  sliders, checkboxes and scrollbars (Look → Menus → "Restyle other menus").
- Soft menu sounds, generated by the client (Look → Menus → "Menu sounds", 0% = off).
- **Buttons** (Look → Menus, with a live sample you can click): corner radius (0 = square), animated buttons
  (they fade and slide in when a menu opens, and the hover highlight fades in and out), hover glow, outline, button
  colour, and a click effect: Ripple, Pop, Shine, Rainbow, Sparks, Shockwave or Confetti (the last three fly over
  the screen, so they still play when the click opens another menu).
- **Main menu settings** (gear at the bottom right of the main menu, or "Kairo menu" on Minecraft's title screen):
  - Style: Kairo (rows and cards), Dock (a big clock and the entries in a magnifying dock), Orbit (the entries are glass planets circling the Kairo mark on a tilted ring over a starfield: click the front one, click another to swing it round, drag / scroll / ←→ to spin), or Minecraft's own title screen in the Kairo look.
  - Buttons: drag to reorder, eye to hide (at least one stays). Toggle the "Jump back in" / "Quick join" cards, and hide the friends / language / accessibility icons on Minecraft's title screen (Options and Quit move up).
  - Background for every menu without a world: Minecraft's panorama, any PNG/JPEG/BMP image, an animated GIF, or your
    own panorama (a folder with panorama_0 … panorama_5). **+** adds one through the system file/folder dialog;
    files live in `config/kairo/backgrounds`. Darken, Blur and Slow pan (images drift and zoom slowly).
    A custom background starts loading at launch and fades in from black; Minecraft's panorama never flashes first.
- **Hide extra pause buttons** (Look → Menus): removes the small icon row in the pause menu; the top buttons
  move down so Options and Save and Quit stay exactly where they were.

## Your own totem and sounds

- **Totem Changer**: pick a recolour (Frost, Ember, Amethyst, Emerald, Rose, Shadow) or press **+** to choose any
  PNG, JPEG, BMP or GIF. It's cropped, made square and resized; "Remove image background" clears a plain
  background (handy for photos). Shows in your hand, hotbar, inventory and the pop animation. Images live in
  `config/kairo/totems`.
- **Pop sound** (Totem Changer) and **Hurt / Hit sound** (Hit Sounds): Vanilla, a built-in sound (Beep, Double beep,
  Ding, Chime, Bell, Click, Pop, Thud, Blip, Zap, Coin, Crunch) or your own file (**+**, OGG or WAV; MP3 isn't
  supported). ▶ previews it. Files live in `config/kairo/sounds`. Hurt sounds can apply to everyone, only you,
  or only other players.

## PvP mode

Toggle it from the ring (or bind a key in Settings → Keybinds). While it's on, PvP overrides apply on top of your
normal settings; turning it off brings every normal value back exactly as it was.

- Defaults: no hurt tilt, smaller and shorter totem pops with fewer particles, a lower see-through fire overlay,
  Armor Status always visible with the totem count highlighted, and calmer explosions for crystal PvP: no big
  white explosion flash, 10% of the debris and smoke, and at most 3 explosions per second show particles.
- **PvP options**: right-click PvP Mode in the ring. One page for the things that matter in a fight: no view
  bobbing, hurt camera tilt, explosion particles / flash / per-second limit, fire overlay, totem pop size,
  smaller held items (Item Scale), hide all waypoints, Fullbright, and a shortcut to the PvP HUD layout. These
  only apply while PvP mode is on; "Reset section" goes back to your normal values.
- Every mod's settings page has an "In PvP mode" section, folded into one row that says how many values differ
  ("In PvP mode · 2 changed"); the preview there can show normal or PvP values.
- While PvP mode is on, quick controls (mod card switches, toggle keys) only change PvP mode.
- The layout editor has a Normal / PvP switch: in PvP each HUD element can have its own position, size and
  visibility. Elements glide between the two layouts when the mode flips.

## Mods

The switcher next to the search box in the Mods panel shows mods as Cards, Large tiles, a List or Tiny tiles. Click
anywhere on a card (but its switch) to open the mod's settings; Waypoints has an **Open** button there for its screen.
HUD mods at their default places never overlap, at any HUD size; the ones you moved stay where you put them.

| Mod | What it does |
|---|---|
| Keystrokes, CPS, FPS, Ping, Coordinates, Armor Status, Direction HUD | HUD elements, placed with the layout editor (ring → Layout). CPS has an editable **Label** (`CPS` by default; empty shows just `8 | 6`). Keystrokes → **Show CPS in Keystrokes**: the mouse buttons show Label, CPS (your live clicks per second for each button) or Both (a small label above the number); CPS then hides its own box unless you turn off "Hide when Keystrokes shows CPS" (the layout editor marks it "shown in Keystrokes", and the PvP layout can choose differently): drag to move, drag the corner grip (or scroll) to resize, × on the corner hides an element and + brings it back, right-click for its settings. Switched-off elements aren't shown; the toolbar's **Off (n)** menu lists them and turns one back on. Shift/Ctrl-click or drag a box over empty space to select several (Ctrl+A selects all): they move, resize, hide and reset together. Ctrl+Z undoes and Ctrl+Y (or Ctrl+Shift+Z) redoes, also with the arrow buttons in the toolbar. With CPS or Keystrokes selected, the toolbar has Attach / Detach CPS. Direction HUD is a compass bar (N, NE, E… with degree ticks, your heading and your waypoints on it) or just the direction you face |
| Zoom | Hold **C**; scroll to zoom further; smooth, optional hand hiding and cinematic camera |
| Fullbright | Raises the gamma value only (no Night Vision, no lighting changes); optional toggle key |
| Time Changer | The time of day you see, whatever time the world has: one fixed hour (0 to 24) or a fast day and night (a whole day in 1 to 60 minutes). Only your picture changes (sky, light, sun and moon); the moon keeps its real phase |
| Weather Changer | The weather you see: clear, rain or a thunderstorm, fading over a time you set. Only your picture and sound change; rain still falls as snow in cold biomes, and lightning only ever comes from the server |
| Now Playing | (HUD, Windows) The song your PC is playing: Spotify, YouTube or anything else in a browser, any player Windows' media controls know. Card or one-line layout; switches for the album cover, title, artist, app name, progress bar and time (played / length, time left, or played); long titles scroll; dim or hide when paused. Display only: Kairo never controls the player |
| Music Visualiser | (HUD, Windows) Bars, mirrored bars, a wave, dots or a ring moving to the sound your PC plays. Listens to all PC sound or only while music plays; how many bars, thickness, gap, height, round edges; one colour, two colours (across or along the bars), rainbow or by loudness; snappy, smooth or floaty animation; sensitivity, falling caps, low notes in the middle, glow, hide when silent |
| Crosshair | Cross / dot / circle / T / custom pixel grid, outline, attack-cooldown style |
| Inventory | Inventories and containers in the glass look: Minecraft's container textures are recoloured (panel see-through, slots dark glass) over a frosted panel with no square bevels (so any corner radius works), titles turn light, the creative menu gets glass tabs, and every slot (inventory, armour, crafting, results) is a rounded glass cell drawn by the client. Buttons inside inventories (recipe book) don't play the menu intro animation. Arrows, flames and icons stay. Tint, frost, corners and slot darkness are adjustable; switching it on or off reloads resources once |
| Block Outline | Accent (or own) colour, thickness, rainbow, and a see-through fill that can pulse |
| Saturation | Shows hidden food values: a gold outline on the hunger icons covered by saturation (partial for partial points); while you hold food, the hunger and saturation it gives and the health you'd regenerate flash on the bars; food tooltips show hunger and saturation. Also Glow and Underline styles, a strip under its hunger bar, optionally the number |
| 3D Skins | Hat, jacket, sleeves and pants built from small cubes so skins have real depth (players, your own in F5 and in the inventory). Pieces under armour stay flat. Thickness and a render distance |
| Hotbar | The hotbar as a glass panel or separate slots with a sliding accent selection and optional slot numbers; health as bars or squares (absorption in gold, poison/wither/frozen colours, a fading trail for health you just lost, low-health pulse), the same for armor, hunger (with saturation) and air; a slim XP line with a level pill or no XP bar. Every part can stay Minecraft's own, and animations can be switched off |
| Item Scale | Smaller (or bigger) items in your main hand and offhand, separately, plus sideways / height / depth offsets, so held items cover less of the screen. First person only |
| Waypoints | On-screen markers with beams, edge clamping and a death point; saved per world/server. **M** (rebindable in Settings → Keybinds) or **Open** in the Waypoints settings opens the waypoints screen: every dimension with filters and counts, sort by nearest / name / newest / oldest, search, coordinates with the matching Nether/Overworld position, distance and a direction arrow, copy coordinates (C), edit name / X Y Z / colour, use my position, hide, delete |
| Chat | Timestamps, stacked repeats `(x3)`, longer history, slide-in, search bar (only a click focuses it, so ↑ still brings back your last command), right-click to copy |
| Scrollable Tooltips | Mouse wheel scrolls tooltips taller than the screen (Shift for sideways) |
| Shulker Preview | Contents grid in the tooltip, and above the hotbar while holding Shift |
| Totem Pops | Smaller, shorter pop animation and fewer particles |
| Hurt Camera | Damage tilt, explosion particles / flash / per-second limit, lower and see-through fire overlay |
| Hit Sounds | Replace the hurt and hit sounds with a built-in sound or your own file, or pick a sound pack (hits, crits and kills) |
| Totem Changer | Any image (or a recolour) as the totem, and your own pop sound |
| Reconnect | A **Reconnect** button on Minecraft's "Disconnected" screen that joins the same server again, as the server list would. Optional countdown that presses it for you (off by default: some servers don't allow rejoining automatically) |
| Drop Warning | Dropping something valuable asks first: drop it again within a few seconds (adjustable) to really drop it. Netherite and diamonds, golden apples and totems, rare items (elytra, shulker boxes, beacons, tridents, maces...) and anything enchanted, each switchable. The drop key, Q over a slot and throwing out of the inventory |
| Ore Outline | A thin outline in each ore's colour round ores you can see: only ores with a face open to air, drawn like Minecraft's own block outline so blocks in front hide it. All ores, or only diamonds, emeralds, gold and ancient debris; range and line thickness. No glow, nothing through walls. Check a server's rules first |
| Screenshots | After F2: a preview card and [Copy] [Open] [Folder] [Delete] on the chat message (Copy puts the image on the clipboard, Delete uses the Recycle Bin) |

## Addons

Since 0.4.0, plain Kairo's **animations** (attack, mining and inspect animations, swing trail, held item looks) and
**combat effects** (hit particles, kill effects, damage numbers, edge flash, sound packs) come with the **Animations**
and **Combat Effects** addons. Without them those parts are simply not there (no Visuals sections, no keys); your
choices are kept and come back as they were with the addon. Kairo Void has all of it built in. Since 0.5.0 these
addons carry the code themselves (so plain Kairo has less of it), and **Music** (Now Playing, the Music Visualiser and
the music emotes) is an addon in both editions. Each is made for one Kairo version (0.5.0's are 2.5.0); one for
another version is skipped with a note to update it in the Kairo Launcher, and the in-game updater updates them
together with Kairo.

Addon makers: a mod or Visuals tab can have a live preview through the optional `preview` and `scene` sockets
(since 0.5.0; the sockets are still version 1).

Addons are small separate mods that add things to Kairo and Kairo Void: a different look for the menus, extra mods.
The official ones live in [Mordsome/KairoAddons](https://github.com/Mordsome/KairoAddons). Install them from the
[Kairo Launcher](https://github.com/Mordsome/KairoLauncher) (choose for each whether it is for Kairo, Kairo Void or
both), or by hand: put the addon's jar in `mods` next to Kairo.

- **Themes** (Look → Themes; before 0.5.0 Visuals → Theme): with an addon that adds themes, every theme is a card
  with a real picture the addon ships (or, without one, a scene drawn by the theme itself); click one
  and the main menu, the pause menu, the ring, every Kairo menu and control, and the HUD all take it on. Kairo's own
  (glass, or Kairo Void's flat grey) is always the first picture. A theme you have just installed is switched on once;
  after that the choice is yours. The theme's own options follow the pictures. The official **Themes** addon has
  Glass, Minimal, Retro and Neon; Plastic Menus is a theme for the menus only.
- **Right Shift opens** (Look → Ring and corners; since 0.4.0): with an addon that adds a home menu, Right Shift
  opens it instead of the ring, and Back in every page leads there. The official **Command Bar** is a search bar: your
  ring sections and the corners' sit under it as big numbered tiles (1-9 open them), and typing
  finds pages, mods and their settings as you type. Arrows and Enter open a result, Tab (or a right-click) switches a
  mod on or off, Esc clears the search and then closes. It follows your theme.
- **Kairo 98** (an addon, since 0.4.0): picked like any theme, it turns everything into a late-90s desktop: grey
  bevelled windows with blue title bars and black text, a flat desktop behind the main menu, Minecraft's buttons,
  inventories, chests, hotbar, experience bar and HUD icons repainted to match (in the game, from Minecraft's own
  images), and Right Shift opens a taskbar with a Start menu. Colour schemes: Classic, Sand, Plum, Ocean, Slate, Spruce
  and High contrast, switched instantly. Its own Visuals tab (Kairo 98) also has two styles for HUD boxes (Title bar or
  Simple frame), retro animations (hitting, mining and switching items in a few hard steps) and its start-up screen.
  The window buttons on its title bars work: close and minimise close the menu, maximise makes it fill the screen.
  While it repaints Minecraft's menus, Inventory glass and the Hotbar mod step aside.
- **Custom Backgrounds** (an addon, since 0.5.0): 15 more backgrounds for the main menu, in the same picker as your
  pictures (the gear on the main menu). Water, Fireflies, Constellations, Block wall (Minecraft's own blocks, read from
  your game: click to break them, they grow back), Paint, Fireworks, Northern lights, Rainy window (wipe it with the
  mouse), Day and night (your PC's clock), Aquarium (click to feed the fish), Lava lamp, Deep space (click to speed up),
  Music waves (moves with what your PC plays, with the Music addon; without it, on its own) and Seasons (by the date).
  Each has options, most can use your colour. **Your pictures** plays your own pictures and GIFs: one of them or all in
  turn, moving with your mouse, with rain, snow, fireflies, petals or dust in front. Look → Backgrounds gives
  Singleplayer, Multiplayer, Options and Kairo's menu a background of their own. The same page puts one on Kairo's
  windows (Mods, Cosmetics, Look and the others, all the same or one each), in a world too: on the window itself or over
  the whole screen, as clear as you like. The ring, the pause menu and your inventory can have one as well. All of that is
  off until you pick something. Reduce motion makes them all stand
  still; Fewer flashes keeps fireworks calm. In Kairo Void's Stage menu
  your player and the spotlight stand in front of the background you picked (your own pictures too). They only run while you see them: nothing runs while you play with no menu open.
- Some addons don't go together (Kairo 98 with Themes, Plastic Menus and Command Bar): the launcher keeps only one
  on, and if both end up in the game the one that names the clash wins.
- Addons can only add things through the sockets Kairo provides (`dev.mordo.kairo.api`), so any set of them works
  together. An addon made for a newer Kairo, or not made for your edition, is skipped; one that breaks is switched off
  and Kairo carries on with its own look. Removing an addon never breaks your settings.
- The same rules apply as for Kairo: visual and client-side only.

For developers: the whole contract between Kairo, the addons and the launcher is `SPEC.md` in the addons repository.
`./gradlew runClient -Paddons=<jar>` loads an addon into a development run the way the launcher does.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for your Minecraft (26.4 or 26.3).
2. Put these in your `mods/` folder:
   - [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft
   - [Sodium](https://modrinth.com/mod/sodium) 0.9.x for your Minecraft (required, installed separately)
   - `kairo-<version>.jar` **or** `kairo-void-<version>.jar` for 26.3, `kairo-mc26.4-<version>.jar` **or**
     `kairo-void-mc26.4-<version>.jar` for 26.4, from the [Releases](../../../releases) page (or
     `build/libs/` if you build it yourself). Not both.
3. Launch, join a world, press **Right Shift**.

## Build

Needs nothing but a JDK to start Gradle (17+). The wrapper downloads Gradle 9.8.2 and a Java 25 toolchain
automatically (Loom 1.19 requires Gradle itself to run on Java 25; see `gradle/gradle-daemon-jvm.properties`).

```bash
./gradlew build          # both jars in build/libs/ (kairo and kairo-void)
./gradlew build -Pmc=26.4 --project-cache-dir .gradle/mc26.4   # the same for Minecraft 26.4, in build/mc26.4/libs/
./gradlew runClient      # dev client (with Sodium) in ./run
./gradlew runVoidClient  # the same, as Kairo Void
./gradlew runClientGameTest   # automated visual tour, screenshots in build/run/clientGameTest/screenshots
./gradlew runClientGameTest -Pvoid   # the Kairo Void tour
```

On Windows use `gradlew.bat` the same way.

## Project layout

```
src/main/java/dev/mordo/kairo/
  core/      ClientInfo (name/id), Edition (Kairo or Void), modules, settings, PvP mode, config, keybinds
  render/    Animation/Easing, SDF Shapes, Blur (dual Kawase), font renderer, pipelines
  gui/       ring menu, panels and widgets, layout editor, icons, toasts
  gui/main/  main menu, worlds and servers screens
  sound/     built-in synthesized sounds, sound files, sound replacement
  hud/       HUD system and HUD mods
  mods/      the other mods (zoom, waypoints, chat, ...)
  mixin/     small hooks (one per concern)
src/main/resources/assets/kairo/
  shaders/   shape (SDF + glass), text, Kawase blur passes, screen effects, Void combat and sky passes
src/void/resources/   the marker that makes the second jar Kairo Void
  font/      Outfit, JetBrains Mono, Pixelify Sans (SIL OFL, licenses in /licenses)
src/gametest/   dev-only visual tour (not in the mod jar)
```

Renaming the client: change `ClientInfo.NAME` (display name). The mod id lives in `ClientInfo.MOD_ID`,
`fabric.mod.json` and the `assets/kairo` folder.

## Fonts

Outfit, JetBrains Mono and Pixelify Sans are licensed under the SIL Open Font License 1.1; see `src/main/resources/licenses/`.

## Privacy

Kairo has no accounts, no telemetry and no analytics. Everything it saves (settings, waypoints, your images and
sounds) stays in your `config/kairo` (or `config/kairo-void`) folder. Cosmetics and emotes are drawn only on your own
screen; nothing is sent to servers or other players. Your wallpaper's colours are worked out on your computer; the
picture never leaves it.

**Now Playing and Music Visualiser** (both off by default, Windows only) need to know what your PC is playing, which
Minecraft can't see. While one of them is switched on, and only then, Kairo runs a small helper: a PowerShell script
that ships inside the mod (`assets/kairo/helper/kairo-media.ps1`, copied to `config/kairo/helper`). It asks Windows'
own media controls what is playing (title, artist, app, position, cover: the same thing the volume pop-up shows) and
measures how loud each of 32 bands of the PC's sound output is. It prints both to Kairo and nowhere else: no sound is
recorded or saved, nothing is sent online, and the only file it writes is the current cover picture in that folder.
The helper stops when both mods are off or the game closes.

It only goes online if you switch on **Check for updates on GitHub** (off by default; in the first-run setup or
Settings → About). Then, once per launch, it asks GitHub's public API for the latest release of `Mordsome/Kairo`.
That request sends nothing about you or your game (just a User-Agent naming the updater, which GitHub requires), and
any failure is silent. If a newer version exists, the main menu shows a short notice and Settings → About shows the
version, its release notes and two buttons:

- **Update** downloads only your edition's jar (`kairo-X.jar` or `kairo-void-X.jar`) from that release over HTTPS,
  checks it against the release's `SHA256SUMS.txt` (a mismatch throws it away), and keeps it in `config/kairo/update`.
  When the game closes, a small helper waits for Minecraft to exit, removes the old Kairo jar from `mods` and moves the
  new one in ("Restart Minecraft to finish the update"). It touches nothing else, and nothing ever installs on its own.
- **View on GitHub** opens the release page in your browser.

## Servers

Kairo only changes what your own screen draws and plays: no cheats, no automation, no packet changes. Still, some
servers have their own rules about client mods (for example Fullbright or Zoom). Check a server's rules before you
play there; you're responsible for following them.

## License

Kairo Client is free software under the [GNU General Public License v3.0](../LICENSE): you can use, study, change and share it,
and anything you share that's built from it has to stay under the same licence, with its source available.
Copyright (C) 2026 Mordsome. It comes with no warranty, as the licence explains.

Third-party parts and what they're licensed under are listed in [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md).

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft. Minecraft is a trademark of
Mojang Synergies AB. Sodium and Fabric are separate projects with their own licences; they are never bundled here.
Kairo isn't affiliated with any other client or mod, and every texture, sound, animation and line of code in it was
made for this project (the two fonts are the exception; see the notices).
