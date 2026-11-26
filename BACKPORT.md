# NeoForge 1.21.1 backport

This folder builds Primal Artifice 0.5.0 for Minecraft 1.21.1 (NeoForge 21.1, Thaumaturge 1.1.0 for 1.21.1).
It starts from the 26.1.2 code at commit 36a08bb (0.4.1) plus the 0.4.2 plate textures, licence file and mod list logo, and keeps all of its content, data and art. 0.5.0 adds the Accretion machines from the 26.1.2 code at 693cf05 and moves to GPL-3.

## Cuts and changes

- Removed `LegacyIds`. It remapped ids from older 26.1.2 worlds, and no 1.21.1 world has them.
- Removed `src/selftest`, which was a dev-only test source set.
- The Alkimium Centrifuge checks a neighbour through Thaumaturge's essentia conduit API (`releasesOn`) instead of comparing suction values.
- The Alkimium Goggles are an armor helmet with an armor layer texture (`textures/models/armor/alkimium_goggles_layer_1.png`) instead of an equippable item with an equipment asset.
- Connected glass is a block model geometry loader (`"loader": "primalartifice:connected"` in `models/block/glass_*_connected.json`) instead of a block state model type.
- The hungry chest renderer mixin swaps the chest material with a MixinExtras expression hook. Starving Chest items are drawn by a block entity item renderer.
- Flawless mirror items switch to their open model through an item property (`primalartifice:linked`) instead of a component condition.
- Item models live in `models/item` with overrides, since 1.21.1 has no `items/` item definitions. The Mirrored Jar and Alkimium Centrifuge items show the block model.
- Experience orbs are changed through an accessor mixin, since 1.21.1 has no public setter for their value.
- The mirrored jar pool saves as `primalartifice_mirrored_jars`.
- Recipes use 1.21.1 ingredient objects (`{"item": ...}`, `{"tag": ...}`, `neoforge:components`).
- Accretion data, tags, lang and assets are converted from the 26.1.2 files by `tools/port_accretion.py`. Run it again after the 26.1.2 accretion data changes.
- Accretion machines reach tubes and jars through Thaumaturge's essentia conduit API (`releasesOn`, `extract`, `insert`) and register the conduit capability too.
- Machine item models are `neoforge:composite` models of the block and its rotor. The rotor is a standalone block model drawn by the block entity renderer.
- The Fortified Jar's textures come from its block model (parent `thaumaturge:block/jar_normal`), and its capacity from an override of `capacity()`. Its item is drawn by Thaumaturge's jar item renderer.
- Crystal Water uses client fluid type extensions with the plain still texture. The 4-block still repeat of 26.1.2 is left out, since no 4x4 still sprites ship.
- Machines and the Crystal Lamp render as cutout and Crystal Water as translucent through `ItemBlockRenderTypes`.
- The tuning reload listener is a `SimpleJsonResourceReloadListener` added on `AddReloadListenerEvent`.
