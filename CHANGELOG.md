# Changelog

## License

This project is licensed under the **GNU General Public License v3.0** (see `LICENSE.md`).
The original author did not place license headers in individual source files; this file
records that the entire project, including all modifications in this branch, remains
GPLv3-licensed.

## 1.2.5 (this branch)

- Fix IPv6 server save names: strip only a trailing port and sanitize filename-invalid
  characters, so locking no longer crashes on IPv6 servers. Existing IPv4 and domain
  save names are unchanged.
- Listen to `MouseInputEvent.Pre` instead of its parent event: cancelling the event already
  skips vanilla input and the `Post` phase, removing a redundant callback per mouse event.
- Minor cleanup: hoist the hovered-slot lock check out of the hotbar key loop, avoid a
  duplicate InventoryTweaks rule reload when recovering from a corrupt save, and truncate
  rule lines in place.

## 1.2.4 (this branch)

- Fix stale locks after respawn: clears empty locked slots when a container GUI opens as
  well as when it closes. Previously a respawn restored locks from disk before the server
  synced the inventory, so a slot emptied by soulbound items stayed locked until the GUI
  was opened and closed once.

## 1.2.3 (this branch)

- Build system: migrated from ForgeGradle 2.3 / Gradle 2.14 to RetroFuturaGradle 2.0.3 with
  Gradle 9.7 and a Java 8 toolchain. Gradle runs on JDK 25; the mod still targets Java 8.
- Fixed offhand lock icon misalignment: icon position now follows the vanilla primary-hand
  layout instead of a hard-coded coordinate.
- Fixed locks being lost during interaction: stale-lock cleanup now runs once when a container
  GUI closes instead of on every render frame. A guard prevents cleanup on world entry while
  the client inventory is unsynchronized.
- Fixed number keys moving locked items: hotbar number-key swaps (ClickType.SWAP) are now
  blocked when either the hovered slot or the target hotbar slot is locked.
- Fixed GUI lighting state: lock icons no longer leave lighting disabled for the dragged-item
  render that follows DrawForeground.
- Removed the hard dependency on UnknownLibs by inlining the color parsing helper.
- Performance: cached parsed lock state and lock color; added a locked-slot counter so the
  hotbar, container and input paths short-circuit at zero cost when nothing is locked.
- Stability: safer save-file handling, IPv6 server names, key-repeat protection, and
  InventoryTweaks rules created when missing.
- Display name is now "Item Favorites Continued" to distinguish this unofficial fork;
  the mod ID stays `itemfav` to preserve existing save/config compatibility.
- Added this changelog for GPLv3 attribution.

## 1.2.2 (upstream)

- Original release by -Unknown-.
