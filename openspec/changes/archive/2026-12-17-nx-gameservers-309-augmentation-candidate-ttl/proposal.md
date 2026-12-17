## Why

Shared change `nx-gameservers-309-augmentation-candidate-ttl`; the main change, with `design.md`, lives in
`nx-gameservers/openspec/changes/nx-gameservers-309-augmentation-candidate-ttl/`.

An app candidate lives 30 days, so a player can keep a good candidate, close the app and apply it hours later, or keep
it as a fallback while rolling elsewhere. A candidate must be applicable only within one browsing run.

## What Changes

- New app settings key `app.character.item-augmentation.candidate-ttl-seconds` (30 to 3600, default 300), read by the
  host as `ItemAugmentationRules.candidateTtl()`.
- `AugmentationCandidateRow` carries `rolledAt`, written by the host and returned by `find`.
- `NxAugmentationCandidates.pruneOld(Duration)` replaces `pruneOld()` and the `RETENTION` constant.
- `RollItemAugmentationResult.candidateExpiresAt` and `AugmentationCandidate.expiresAt`.
- The validity rule adds the lifetime.

## Impact

- `nx-gs-adapter-api` (breaking for hosts: `pruneOld`, `AugmentationCandidateRow` constructor), `nx-gs-adapter-core`
  (catalog, rules, store), reference `l2nx-app.properties`, public docs (configuration, migration). No schema change:
  `rolled_at` exists.
- bohpts-core host and nx-gameservers follow in the same id.

## Out of scope

- Headless hosts (nx-pulse, stage 7): the candidate lives in the game session there; that change applies the same lifetime.
