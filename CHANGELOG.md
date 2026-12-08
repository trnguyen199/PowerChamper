# Changelog

All notable changes to **Power Chamber** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.5.0] - 2026-12-08

### Added
- **Survival Crafting & 6-Tier Power Core Progression**:
  - New Survival recipe for **Level 1 Power Chamber** using Copper Blocks, Amethyst Shard, Blaze Rod, Netherite Scrap, and Ancient Debris.
  - Added 5 3D **Power Core** items (`power_core_mk2` through `power_core_mk6`) scaling from Diamond/Redstone up to Nether Star & Echo Shards.
  - Added sequential upgrade support in both the **Smithing Table** and **Crafting Table** (preserves custom item names and selected firing mode).
- **Thermal Overheat Mechanic**:
  - Added dynamic weapon heat tracking (`heat`, `overheat_until` data components) and live HUD heat gauge replacing traditional ammunition.
  - High-level continuous shots trigger a configurable 5–10s thermal cooldown lockout with venting smoke effects.
- **4 Switchable Tactical Firing Modes** (cycle via **`R`** keybind, **`Shift + Right-Click`**, or `/powerchamber mode`):
  - **Destruction Sphere**: Classic terrain-annihilating Euclidean spherical blast.
  - **Railgun Beam**: Long-range piercing energy beam hitting multiple targets in a line with zero block damage.
  - **Shockwave Repulsor**: Fast 1.5-second charge radial knockback blast + shooter **Rocket Jump** impulse.
  - **Gravity Singularity**: Cryo-vortex projectile that freezes and pulls nearby mobs & items inward before imploding.
- **Enhanced Game Feel & 3-Stage Charge Visuals**:
  - Redesigned the 3D **Power Chamber** model (`72` sharp beveled cuboids, holographic reflex sight, angled grip, skeletonized plasma stock) with a ~30% more compact first-person and third-person footprint.
  - Split charging into 3 distinct audiovisual stages: gathering motes (`0–33%`), glowing barrel + rising turbine whine (`33–66%`), and snapping electric arcs + pulsing screen-edge warning (`66–100%`).
  - Added heavy Level 5–6 physical recoil, distance-attenuated **Camera Shake**, and self-cleaning smoldering Magma/Fire crater remnants.
- **Configuration GUI, JSON & Admin Commands**:
  - Added `config/powerchamber.json` and an in-game **Power Chamber Configuration Screen** (default keybind **`O`**) to toggle block destruction, adjust max charge duration (`3–15s`), cap `maxBlocksPerTick` for low-end PCs, and tune overheat/shake options.
  - Added `/powerchamber config` and `/powerchamber mode` subcommands alongside `/powerchamber level`.
  - Added Official Mod Icon (`assets/powerchamber/icon.png`), full English (`en_us`) and Vietnamese (`vi_vn`) localizations, and expanded the automated Fabric GameTest suite to **34 passing tests**.
