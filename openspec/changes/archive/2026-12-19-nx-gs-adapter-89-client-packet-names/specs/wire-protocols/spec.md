## ADDED Requirements

### Requirement: Packets carry the client's names

A packet record SHALL be named after the client's own name of the packet, its direction letter included, in PascalCase. A packet the client does not name SHALL be `CExUnnamed<opcode>` or `SExUnnamed<opcode>`.

#### Scenario: A named packet

- **WHEN** the client calls a server packet `S_USER_INFO`
- **THEN** its record is `SUserInfo` and its opcode constant is `USER_INFO`

#### Scenario: A packet without a name

- **WHEN** the client sends the extended opcode `0x2F5` and names it nowhere
- **THEN** its record is `CExUnnamed2F5`
