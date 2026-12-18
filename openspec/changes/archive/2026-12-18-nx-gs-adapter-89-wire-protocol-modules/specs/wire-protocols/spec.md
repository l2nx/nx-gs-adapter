## Purpose

Lineage 2 wire protocols as libraries: the packets, opcodes, keys and ciphers of the login and game clients, for anything that plays either side of the wire.

## ADDED Requirements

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
