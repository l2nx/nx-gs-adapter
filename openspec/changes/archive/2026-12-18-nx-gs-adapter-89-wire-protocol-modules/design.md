# Design

## Layout

```
protocols/
  codec/                 l2-protocol-codec
  login/c621/packet/     l2-protocol-login-c621-packet
  game/p267/packet/      l2-protocol-game-p267-packet
  game/p557/packet/      l2-protocol-game-p557-packet
```

| Module | Holds |
| --- | --- |
| `codec` | reading and writing bytes, frames, cipher primitives |
| `packet` | one protocol: its packets as records, opcodes, keys |

## Decisions

- **One folder per protocol, its parts inside.** `game/p557/packet` today, `game/p557/mapper` next to it later. Rejected: flat `p557` and `p557-mapper`, which read as two protocols; a top-level `mappers/`, which does not say what it maps.
- **All four modules move, not only `p557`.** Rejected: leaving `c621` and `p267` in `nx-l2`. The protocols would live in two repositories under two naming schemes, and a second move would follow. The cost is accepted: `nx-l2` often changes them together with its server and will need a protocol release for that; a composite build covers local work.
- **The Gradle project name is the artifact id**, with `projectDir` pointing at the folder. Several modules end in `packet`, and Gradle confuses projects that share a group and a name. It also matches this repository, where project and artifact names are equal.
- **Prefix `l2-protocol`, not `nx-gs`.** `nx-gs-*` names the adapter's parts; the protocols work without the adapter.
- **Java 21 bytecode, built with JDK 25.** A reference host runs on Java 23 and cannot load a Java 25 class. Checked on 2026-12-18: all 196 main sources compile with `--release 21`, and Java 23 loads a `p557` record. Rejected: Java 8, the sources are records and pattern matching throughout; Java 25, the first consumer could not load it.
- **No platform types in `protocols/`.** A protocol module never depends on `nx-gs-adapter-api`, so a server can use the packets without the platform's commands. The mapper is a separate module for this reason.
- **One version for the four modules**, Gradle property `l2-protocol.version`. They pin each other, as in `nx-l2`. It starts at `1.0.0`: the coordinates are new.
- **Two copies until `nx-l2` switches.** From this change on, new `p557` records land here only. `nx-l2` keeps changing its own `c621` and `p267` for its server, and nx-l2#259 ports what changed after `78e35cf20`.
- **Licenses travel with the files.** 14 files carry the MIT header, the rest Apache 2.0. The headers stay, `LICENSES/MIT.txt` is added, and the POM of a module with MIT sources names both licenses.
- **JUnit 6 for the protocol modules only.** Their tests and the leak-check extension are written for it; the Java 8 modules stay on JUnit 5.

## Threat model

No new trust boundary: nothing loads these modules yet. They parse bytes from a peer, and the existing bounds checks and their tests move unchanged.

## Open questions

None.
