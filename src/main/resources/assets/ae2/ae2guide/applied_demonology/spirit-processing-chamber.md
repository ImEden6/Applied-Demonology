---
navigation:
  parent: applied_demonology/applied-demonology-index.md
  title: Spirit Processing Chamber
  icon: applied_demonology:spirit_processing_chamber
  position: 30
item_ids:
  - applied_demonology:spirit_processing_chamber
---

# Spirit Processing Chamber

<ItemImage id="applied_demonology:spirit_processing_chamber" scale="4" />

An ME-compatible processing machine (like a Molecular Assembler) housing a **Bound Spirit**. Place adjacent to an AE2 Pattern Provider and bind a spirit with a Soul Gem.

## Supported Recipes

On each pushed pattern, the chamber automatically picks the matching Occultism recipe by output across:
- **Crushing** (honors `minTier`/`maxTier`, speed, and bonus output multiplier)
- **Crystallizing** (honors `minTier`/`maxTier`, speed, and bonus output multiplier)
- **Smelting**
- **Spirit Fire**

Each chamber runs one active job at a time while drawing AE power and building Binding Strain. Finished outputs return directly to the pushing Pattern Provider or ME network, and are held safely inside if full. On Breach, the active job pauses non-destructively until repaired with a **Pact Seal**.
