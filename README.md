# Xenon

Xenon is a client side Fabric mod that makes crowds of players cheap to draw.

Minecraft gives every player skin its own texture, and every distinct texture forces a separate draw call. A crowd of fifty players means fifty draw calls that can't batch together. Xenon cuts that cost with distance based detail reduction and nametag culling, both on by default, plus an optional skin atlasing mode that packs every skin into one shared texture so a whole crowd draws in far fewer calls.

Works alongside Sodium, Iris, and Entity Culling. Minecraft 1.21.5 to 1.21.8, Fabric, client only.

## Performance

Test machine: Intel Core Ultra 9 285H, Intel Arc 140T Graphics, 32GB LPDDR5X RAM, on battery saver power mode, 640x480 window.

| Players | Vanilla fps | Xenon fps |
|---:|---:|---:|
| 25 | 122 | 173 |
| 50 | 75 | 89 |
| 100 | 51 | 124 |
| 200 | 37 | 57 |

These are medians across repeated runs. Battery saver mode causes some noise between runs, so treat these numbers as a solid direction rather than exact figures. The gain gets bigger as the crowd grows, since that is where draw calls pile up fastest.

## What it does

- Outer skin layer, armor trim, cape and elytra, and held or worn items lose detail past a set distance
- Nametags stop rendering past 32 blocks
- Skin atlasing, off by default, packs every player skin into one texture to cut draw calls further. It is tested and working, just not yet proven on a live server, so try it and turn it off if anything looks wrong

Nothing changes within 16 blocks, so nearby players always look normal.

## Setup

All settings live in `config/xenon.json`. Every feature is its own toggle, so if one causes trouble you can turn just that one off. If you have Mod Menu installed, Xenon adds a config screen there too.

Useful commands: `/xenon status`, `/xenon toggle`, `/xenon reload`, `/xenon hud`.

## Compatibility

No conflict with Sodium, Lithium, FerriteCore, ModernFix, Entity Culling, or ImmediatelyFast.

Xenon checks for a handful of mods that conflict with specific features, 3D Skin Layers, Entity Texture Features, Entity Model Features, and Iris or Oculus, and quietly turns off just the conflicting feature instead of the whole mod.
