# wire-protocols Specification

## Purpose

Lineage 2 wire protocols as libraries: the packets, opcodes, keys and ciphers of the login and game clients, for anything that plays either side of the wire.

## Requirements

### Requirement: One artifact per protocol

Each protocol SHALL be published as its own artifact named `l2-protocol-<login|game>-<protocol>-packet`, and the shared byte codec as `l2-protocol-codec`, so that a consumer takes only the protocols it plays.

#### Scenario: A consumer of one protocol

- **WHEN** a project depends on `l2-protocol-game-p557-packet`
- **THEN** it resolves `l2-protocol-codec` transitively and no other protocol

### Requirement: Protocols know nothing about the platform

A protocol module MUST NOT depend on an adapter module or carry a platform command, event or DTO.

#### Scenario: Resolved dependencies

- **WHEN** the runtime dependencies of a protocol module are resolved
- **THEN** they contain no `nx-gs-*` artifact

### Requirement: Java 21 baseline

The protocol artifacts SHALL be compiled to Java 21 bytecode. The Java 8 adapter modules MUST NOT depend on them.

#### Scenario: A host on Java 23

- **WHEN** a JVM of version 23 loads a packet record and encodes it
- **THEN** the class loads and the bytes equal the golden packet

#### Scenario: A host on Java 8

- **WHEN** a Java 8 host resolves the adapter artifacts it uses today
- **THEN** no protocol artifact is among them

### Requirement: One release for all protocols

The codec and the protocol modules SHALL be released together at one version under the tag `protocols/vX.Y.Z`, and none is published unless the checks of all pass.

#### Scenario: One module fails its check

- **WHEN** the tag is pushed and the tests of one protocol module fail
- **THEN** no artifact of that version is published

### Requirement: Packet bytes are fixed by golden tests

A packet record that has a golden packet SHALL encode to exactly its bytes and decode from them.

#### Scenario: Moved records keep their bytes

- **WHEN** the golden tests moved from `nx-l2` run against the moved records
- **THEN** every packet matches without a changed golden value

## Decisions

- **The protocols live next to the platform commands.** A command, its packets and their mapping change together, so they need one repository and one release. They came from `nx-l2` (commit `78e35cf20`), which keeps its own copy until [nx-l2#259](https://github.com/l2nx/nx-l2/issues/259).
- **One folder per protocol, its parts inside** (`game/p557/packet`). Rejected: flat siblings such as `p557` and `p557-mapper`, which read as two protocols.
- **The Gradle project name is the artifact id.** Several modules end in `packet`, and Gradle confuses projects that share a group and a name.
- **Prefix `l2-protocol`, not `nx-gs`.** The protocols work without the adapter.
- **Java 21 bytecode from JDK 25.** `bohpts-core` runs on Java 23. Rejected: Java 8, the sources are records throughout; Java 25, that host could not load them.
- **Licenses travel with the files.** Files with an MIT header keep it, and the POM of such a module names both licenses.

## Out of scope

- Platform commands, events and DTOs, and their mapping to packets: a separate module ([#90](https://github.com/l2nx/nx-gs-adapter/issues/90)), so that a server can use the packets alone.
- Protections a server puts in front of the protocol (an outer cipher, padding, the HWID format): the client that faces them adds them.
