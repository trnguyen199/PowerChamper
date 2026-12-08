# Rebuild the sleek, sharp, compact 3D twin-barrel sci-fi Power Chamber gun and its charge/mode variants.
$ErrorActionPreference = 'Stop'
$resourceRoot = Join-Path $PSScriptRoot '../src/main/resources/assets/powerchamber'
$modelRoot = Join-Path $resourceRoot 'models/item'
$utf8 = [System.Text.UTF8Encoding]::new($false)
$elements = [System.Collections.Generic.List[object]]::new()

function Add-Cuboid($from, $to, $texture, $rotation = $null) {
    $faces = [ordered]@{}
    $dx = [Math]::Min(16.0, [Math]::Max(2.0, [Math]::Round(($to[0] - $from[0]) * 1.4, 1)))
    $dy = [Math]::Min(16.0, [Math]::Max(2.0, [Math]::Round(($to[1] - $from[1]) * 1.4, 1)))
    $dz = [Math]::Min(16.0, [Math]::Max(2.0, [Math]::Round(($to[2] - $from[2]) * 1.1, 1)))
    $faces['north'] = @{ uv = @(0, 0, $dx, $dy); texture = "#$texture" }
    $faces['south'] = @{ uv = @(0, 0, $dx, $dy); texture = "#$texture" }
    $faces['east']  = @{ uv = @(0, 0, $dz, $dy); texture = "#$texture" }
    $faces['west']  = @{ uv = @(0, 0, $dz, $dy); texture = "#$texture" }
    $faces['up']    = @{ uv = @(0, 0, $dx, $dz); texture = "#$texture" }
    $faces['down']  = @{ uv = @(0, 0, $dx, $dz); texture = "#$texture" }
    $elem = [ordered]@{ from = $from; to = $to; faces = $faces }
    if ($null -ne $rotation) {
        $elem['rotation'] = $rotation
    }
    $elements.Add($elem)
}

function Write-Json($path, $value) {
    [IO.File]::WriteAllText($path, ($value | ConvertTo-Json -Depth 30), $utf8)
}

# --- 1. Sleek Upper & Lower Receiver (X: 4.5..11.5, Y: 7.2..12.6, Z: 3..14.5) ---
Add-Cuboid @(4.6, 7.6, 3.0) @(11.4, 12.2, 14.2) 'body'
# Beveled upper armor crown (gives octagonal / tapered silhouette instead of a brick)
Add-Cuboid @(5.3, 12.2, 2.5) @(10.7, 13.0, 13.8) 'armor'
# Lower receiver & magwell chassis
Add-Cuboid @(5.2, 6.4, 4.0) @(10.8, 7.6, 13.4) 'dark'
# Copper accents along receiver seam
Add-Cuboid @(4.45, 9.6, 4.2) @(4.65, 10.4, 13.0) 'copper'
Add-Cuboid @(11.35, 9.6, 4.2) @(11.55, 10.4, 13.0) 'copper'

# --- 2. Ergonomic Angled Pistol Grip & Trigger Guard ---
$gripRot = @{ origin = @(8.0, 6.5, 11.5); axis = 'x'; angle = 22.5 }
Add-Cuboid @(6.5, 2.2, 10.4) @(9.5, 7.0, 13.1) 'dark' $gripRot
Add-Cuboid @(6.35, 3.2, 10.7) @(9.65, 5.8, 12.6) 'armor' $gripRot
Add-Cuboid @(6.3, 1.7, 10.2) @(9.7, 2.3, 13.3) 'metal' $gripRot
# Trigger guard & crisp trigger blade
Add-Cuboid @(7.0, 4.6, 7.0) @(9.0, 5.1, 10.8) 'metal'
Add-Cuboid @(7.0, 5.1, 7.0) @(9.0, 6.5, 7.5) 'metal'
Add-Cuboid @(7.65, 5.2, 8.8) @(8.35, 6.5, 9.4) 'copper'

# --- 3. Skeletonized Tactical Buttstock (Z: 14.2..21.8) ---
# Upper cheek rest beam
Add-Cuboid @(5.6, 10.5, 14.2) @(10.4, 12.1, 20.8) 'stock'
Add-Cuboid @(6.1, 12.1, 15.0) @(9.9, 12.55, 20.2) 'dark'
# Lower stock strut (open skeleton center!)
Add-Cuboid @(6.4, 7.3, 14.2) @(9.6, 8.5, 20.8) 'armor'
# Glowing plasma power cell nestled inside skeleton stock
Add-Cuboid @(6.7, 8.7, 15.2) @(9.3, 10.3, 19.4) 'energy'
Add-Cuboid @(6.5, 8.9, 16.8) @(9.5, 10.1, 17.6) 'dark'
# Contoured rubber buttpad
Add-Cuboid @(5.3, 6.9, 20.8) @(10.7, 12.4, 22.0) 'dark'
Add-Cuboid @(5.5, 7.4, 22.0) @(10.5, 11.9, 22.4) 'armor'

# --- 4. Precision Twin Barrels & Slotted Rail Shroud (Z: -9.5..3.5) ---
foreach ($bx in @(4.7, 8.5)) {
    # Crisp octagonal-style twin barrel (outer + inner chamfer layers)
    Add-Cuboid @($bx, 8.6, -8.8) @(($bx + 2.8), 11.4, 3.2) 'metal'
    Add-Cuboid @(($bx + 0.35), 8.25, -8.5) @(($bx + 2.45), 11.75, 3.0) 'armor'
    # Fluted cooling grooves along outer barrel sides
    Add-Cuboid @(($bx - 0.1), 9.65, -7.2) @(($bx + 2.9), 10.35, -0.5) 'energy'

    # Recessed dark muzzle bore & glowing inner plasma emitter
    Add-Cuboid @(($bx + 0.45), 9.05, -9.05) @(($bx + 2.35), 10.95, -8.8) 'dark'
    Add-Cuboid @(($bx + 0.8), 9.4, -9.12) @(($bx + 2.0), 10.6, -9.02) 'energy'

    # Sharp 4-prong tactical muzzle brake (top/bottom/outer prongs, no bulky brick!)
    Add-Cuboid @(($bx + 0.2), 11.35, -10.2) @(($bx + 2.6), 11.95, -8.3) 'dark'
    Add-Cuboid @(($bx + 0.2), 8.05, -10.2) @(($bx + 2.6), 8.65, -8.3) 'dark'
}
# Outer muzzle brake blades
Add-Cuboid @(4.3, 8.5, -10.2) @(4.85, 11.5, -8.3) 'dark'
Add-Cuboid @(11.15, 8.5, -10.2) @(11.7, 11.5, -8.3) 'dark'
# Central plasma splitter fin between barrels
Add-Cuboid @(7.65, 8.4, -9.6) @(8.35, 11.6, 3.0) 'dark'
Add-Cuboid @(7.8, 9.2, -9.3) @(8.2, 10.8, 2.5) 'energy'

# --- 5. Angular Forend / Under-Barrel Heatsink & Magnetic Coils ---
Add-Cuboid @(4.9, 6.4, -6.5) @(11.1, 8.3, 3.0) 'armor'
Add-Cuboid @(5.4, 5.85, -5.8) @(10.6, 6.4, 2.2) 'dark'
# Sharp copper/metal magnetic accelerator fins along forend
foreach ($fz in @(-5.2, -3.4, -1.6, 0.2)) {
    Add-Cuboid @(4.65, 6.6, $fz) @(11.35, 8.1, ($fz + 0.65)) 'dark'
    Add-Cuboid @(4.75, 7.1, ($fz + 0.15)) @(11.25, 7.6, ($fz + 0.5)) 'copper'
}

# --- 6. Side Reactor Pods with Cooling Ribs (Slimmed down, X: 3.6..12.4) ---
Add-Cuboid @(3.7, 8.4, 5.5) @(4.65, 11.6, 12.2) 'dark'
Add-Cuboid @(11.35, 8.4, 5.5) @(12.3, 11.6, 12.2) 'dark'
# Glowing segmented energy windows on side pods
foreach ($wz in @(6.2, 8.2, 10.2)) {
    Add-Cuboid @(3.55, 9.1, $wz) @(3.75, 10.9, ($wz + 1.3)) 'energy'
    Add-Cuboid @(12.25, 9.1, $wz) @(12.45, 10.9, ($wz + 1.3)) 'energy'
}

# --- 7. Precision Picatinny Top Rail & Holographic Reflex Sight ---
Add-Cuboid @(6.6, 13.0, -7.5) @(9.4, 13.55, 13.2) 'dark'
foreach ($rz in @(-6.8, -5.0, -3.2, -1.4, 0.4, 2.2, 4.0, 11.2, 12.4)) {
    Add-Cuboid @(6.35, 13.55, $rz) @(9.65, 13.9, ($rz + 0.7)) 'metal'
}
# Front low-profile fiber-optic blade sight
Add-Cuboid @(7.3, 13.55, -8.6) @(8.7, 14.6, -7.3) 'dark'
Add-Cuboid @(7.75, 14.5, -8.4) @(8.25, 14.95, -7.6) 'energy'

# Sleek Holographic Reflex Optic (Z: 5.5..10.2) - open window frame!
Add-Cuboid @(6.1, 13.55, 5.5) @(9.9, 14.25, 10.3) 'armor'
# Left & right protective optic hood pillars
Add-Cuboid @(6.1, 14.25, 6.0) @(6.65, 16.2, 9.8) 'dark'
Add-Cuboid @(9.35, 14.25, 6.0) @(9.9, 16.2, 9.8) 'dark'
# Top optic hood arch
Add-Cuboid @(6.1, 15.85, 5.8) @(9.9, 16.4, 10.0) 'dark'
Add-Cuboid @(6.7, 16.4, 6.4) @(9.3, 16.6, 9.4) 'metal'
# Glowing holographic reticle dot floating in center of sight window (visible in 1st person!)
Add-Cuboid @(7.78, 14.85, 7.7) @(8.22, 15.3, 8.1) 'energy'

$base = [ordered]@{
    credit = 'Power Chamber v2 - Compact sharp twin-barrel sci-fi rail-shotgun'
    ambientocclusion = $true
    gui_light = 'side'
    textures = [ordered]@{
        particle = 'minecraft:block/NETHERITE_BLOCK'.ToLower()
        body     = 'minecraft:block/netherite_block'
        armor    = 'minecraft:block/polished_deepslate'
        dark     = 'minecraft:block/black_concrete'
        metal    = 'minecraft:block/lodestone_side'
        copper   = 'minecraft:block/cut_copper'
        stock    = 'minecraft:block/deepslate_tiles'
        energy   = 'minecraft:block/sea_lantern'
    }
    elements = $elements.ToArray()
    display = [ordered]@{
        gui = @{
            rotation = @(26, 138, 0)
            translation = @(-0.5, -0.5, 0)
            scale = @(0.54, 0.54, 0.54)
        }
        ground = @{
            rotation = @(0, 0, 90)
            translation = @(0, 2.5, 0)
            scale = @(0.38, 0.38, 0.38)
        }
        fixed = @{
            rotation = @(0, 90, 0)
            translation = @(0, -0.5, 0)
            scale = @(0.56, 0.56, 0.56)
        }
        firstperson_righthand = @{
            rotation = @(2, 3, 0)
            translation = @(1.35, 0.45, -1.6)
            scale = @(0.46, 0.46, 0.46)
        }
        firstperson_lefthand = @{
            rotation = @(2, -3, 0)
            translation = @(1.35, 0.45, -1.6)
            scale = @(0.46, 0.46, 0.46)
        }
        thirdperson_righthand = @{
            rotation = @(-90, 180, 0)
            translation = @(0, 1.8, 0.8)
            scale = @(0.58, 0.58, 0.58)
        }
        thirdperson_lefthand = @{
            rotation = @(-90, 180, 0)
            translation = @(0, 1.8, 0.8)
            scale = @(0.58, 0.58, 0.58)
        }
    }
}

Write-Json (Join-Path $modelRoot 'power_chamber_base.json') $base
Write-Json (Join-Path $modelRoot 'power_chamber.json') @{
    parent = 'powerchamber:item/power_chamber_base'
    overrides = @(
        @{ predicate = @{ 'powerchamber:charge' = 0.001 }; model = 'powerchamber:item/power_chamber_green' },
        @{ predicate = @{ 'powerchamber:charge' = 0.333 }; model = 'powerchamber:item/power_chamber_gold' },
        @{ predicate = @{ 'powerchamber:charge' = 0.666 }; model = 'powerchamber:item/power_chamber_red' },
        @{ predicate = @{ 'powerchamber:charge' = 1.0 };   model = 'powerchamber:item/power_chamber_charged' }
    )
}

foreach ($variant in @(
    @('green',   'minecraft:block/emerald_block'),
    @('gold',    'minecraft:block/shroomlight'),
    @('red',     'minecraft:block/redstone_block'),
    @('charged', 'minecraft:block/ochre_froglight_top')
)) {
    Write-Json (Join-Path $modelRoot "power_chamber_$($variant[0]).json") @{
        parent = 'powerchamber:item/power_chamber_base'
        textures = @{ energy = $variant[1] }
        display = @{
            thirdperson_righthand = @{ rotation = @(0, 0, 0); translation = @(0, 1.8, 0.8); scale = @(0.58, 0.58, 0.58) }
            thirdperson_lefthand  = @{ rotation = @(0, 0, 0); translation = @(0, 1.8, 0.8); scale = @(0.58, 0.58, 0.58) }
        }
    }
}

$particleRoot = Join-Path $resourceRoot 'particles'
[IO.Directory]::CreateDirectory($particleRoot) | Out-Null
foreach ($color in @('green', 'gold', 'red')) {
    Write-Json (Join-Path $particleRoot "energy_$color.json") @{ textures = @('minecraft:generic_0') }
}
Write-Output "Generated sleek compact 3D Power Chamber ($($elements.Count) detailed cuboids) and charge variants."
