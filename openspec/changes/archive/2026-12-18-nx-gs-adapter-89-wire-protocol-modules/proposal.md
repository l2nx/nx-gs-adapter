# Wire protocol modules in nx-gs-adapter

Issue: [l2nx/nx-gs-adapter#89](https://github.com/l2nx/nx-gs-adapter/issues/89)

## Why

Every player action the platform sends to a game server ends as an ordinary client packet, whether `nx-pulse` sends it over TCP or a host applies it in-process. The commands live in this repository, the packets live in `nx-l2`. The next change adds a mapper between the two, and then a command, its packets and its mapping change together. With two repositories each feature costs two releases in order; with one it is one change.

The `p557` records have no consumer inside `nx-l2`: the only known one is `nx-pulse`.

## What Changes

- Four modules under `protocols/`, sources and tests copied from `nx-l2` at commit `78e35cf20`: the codec, the login protocol `c621`, the game protocols `p267` and `p557`.
- New artifact names that repeat the module path: `l2-protocol-codec`, `l2-protocol-login-c621-packet`, `l2-protocol-game-p267-packet`, `l2-protocol-game-p557-packet`.
- Java package `app.l2nx.codec` becomes `app.l2nx.protocol.codec`. The packages `app.l2nx.protocol.login.c621` and `app.l2nx.protocol.game.*` keep their names.
- The four modules share one version and release together under the tag `protocols/vX.Y.Z`.
- They target Java 21; the other modules stay on Java 8.
- The codec's test helpers are published as its test fixtures.

## Impact

- **This repository:** `settings.gradle.kts`, a shared build script for the protocol modules, the version catalog (Netty, Lombok, JUnit 6), the publish workflow, the MIT license text, `README.md`, `CLAUDE.md`.
- **Existing artifacts:** unchanged. No adapter module depends on a protocol module, so a host gets no new dependency.
- **`nx-l2`, `nx-pulse`:** unchanged; they keep the old artifacts until [nx-l2#259](https://github.com/l2nx/nx-l2/issues/259) and [nx-pulse#49](https://github.com/l2nx/nx-pulse/issues/49).

## Out of scope

- The mapper between commands and packets (`protocols/game/p557/mapper`): [#90](https://github.com/l2nx/nx-gs-adapter/issues/90). No empty module is created for it.
- New packet records, the attribute enchant ones included: they come with the mapper that needs them.
- The protocol `p140`: nothing uses it yet.
- Any change in `bohpts-core`.
