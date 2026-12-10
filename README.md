# Applied Demonology

Minecraft 1.21.1 NeoForge addon bridging **Applied Energistics 2** and **Occultism**. Tamed Occultism spirits act as volatile bound hardware inside your ME network: stronger tiers run faster and grant more threads or bonus outputs, but build **Binding Strain** under sustained work and can **Breach** if left unchecked.

No custom GUIs. Everything runs through standard AE2 screens, in-world displays, Jade, and your Pact tools.

## Machines

Core machines are forged through Occultism **Binding Rituals** (see Occultism's Dictionary of Spirits or AE2's Guidebook in-game).

- **Spirit Containment Crafting Unit**: AE2 Crafting CPU co-processor housing a **Bound Spirit** (Foliot, Djinni, Afrit, or Marid) inserted with a Soul Gem. Scales crafting threads, input refunds, and bonus outputs on crafting patterns by tier. Recipes that craft straight back into their input (ingots and blocks) get no refunds or bonus, and packs can add more to the `applied_demonology:no_spirit_bonus` item tag. All bound units in a Crafting CPU share uniform cluster strain.
- **Ritual Pattern Provider** (Tier 1 / **Iesnium** Tier 2 / **Eldritch** Tier 3): Replaces the Golden Sacrificial Bowl at the center of any Occultism pentacle, with ME cable connected underneath. Reads the live pentacle, fills surrounding Sacrificial Bowls, matches bound `Book of Binding` items regardless of spirit name, and returns ritual outputs straight to ME. Higher tiers run rituals at `2.0x` and `4.0x` speed.
- **Spirit Processing Chamber**: Place next to an AE2 Pattern Provider and bind a spirit. Automatically matches pushed patterns against Occultism **Crushing**, **Crystallizing**, **Smelting**, and **Spirit Fire** recipes by output, honoring Occultism tier limits, speed, and bonus multipliers. Holds finished outputs safely if storage is full.
- **Pact Stabilizer**: Connect to ME power next to any Bound Spirit machine to continuously vent **Binding Strain**. Stacks across adjacent faces with no consumable fuel.

## Binding Strain & Breach

- **Calm (0–49%)**: Normal operation.
- **Strained (50–74%)**: Pulsing runes and low hum.
- **Critical (75–99%)**: Glowing cracks, sparks, and warning chimes.
- **Breach (100%)**: Containment glass shatters. Crafting Units drop to 0 threads (finishing the active job slower instead of canceling); Processing Chambers pause non-destructively. Foliots break free peacefully by default; Djinni, Afrit, and Marid spawn hostile.

Breaking or AE2-wrenching a containment machine preserves its bound spirit and breached state on the item.

## Parts & Tools

Crafted on a regular Crafting Table:

- **Pact Seal** (stack 64): Vents `50%` Binding Strain on an intact machine, or repairs a Breached machine in-place and recalls its escaped spirit if still alive nearby.
- **Pact Wand**: Links a Bound Spirit machine or Crafting CPU to a Pact Monitor. Linking it to a Ritual Pattern Provider highlights its discovered Sacrificial Bowls while held.
- **Pact Terminal**: Cable-mounted overview terminal showing every Bound Spirit Crafting CPU (grouped with per-spirit tier chips), Spirit Processing Chamber, and Ritual Pattern Provider on the ME network, with click-to-highlight.
- **Pact Monitor**: Cable-mounted display panel showing bound spirit, Binding Strain band/bar, and Breach status in-world.

## Requirements & Compatibility

- **Minecraft**: 1.21.1 (NeoForge)
- **Required**: Applied Energistics 2 (`19.2+`), Occultism (`1.200+`)
- **Optional**: Jade, EMI, Sodium + Iris (custom shaders fall back cleanly under shaderpacks with zero shadow-pass artifacts)
- Every strain rate, tier multiplier, breach toggle, stabilizer rate, and ritual speed is configurable in `applied_demonology-server.toml`.

## License

Code is MIT. Textures, models, sounds and the rest of `src/main/resources/assets/` (shaders aside) are All Rights Reserved. See `LICENSE`.
