## MODIFIED Requirements

### Requirement: Protocols know nothing about the platform

A `packet` module and the codec MUST NOT depend on an adapter module or carry a platform command, event or DTO. Only the `scenario` and `mapper` modules know the platform commands.

#### Scenario: Resolved dependencies

- **WHEN** the runtime dependencies of a `packet` module are resolved
- **THEN** they contain no `nx-gs-*` artifact
