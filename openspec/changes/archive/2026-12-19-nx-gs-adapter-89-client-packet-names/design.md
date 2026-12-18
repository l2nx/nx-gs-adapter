# Design

## Decisions

- **The client's name, not a server build's.** It is the one name every build shares. Rejected: class names of a popular build, they differ between builds and some are misspelt; own names, they would need a table to every other source.
- **The direction letter stays in the class name.** The client uses one name for a request and its answer (`C_EX_CHOOSE_INVENTORY_ATTRIBUTE_ITEM`, `S_EX_CHOOSE_INVENTORY_ATTRIBUTE_ITEM`).
- **A packet with sub-packets** is named after the client's packet plus what the sub-packet does: `CExUserBookmarkTeleport`.
- **No name in the client:** `CExUnnamed<opcode>`; an attack request of `p267` whose number means another packet in later clients is `CAttackRequest`.
- **Mail packets of `p267`** have other numbers than in later clients; they are matched by their order and meaning.

## Open questions

None.
