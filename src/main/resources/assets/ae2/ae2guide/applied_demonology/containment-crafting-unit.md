---
navigation:
  parent: applied_demonology/applied-demonology-index.md
  title: Spirit Containment Crafting Unit
  icon: applied_demonology:containment_crafting_unit
  position: 10
item_ids:
  - applied_demonology:containment_crafting_unit
---

# Spirit Containment Crafting Unit

<ItemImage id="applied_demonology:containment_crafting_unit" scale="4" />

An AE2 Crafting CPU co-processor powered by a **Bound Spirit**. Right-click with a filled Occultism Soul Gem to bind a spirit, or an empty Soul Gem to extract it. Breaking or wrenching the block keeps the bound spirit (and breached state) stored on the item.

## Default Tier Scaling

| Tier | Threads | Strain Rate | Input Refund | Bonus Output | Hostile Breach |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Foliot | 2 | 0.5x | 5% | 1.0x | No |
| Djinni | 4 | 1.0x | 10% | 1.5x | Yes |
| Afrit | 8 | 2.0x | 15% | 2.0x | Yes |
| Marid | 16 | 3.5x | 25% | 3.0x | Yes |

Bonus outputs only roll on crafting patterns, the ones a Molecular Assembler runs. A 3.0x Marid gives 2 extra of every item the craft makes. Refunds roll on any pattern. Neither one rolls when the result can be crafted straight back into one of its inputs, like ingots and blocks, or when an input or output is in the `applied_demonology:no_spirit_bonus` item tag. Each job caps out at `maxRefundsPerJob` refunds and `maxBonusPerJob` bonus items.

All bound units inside the same Crafting CPU accrue Binding Strain uniformly at the average of their tier multipliers. On Breach, the unit drops to 0 threads so the CPU finishes its active job at reduced speed instead of canceling it.
