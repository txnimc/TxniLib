# Changelog

## 2.0.0

- Now for Minecraft 26.3, 26.1.2, 1.21.1 and 1.20.1 (Fabric and NeoForge, Forge on 1.20.1), rebuilt on the new mod template.
- Packets (`ToniPacket`) use each loader's own networking: Forge and NeoForge no longer need a bundled Forgified Fabric API.
- Fixed an issue with loading on newer versions of Forge/NeoForge (#2).
- Added new string config options to `ConfigBase` (`s(...)` for a string, `list(...)` for a list of strings).
- Fabric needs Fabric API and Forge Config API Port installed.
