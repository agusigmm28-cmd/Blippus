# Blippus Hosting (Forge 1.20.1, MinePreggo addon)

Adds the **Pre-hosting Blip**. A female MinePreggo player who eats it becomes a Mudder and hosts
one Blip for 30 Minecraft days (configurable). Symptoms build up month by month (six months of
five days each) and a baby Blip is born at the end.

## Status: NOT COMPILED OR TESTED
The build servers (Forge Maven, Maven Central, Mojang) were unreachable from where this was written,
so the code has only been syntax-checked. Expect a few small compile errors on first build.

## Build
1. Install JDK 17.
2. In this folder run `./gradlew build` (or `gradle build` if you have no wrapper; run `gradle wrapper` once first).
3. Put `build/libs/blippus-hosting-0.1.0.jar` and your MinePreggo jar (1.3.9) in the `mods` folder of a Forge 47.x client.

## Try it
- `/give @s blippus:pre_hosting_blip`, then eat it.
- `/blippus status|start|cancel <player>` and `/blippus advance <player> <days>` (op only) skip the 30-day wait.
- Config: `config/blippus-common.toml` (hosting days, female-only, MinePreggo effects on/off, symptom frequency).

## Rules implemented
- Only a female player can host (read from MinePreggo's saved player data; see caveat below).
- One Blip at a time per Mudder.
- Symptoms: mild queasiness (months 2-3), Blip movement and chirps (3-6), hunger (4-6),
  stomach heaviness (5-6), stomach-pressure waves in the last half day. No depression or
  pre-eclampsia-style effects, since the species notes say hormonal disruption is lower.
- Dying while hosting ends it and the Blip is lost (a Totem of Undying saves it). Turn this off with `loseOnDeath = false` in the config.
- Exchanger drain: small extra hunger each month from month 2.
- Hosting shows a belly on the player that grows from nothing to full size over the hosting time (other players see it too: the server tells nearby clients how far along each Mudder is).
- A baby Blip whose Mudder is more than 10 blocks away (or offline) peeps loudly every 2 seconds and shows a crying face with tears. It calms down once she is back within 8 blocks. Babies without an owner never cry.
- Baby Blips fall asleep at night (closed eyes, drooped head). Getting hurt wakes them; they drift off again 10 to 20 seconds later if it is still night. They wake at dawn, or if their Mudder walks away and they start crying.
- Baby Blips are helpless newborns: they cannot walk or jump, they sit where they are put and chirp when their Mudder is near. Right-click one with an empty hand to hold it (it becomes an item), right-click again to put it down.
- The Pre-hosting Blip item is drawn as a much smaller, paler Blip than the newborn.
- Birth spawns a tamed baby Blip that follows its Mudder. Colors: light green most common, then
  other greens, blue, pink, and rare purple. Newborn size is about 50 cm.
- Symptoms use plain Minecraft effects. MinePreggo effects can be allowed by name in the config (`minepreggoEffectWhitelist`), but they are off by default because MinePreggo's craving and labor effects are tied to its own pregnancy data.

## Known gaps
- Gender check is a best guess from the obfuscated jar. If it wrongly blocks or allows players, set
  `requireFemale = false` and tell me what your player data looks like.
- The baby model and textures follow the reference image (big round head, half-moon eyes, tiny smile, diaper, no nose/ears/tail) but are simple blocky approximations. Sounds are vanilla placeholders. The newborn is not blind for a week and does not grow up.
- No recipe for the item yet; it is available from the creative tab and `/give`.
- Only players can host (not MinePreggo's female mobs).

## Belly shields (MinePreggo)
While hosting, MinePreggo's belly shields (P5-P10) can be right-clicked to equip. Only the size matching the current hosting stage works; it pops off when the belly outgrows it. Config `shieldStartPercents` (default 35,50,62,74,86,96) sets when each size starts to fit. `/blippus shield <player>` shows the size needed now.

## v0.7.0
- Shields: only MinePreggo's P5 shield fits (config `shieldP5StartPercent`, default 70).
- Permanent Slowness I from day 20 until birth.
- Labor: at the end of hosting you cannot move and must click 200 times to give birth. `/blippus birth <player>` forces it.
- Rare lactation (20-30 s) from month 3, using MinePreggo's Lactation effect (`useMinepreggoLactation`).
- Belly jiggles and kicks (fetal movement).
- No menstruation while hosting; a definite male gender reading ends hosting.
- The Scientific Illager sells the Pre-hosting Blip (24 emeralds, 3 uses).
- Mod icon (logo.png).
