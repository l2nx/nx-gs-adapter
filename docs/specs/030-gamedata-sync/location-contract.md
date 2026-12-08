# gd-sync location contract

This file is the build-agnostic contract of the world places catalog on the gd-sync stream: the entity `location`. It
is kept in sync with the DTOs in `kafka.sync.gd.location` in the same commit: any change to one updates the other. The
module mechanics (burst protocol, readiness, `null` vs empty snapshot) are in [`spec.md`](spec.md); the naming rules
N1-N10 of [`skill-contract.md`](skill-contract.md) apply here unchanged.

Counterparts: model, schema and read API — `nx-gamedata/docs/specs/029-locations.md`; the first writer (the common
catalog `essence`, places of the official client) — `nx-gamedata/docs/specs/033-essence-catalog-export.md`; the shared
assembly of places from client data — `nx-libs/docs/specs/032-location-builder.md`. Issue:
[l2nx/nx-gamedata#82](https://github.com/l2nx/nx-gamedata/issues/82).

## Summary

A place of the world (a land, a town, a hunting ground, a dungeon floor, a castle) travels as one `Location` record:
its kind, its place in the tree, levels, a marker, localized name and description, and its shape as polygon pieces
with a Z slice. The writer has no ids of its own: a place is identified by its opaque source keys, its parent by any
key of the parent. The platform keeps `location_id` stable by matching keys against the previous snapshot and applies
the whole snapshot at once on `SNAPSHOT_COMPLETE` (§4), so the tree is never half applied.

```mermaid
flowchart TB
  W[writer: places with source keys, parent key, pieces] -->|UPSERT per place, then SNAPSHOT_COMPLETE count| T[gd sync topic]
  T --> S[nx-gamedata: staged by catalog and syncId]
  S -->|count matches| A[one transaction: ids by keys, tree, pieces, stale ENGINE rows removed]
  S -->|count mismatch or invalid snapshot| K[previous places stay]
```

## 1. Entity

| `entityName` | pk                                 | payload    | provider           |
| ------------ | ---------------------------------- | ---------- | ------------------ |
| `location`   | position of the place in the burst | `Location` | `LocationProvider` |

The pk carries no identity: the platform keys a place by its `sourceKeys`. It only tells the records of one burst
apart: the platform stages them by pk and applies them in pk order. The snapshot is the whole set of
places of the catalog the writer serves; a place missing from it is removed on the platform.

## 2. Packages

Prefix `app.l2nx.gs.adapter.api.`:

| package                  | types                                                                           |
| ------------------------ | ------------------------------------------------------------------------------- |
| `kafka.sync.gd.location` | `Location`, `LocationArea`, `LocationPolygon`, `LocationPoint`, `LocationFloor` |
| `spi.provider`           | `LocationProvider`                                                              |
| `domain.world`           | `LocationType` (existing vocabulary)                                            |

## 3. DTOs

`Location`:

| field                  | type                 | null | meaning                                                                                                           |
| ---------------------- | -------------------- | ---- | ----------------------------------------------------------------------------------------------------------------- |
| `sourceKeys`           | `List<String>`       | no   | ≥1 opaque keys of the writer's sources, unique across the snapshot; the place keeps its id while any key survives |
| `parentSourceKey`      | `String`             | yes  | any source key of the parent place in the same snapshot; `null` — a root, never empty                             |
| `type`                 | `LocationType`       | no   | kind of place                                                                                                     |
| `typeRaw`              | `String`             | yes  | raw token of the source (`huntingzone:<type>`), never empty                                                       |
| `levelMin`, `levelMax` | `Integer`            | yes  | recommended levels, `levelMin ≤ levelMax`                                                                         |
| `marker`               | `LocationPoint`      | yes  | the place's marker in world coordinates                                                                           |
| `floor`                | `LocationFloor`      | yes  | set when the place is a floor of a multi-floor place                                                              |
| `reflectionTemplateId` | `Integer`            | yes  | instance template the place leads into; the platform keeps it only if the catalog has it                          |
| `name`                 | `LocalizedText`      | no   | display name per locale                                                                                           |
| `description`          | `LocalizedText`      | yes  | display description per locale                                                                                    |
| `areas`                | `List<LocationArea>` | no   | 0..N pieces; empty — a place with a marker only                                                                   |

`LocationArea`: `polygons` (`List<LocationPolygon>`, ≥1; the piece is their union, a MultiPolygon), `zMin`, `zMax`
(`Integer`, nullable; the piece covers `zMin ≤ z < zMax`, `null` — open on that side; both set → `zMin < zMax`).

`LocationPolygon`: `shell` (`int[]`), `holes` (`List<int[]>`, empty when none). A ring is a flat array
`x0, y0, x1, y1, …` of world coordinates, closed (the last point repeats the first, as GeoJSON), at least four points.

`LocationPoint`: `x`, `y`, `z` (`int`). `LocationFloor`: `number`, `count` (`int`, `1 ≤ number ≤ count`; `1` is the top
floor, as the client numbers them).

## 4. Platform side

- The consumer stages every `UPSERT` of a burst and applies the snapshot only on `SNAPSHOT_COMPLETE` whose `count`
  matches, in one transaction (029 §3). A count mismatch, a duplicate key, a `parentSourceKey` that names no place of
  the snapshot or a cycle reject the snapshot: the previous places stay, the consumer logs an `ERROR` and counts it.
- Rows are written with `source = ENGINE` of the catalog the burst targets; places of another source are not touched.
- A record is self-contained: it never refers to a row of another entity except `reflectionTemplateId`, which the
  consumer resolves against the catalog's instance templates and drops (`WARN`) when absent.

## 5. Decisions

- **Keys, not ids, on the wire.** The writer (an export tool, a host) has no stable ids of places; the platform owns
  `location_id` and keeps it across renames by key matching. Rejected: writer-made UUIDs (lost on every run without
  state); the client's HuntingZone id (not every place has one).
- **Flat closed rings of `int`.** Compact (a land outline has thousands of points), no geometry library in the Java 8
  api, the same ring convention as GeoJSON. Rejected: `{x, y}` objects (about three times larger records); WKB bytes
  (binary in JSON, a JTS dependency for writers).
- **Whole-snapshot apply.** A parent may arrive after its child and the read API versions the catalog by
  `max(synced_at)`, so a per-record upsert would expose a half-built tree. Rejected: per-record upsert like other
  entities.

## 6. Out of scope

- How a writer builds places from its sources (client files, engine zones) — the writer's spec.
- Map images and outline export — `nx-gamedata` 029 §10.
