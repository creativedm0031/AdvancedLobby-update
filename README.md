# AdvancedLobby-update

Uptake of the [AdvancedLobby](https://github.com/cyne79/AdvancedLobby) plugin for current Minecraft versions.

* **Original author:** cyne ([cyne79/AdvancedLobby](https://github.com/cyne79/AdvancedLobby))
* **Updated for Minecraft 1.17 – 26.3 by:** CreativeDM
* **Server selector (BungeeCord/Velocity) by:** CodeNameJessica

Current version: **2.3.1**

## Supported versions

One jar for **Minecraft 1.17 – 26.3** (Spigot / Paper and forks, Bukkit).

| Minecraft | Java |
|---|---|
| 1.17 | 16+ |
| 1.18 – 1.20.4 | 17+ |
| 1.20.5 – 1.21.x | 21+ |
| 26.x | 25 |

Tested on Paper 1.17.1, 1.18.2, 1.19.4, 1.20.4, 1.20.6, 1.21.1, 1.21.4, 1.21.10, 26.2 and 26.3.
Legacy versions (1.8 – 1.16) are not supported – use the original plugin for those.

## Download

Prebuilt jars are available on the [Releases page](https://github.com/creativedm0031/AdvancedLobby-update/releases).

## Building

```bash
mvn clean package
```

The plugin jar is created at `target/AdvancedLobby-<version>-1.17-26.3.jar`.

The plugin is compiled against the oldest supported API (`spigot-api 1.17.1`, Java 16). API that only exists
in newer versions (player profiles, renamed attributes/item flags/particles, sound registry) is resolved at
runtime in `crossversion/VCompat`, `VParticle` and `AdvancedLobby#getSound`.

## Releasing

1. Bump `<version>` in `pom.xml`
2. Merge to `main`
3. GitHub Actions builds the jar and creates the release `v<version>` automatically if it does not exist yet (`.github/workflows/release.yml`)

## Changes in 2.3.1

* The update check now looks for updates of this resource (instead of the original plugin) and links to it
* Update check: version strings like "v2.3" are recognized correctly

## Changes in 2.3

* Live player counts in the teleporter: use `%online%` in the display name or lore of an item with `server:`
  (settings: `inventories.teleporter.player_count`)
* Automatic config update: settings that are new in an update are added to existing `config.yml`, `messages.yml`
  and `sounds.yml` files, including their comments. A backup (`config-backup-before-v2.3.yml`) is created first.
  On 1.17 – 1.18 the new settings use their default values without changing the file.

## Changes in 2.2

* New teleporter option `server: '<name>'`: sends the player to another server of the BungeeCord/Velocity network
  (contributed by CodeNameJessica). On Velocity, `bungee-plugin-message-channel` must be `true`.
* Teleporter items are identified by their slot, so two items with the same material no longer trigger both destinations

## Changes in 2.1

* Support for Minecraft **1.17 – 26.3** in a single jar (compiled for Java 16, `api-version: '1.17'`)
* Version-independent handling of max health attribute, item flags, skull textures and particle names

## Changes in 2.0.1

* Fixed a NullPointerException on player join on Paper servers

## Changes in 2.0 (compared to the original 1.2)

* Ported to Minecraft 26.3
* Removed all NMS / CraftBukkit reflection (did not work anymore since the server packages are no longer versioned):
  * Titles, action bar and tab list header/footer now use the Bukkit/Spigot API
  * Particles use `Player#spawnParticle`; legacy particle names (e.g. `SPELL_WITCH`, `EXPLOSION_LARGE`, `VILLAGER_HAPPY`) are mapped to the new names automatically
  * Custom skull textures use the `PlayerProfile` API instead of authlib (authlib dependency removed)
* Sounds are resolved by constant name (`ENTITY_PLAYER_LEVELUP`) or namespaced key (`minecraft:entity.player.levelup`); volume/pitch may now be decimals
* Replaced removed/deprecated API: `ItemFlag.HIDE_POTION_EFFECTS`, `PlayerPickupItemEvent`, `setMaxHealth`, `get/setItemInHand`, `hide/showPlayer(Player)`
* Update check runs asynchronously and no longer crashes without an internet connection
