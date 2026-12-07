# Changelog

## 2.0.0

- Now for Minecraft 26.3, 26.1.2, 1.21.1 and 1.20.1 (Fabric and NeoForge, Forge on 1.20.1), rebuilt on the new mod template.
- Packets (`ToniPacket`) use each loader's own networking: Forge and NeoForge no longer need a bundled Forgified Fabric API.
- Fixed an issue with loading on newer versions of Forge/NeoForge (#2).
- Added new string config options to `ConfigBase` (`s(...)` for a string, `list(...)` for a list of strings).
- `ConfigBase` no longer uses the Forge / NeoForge config system, and Forge Config API Port is no longer needed on Fabric. TxniLib reads and writes the `.toml` files itself, the same way on every loader. Existing config files keep working.
- Changes for mods that use `ConfigBase`: load a config with `ConfigBase.register(modId, ConfigType.COMMON, MyConfig::new)` instead of building a spec and registering it with the loader. The `specification` field is gone, `registerAll` takes a `ConfigBase.Spec`, and `CValue` has one type parameter. The config classes themselves (`i(...)`, `b(...)`, `group(...)`, `nested(...)`, `get()`, `set()`) are unchanged. After `set(...)`, call `save()` on the config.
- Limits of the new config files: a server config is one file in the `config` folder and is not sent to clients, files are not reloaded on their own when edited (`reload()` does it), and NeoForge's built-in config screen does not list them.
- Fabric needs Fabric API installed (for packets).
