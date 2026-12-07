# Changelog

## 2.0.0

- Now for Minecraft 26.3, 26.1.2, 1.21.1 and 1.20.1 (Fabric and NeoForge, Forge on 1.20.1), rebuilt on the new mod template.
- New settings API for addon mods (`toni.sodiumoptionsapi.api.options.SodiumOptions`): describe your pages, groups and options once and they show up in official Sodium's settings (Sodium 0.8 and newer, Minecraft 1.21.1 and up) and in Sodium 0.5 with Reese's Sodium Options or Embeddium on 1.20.1.
- On Minecraft 1.21.1 and up the mod no longer changes Sodium's settings screen: official Sodium has its own mod list now. The old events (`OptionGUIConstruction`, `OptionPageConstruction`, `OptionGroupConstruction`) and the tab layout are only there on 1.20.1.
- 1.20.1 limits: buttons that open a screen are left out, and group names are not shown.
- On 1.20.1 Fabric, Sodium 0.5 and Reese's Sodium Options are now listed as required mods (they always were needed), and the mod is client-only there.
- The mod id is now `sodium_options_api` (was `sodiumoptionsapi`): official Sodium marks the old id as incompatible. Mods that depend on this one need the new id in their metadata.
