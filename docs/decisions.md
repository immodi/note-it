# Decisions

This document records decisions that refine or intentionally deviate from the
original product specification.

> **Update:** The Inbox, note types (`idea` / `link`), idea lifecycle status,
> URL capture, and resurfacing have been removed. Notes now have a single
> `stage` of `filed` or `archived`; new notes are created directly as `filed`.
> Legacy documents may still contain the old fields, but both clients ignore
> them and treat `inbox` as `filed`. The sections below are kept as historical
> context.

## Note state model

A note has one mutually exclusive `stage`, a separate `deletedAt` timestamp,
and independent modifiers.

```ts
stage: 'inbox' | 'filed' | 'archived'
deletedAt: Timestamp | null
isStarred: boolean
type: 'note' | 'idea' | 'link'
status: 'developing' | 'active' | 'archived' | null
resurfacedAt: Timestamp | null
```

This replaces the specification's `isPinned`, `isArchived`, and implicit Inbox
flag.

| Stage | `deletedAt` | Meaning |
|---|---|---|
| `inbox` | null | Inbox: captured but not processed |
| `filed` | null | Filed: normal library note |
| `archived` | null | Archived |
| any | set | Trashed; the stage is preserved so restoring returns the note to where it was |
| — | — | Purged: the document no longer exists |

Invariants:

- Trash is orthogonal to stage. Trashing does not change the stage.
- Restoring clears `deletedAt` and therefore returns the note to its previous
  stage.
- Unarchiving moves a note to `filed`, not back to `inbox`.
- Permanent deletion is only allowed from Trash.
- Starring is a modifier; it does not affect stage, archive, or trash state.

## Inbox

The Inbox is a stage, not a timestamp and not a separate storage system.
Creation time is when a note entered the app; `stage` describes whether it has
been dealt with.

- Quick capture creates `stage = 'inbox'`.
- Processing or dismissing an Inbox item sets `stage = 'filed'`.
- Archiving sets `stage = 'archived'`.
- Inbox view: `stage == 'inbox' && deletedAt == null`.

## Idea status

The lifecycle's "Inbox" state is represented by `stage = 'inbox'`, not by
`status = 'inbox'`. This avoids two competing inbox concepts.

- `status` is `null`, `developing`, `active`, or `archived`.
- Ideas filter "Inbox" means `stage == 'inbox'`.
- `status` remains independent of archive and trash state.

## Navigation contents

- **Inbox:** `stage == 'inbox'`, not trashed.
- **Notes:** `stage` is `inbox` or `filed`, not trashed.
- **Ideas:** type is `idea`, stage is `inbox` or `filed`, not trashed.
- **Tags:** counts and filtered lists over `inbox`/`filed`, not trashed.
- **Starred:** `isStarred == true`, stage is `inbox` or `filed`, not trashed.
  Archived and trashed starred notes stay in their own views.
- **Archive:** `stage == 'archived'`, not trashed.
- **Trash:** `deletedAt != null`.
- **Search:** excludes Trash by default; archived notes are included only when
  the archived filter is enabled.

## Creation paths

- The Daily Log feature was removed. Legacy `daily_entry` documents are read as ordinary notes and shown in Notes.
- Global quick capture creates an Inbox item.
- Creating a note from a tag context starts as `filed` for the same reason.

## Resurfacing

- Candidates are Inbox items only.
- Default threshold: 14 days since `createdAt`; configurable in Settings.
- `resurfacedAt` records the last time a suggestion was shown, opened, pinned,
  or dismissed.
- A fixed 7-day cooldown prevents the same note from being suggested repeatedly.
- Dismissing a suggestion snoozes it; it does not file or delete the note.
- Settings are stored at `users/{uid}/settings/preferences` so both clients
  share them.

## Data loading

Both clients subscribe to the user's full notes and tags collections and derive
views, search results, tag counts, backlinks, and resurfacing candidates
locally. This is appropriate for the intended personal scale and keeps offline
behavior simple. No composite indexes are currently required.

If the dataset grows significantly, server-side queries and indexes can replace
local derivation without changing the document schema.

## Tags

- Tag document ID is the normalized name: `name.trim().toLowerCase()`.
- Tag names may not contain `/` and may not be exactly `.` or `..`.
- This enforces case-insensitive uniqueness per account without a transaction.
- `name` preserves the user's original casing.
- Tags may optionally have a `color`; otherwise the UI assigns one from the
  design palette.

## Notes and links

- Note and tag IDs are locally generated UUID v4 values.
- `tags` and `linkedNoteIds` are capped at 50 entries each.
- Ownership is guaranteed by the `users/{uid}/...` path. Rules validate shape,
  size, and uniqueness; existence is maintained by the client. The UI tolerates
  dangling references.
- Permanent deletion best-effort removes the note ID from other notes'
  `linkedNoteIds` arrays.
- Backlinks are derived locally from all loaded notes.

## IDs and timestamps

- Use locally generated UUID v4 for note and tag identifiers.
- Write `createdAt` / `updatedAt` with Firestore server timestamps.
- While a write is pending, show a local time estimate rather than a blank
  timestamp.

## Offline writes

Firestore writes are applied to the local cache immediately and are not awaited
before updating the UI. The interface is optimistic: creating, editing, trashing,
and restoring a note completes without waiting for the server. The sync
indicator is derived from Firestore snapshot metadata rather than device
connectivity alone:

- `hasPendingWrites` means local changes are queued.
- `isFromCache` means the latest snapshot came from the local cache.

Pending `createdAt` / `updatedAt` server timestamps fall back to the device time
so notes never display an empty date while offline.

## Sync indicator

Four states, derived from cache metadata and pending writes:

| Snapshot source | Pending writes | Indicator |
|---|---|---|
| server | no | Synced |
| server | yes | Saving |
| cache | yes | Pending synchronization |
| cache | no | Offline |

## Authentication

- Google and email/password are supported.
- Linking providers is explicit and requires reauthentication.
- The app never silently links providers that share an email address.
- Account deletion is not implemented in any version.

## Hosting

- The web client is deployed to Cloudflare Pages with Wrangler, not Firebase
  Hosting.
- Firebase is still used for Authentication and Firestore.
