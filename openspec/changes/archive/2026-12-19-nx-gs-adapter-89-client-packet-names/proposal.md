# Packet records carry the client's names

Issue: [l2nx/nx-gs-adapter#89](https://github.com/l2nx/nx-gs-adapter/issues/89)

## Why

The records were named after classes of various server builds: one packet had several names, some of them misspelt. The client has one name for every packet. The artifacts have no consumer yet, so the rename costs nothing now.

## What Changes

- **BREAKING** Records of `p267` and `p557` are named after the client's packet: `S_USER_INFO` is `SUserInfo`, `C_LOGIN` is `CLogin`. The letter is the direction: `C` the client sends, `S` the server sends.
- **BREAKING** Opcode constants take the same names without the letter: `SYSTEM_MESSAGE` becomes `SYSTEM_MSG`.
- Version `2.0.0` of all `l2-protocol-*` artifacts.

## Impact

- `l2-protocol-game-p267-packet`, `l2-protocol-game-p557-packet`. No byte of any packet and no opcode number changes.
- `codec` and `c621` are released at the same version without a change.

## Out of scope

- Field names of the records.
- The login protocol `c621`: its names have not been checked against the client.
