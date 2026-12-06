---
navigation:
  parent: applied_demonology/applied-demonology-index.md
  title: Strain, Stabilizers & Tools
  icon: applied_demonology:pact_stabilizer
  position: 40
item_ids:
  - applied_demonology:pact_stabilizer
  - applied_demonology:pact_terminal
  - applied_demonology:pact_monitor
  - applied_demonology:pact_seal
  - applied_demonology:pact_wand
---

# Binding Strain, Stabilizers & Tools

Binding Strain rises while a Bound Spirit machine is actively working and decays when idle:
- **Calm (0–49%)**: Normal operation.
- **Strained (50–74%)**: Pulsing runes and low hum.
- **Critical (75–99%)**: Red-white cracks, sparks, and warning chimes.
- **Breach (100%)**: Glass shatters and the pact snaps.

## Pact Stabilizer

<ItemImage id="applied_demonology:pact_stabilizer" scale="3" />

Connect to your ME network next to any Bound Spirit machine to continuously drain Binding Strain using AE power. Multiple stabilizers stack across adjacent faces.

## Monitoring & Automation

<Row>
  <ItemImage id="applied_demonology:pact_terminal" scale="3" />
  <ItemImage id="applied_demonology:pact_monitor" scale="3" />
  <ItemImage id="applied_demonology:pact_wand" scale="3" />
  <ItemImage id="applied_demonology:pact_seal" scale="3" />
</Row>

- **Pact Wand**: Right-click a Bound Spirit machine, Crafting CPU, or Ritual Pattern Provider to store it, then right-click a **Pact Monitor** to link them. Holding a wand linked to a Ritual Pattern Provider highlights its surrounding Sacrificial Bowls.
- **Pact Terminal**: Cable-mounted network overview terminal showing every Crafting CPU (with per-spirit tier chips), Spirit Processing Chamber, and Ritual Pattern Provider on the ME network. Click any entry to highlight its block in-world.
- **Pact Monitor**: Cable-mounted display panel showing bound spirit, strain band/bar, and Breach status.
- **Pact Seal**: Vents `50%` Binding Strain on an intact machine. On a Breached machine, repairs the glass in-place and recalls its escaped spirit if still alive nearby.

<RecipeFor id="applied_demonology:pact_seal" />
<RecipeFor id="applied_demonology:pact_wand" />
<RecipeFor id="applied_demonology:pact_terminal" />
<RecipeFor id="applied_demonology:pact_monitor" />
