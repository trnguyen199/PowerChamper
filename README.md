<div align="center">

<img src="exports/power-chamber/power-chamber-logo-banner.png" alt="Power Chamber Banner" width="820"/>

# ⚡ Power Chamber

**A Sci-Fi Twin-Barrel Energy Rail-Shotgun with Survival Power Core Progression, 4 Tactical Firing Modes, Thermal Overheat & Server-Friendly Spherical Annihilation.**

[![Minecraft Version](https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=for-the-badge&logo=minecraft&logoColor=white)](https://www.minecraft.net/)
[![Mod Loader](https://img.shields.io/badge/Mod%20Loader-Fabric-DBD0B4?style=for-the-badge&logo=fabric&logoColor=222222)](https://fabricmc.net/)
[![License](https://img.shields.io/badge/License-MIT-3B82F6?style=for-the-badge)](LICENSE)
[![CurseForge Downloads](https://img.shields.io/curseforge/dt/[CURSEFORGE_SLUG]?style=for-the-badge&logo=curseforge&logoColor=white&color=F16436&label=CurseForge)](https://www.curseforge.com/minecraft/mc-mods/[CURSEFORGE_SLUG])
[![Discord](https://img.shields.io/badge/Discord-Join%20Community-5865F2?style=for-the-badge&logo=discord&logoColor=white)](https://discord.gg/your-invite-code)

</div>

---

## 📖 Overview

**Power Chamber** (`powerchamber`) adds a compact, razor-sharp 3D twin-barrel sci-fi rail-shotgun engineered for both **Survival progression** and **cataclysmic sandbox destruction**.

Instead of burning ammunition, Power Chamber runs on an internal **Thermal Plasma Core** with **6 upgradeable tiers**, **4 switchable firing modes**, **3-stage visual/audio charging**, dynamic **camera shake & recoil**, and a **time-budgeted server blast engine** that carves mathematically round spheres up to **320 blocks wide** without crashing your server or flooding the world with block drops.

---

## ✨ Key Features

### 🛠️ 1. Survival Crafting & Power Core Upgrades (Levels 1 → 6)
* **Craft Level 1 in Survival**: Built from mid-to-late game vanilla materials (*Copper Blocks, Amethyst Shard, Blaze Rod, Netherite Scrap, and Ancient Debris*).
* **5 Progressive Power Cores (`Mk.II` → `Mk.VI`)**: Upgrade your weapon sequentially in a **Smithing Table** or **Crafting Table** while keeping custom names and active firing modes:
  * **Mk.II & Mk.III**: *Diamond, Redstone, Copper Block, Amethyst, Blaze Rod*
  * **Mk.IV & Mk.V**: *Netherite Ingot, Eye of Ender, Diamond Block, Redstone Block*
  * **Mk.VI (Apex Tier)**: *Nether Star, Echo Shard, Netherite Ingot, Eye of Ender*
* **Thermal Overheat System**: Continuous high-tier firing raises weapon heat (displayed live on your HUD). Reaching **100% Heat** vents smoke and triggers a temporary **5–10s thermal lockout**, rewarding rhythmic shot pacing over blind spam.

| Gun Level | Partial Charge (`< 9s`) | Full Charge (`9s+` Max Power) | Core Required |
| :---: | :---: | :---: | :--- |
| **Level 1** *(Crafted)* | `5 → 20` blocks | **50 blocks** *(100m diameter)* | Base Recipe |
| **Level 2** | `5 → 25` blocks | **60 blocks** *(120m diameter)* | `Power Core Mk.II` |
| **Level 3** | `5 → 30` blocks | **80 blocks** *(160m diameter)* | `Power Core Mk.III` |
| **Level 4** *(Creative Default)* | `5 → 30` blocks | **100 blocks** *(200m diameter)* | `Power Core Mk.IV` |
| **Level 5** | `5 → 40` blocks | **130 blocks** *(260m diameter)* | `Power Core Mk.V` |
| **Level 6** *(Max)* | `5 → 50` blocks | **160 blocks** *(320m diameter)* | `Power Core Mk.VI` |

### 🎯 2. Four Tactical Firing Modes
Press **`R`** (rebindable) or **`Shift + Right-Click`** to cycle modes on the fly:
1. 🔴 **Destruction Sphere** *(Default)* — True Euclidean spherical blast that vaporizes terrain, fluids, and living targets inside the radius while sparing Bedrock and Creative/Spectator players.
2. 🩵 **Railgun Beam** — Fires a high-velocity hitscan piercing beam up to 300m+ through multiple lined-up bosses/mobs while **never breaking blocks** (base-friendly!).
3. 🟠 **Shockwave Repulsor** — Fast **1.5-second** charge that blasts surrounding hordes backward and applies reverse impulse for high-altitude **Rocket Jumps**.
4. 🟣 **Gravity Singularity** — Anchors a cryo-gravity vortex on impact that **freezes and pulls mobs & items inward** before imploding at peak charge.

### 💥 3. Next-Level "Game Feel" & Visual Effects
* **3-Stage Progressive Charge**:
  * **Stage 1 (`0–33%`)**: Emerald energy motes spiral gently into the twin muzzles.
  * **Stage 2 (`33–66%`)**: Cyan/crimson barrel aura ignites with a rising turbine whine.
  * **Stage 3 (`66–100%`)**: Jagged electric lightning arcs snap across the barrel while screen edges pulse and tremble as a max-power warning, paired with smooth `18%` first-person FOV zoom.
* **Heavy Recoil & Distance-Attenuated Camera Shake**: Level 5–6 shots physically knock the shooter back and shake nearby players' cameras based on blast proximity.
* **Smoldering Crater Remnants**: Level 5–6 blasts leave temporary glowing magma, flames, and rising smoke plumes along the crater rim that clean themselves up automatically.

### ⚙️ 4. Built-In In-Game Config GUI & TPS Protection
* Press **`O`** in-game to open the native **Power Chamber Configuration Screen** (or edit `config/powerchamber.json` / run `/powerchamber config`):
  * Toggle **Terrain Block Destruction** (`ON` / `OFF`) to protect adventure maps or servers.
  * Adjust **Max Charge Duration** (`3s` – `15s`, default `9s`).
  * Tune **Max Blocks Processed / Tick** (`512` – `65,536`, default `32,768` with a strict `6ms` per-tick server time budget) so even low-end PCs stay smooth during Level 6 blasts.
  * Toggle **Thermal Overheat**, lockout duration (`5s` – `10s`), **Camera Shake**, and **Crater Remnants**.

---

## 🖼️ Showcase & Media

<!-- Replace or add your own gameplay GIFs / YouTube video links below -->
<div align="center">
  <img src="exports/power-chamber/01-new-gun-first-person.png" alt="First-Person Compact 3D Model" width="48%"/>
  <img src="exports/power-chamber/05-stage3-lightning-warning.png" alt="Stage 3 Lightning & Edge Warning" width="48%"/>
  <br/>
  <img src="exports/power-chamber/09-railgun-piercing-beam.png" alt="Railgun Piercing Beam Mode" width="48%"/>
  <img src="exports/power-chamber/11-power-cores-showcase.png" alt="Survival Power Cores & Smithing Upgrades" width="48%"/>
  <br/>
  <img src="exports/power-chamber/10-config-screen.png" alt="In-Game Configuration GUI" width="48%"/>
  <img src="exports/power-chamber/12-crater-magma-remnants.png" alt="Euclidean Spherical Crater" width="48%"/>
</div>

> 💡 *Tip for CurseForge / Modrinth pages: You can also embed a 10-second `.gif` of the 9-second charge & shockwave blast right above this gallery!*

---

## 📥 Installation

### Requirements
* **Minecraft Java Edition**: `1.21.1`
* **Java**: `Java 21` or newer
* **Mod Loader**: [Fabric Loader](https://fabricmc.net/use/installer/) `>= 0.16.5`
* **Required Dependency**: [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) (`0.107.0+1.21.1` or newer)

### Steps
1. Install **Fabric Loader `0.16.5+`** for Minecraft `1.21.1`.
2. Download **Fabric API** and **`Power-Chamber-1.21.1-1.5.0.jar`**.
3. Drop both `.jar` files into your `.minecraft/mods` folder (install on **both client and server** for multiplayer).
4. Launch the game! Craft the Level 1 **Power Chamber** in Survival, find it in the **Combat** Creative tab, or run `/give @s powerchamber:power_chamber`.

---

## 🛠️ Building from Source

Clone the repository and build with the included Gradle Wrapper (requires **JDK 21**):

```bash
git clone https://github.com/trnguyen199/PowerChamper.git
cd PowerChamper

# Build the release mod JAR (output in build/libs/)
./gradlew build

# (Optional) Run all 34 automated server GameTests
./gradlew runGametest
```

> On Windows PowerShell / CMD, replace `./gradlew` with `.\gradlew.bat`.

---

## 📜 Commands (Operator Permission Level 2)

```mcfunction
/powerchamber level                  # Check current gun level & blast radii
/powerchamber level <1-6> [player]   # Set held gun level
/powerchamber mode [modeName]        # Cycle or set firing mode
/powerchamber config                 # View active server configuration
/powerchamber config destroyBlocks <true|false>
/powerchamber config maxChargeSeconds <3-15>
/powerchamber config maxBlocksPerTick <512-131072>
/powerchamber config reload          # Reload config/powerchamber.json
```

---

## 📄 License

Distributed under the **MIT License**. See [`LICENSE`](LICENSE) for full details.
