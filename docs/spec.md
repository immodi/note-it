# Product Specification: Personal Knowledge & Idea Management

**Project type:** Cross-platform personal knowledge management application  
**Platforms:** Android and Web  
**Version:** 1.0 
**Status:** Initial product specification

---

# 1. Overview

Build a lightweight, minimalist, offline-first personal knowledge and idea management application.

The application consists of two independent clients sharing the same Firebase backend:

- **Android:** Native Kotlin application using Jetpack Compose.
- **Web:** Single-page application using React and TypeScript.

The application should be more capable than a basic note-taking tool without becoming a complicated productivity suite.

Its primary purpose is to make capturing thoughts effortless and make previously captured information easy to retrieve, organize, connect, and develop.

## 1.1 Product Principles

1. **Capture first, organize later:** Saving an idea should require minimal interaction.
2. **Offline-first:** Essential functionality must remain available without an internet connection.
3. **Minimalism:** Avoid unnecessary controls, screens, and configuration.
4. **Discoverability:** Users should be able to find previously captured information without remembering exactly where they stored it.
5. **Connected thinking:** Notes should be able to reference and connect to other notes.
6. **Consistency:** Both clients should offer equivalent core functionality and operate on the same data model.
7. **Automatic persistence:** Users should not have to manually save their work.
8. **Low friction:** Common operations should require as few interactions as reasonably possible.

# 2. Target Functionality

## 2.1 Quick Capture

A central feature allowing users to create content quickly.

### Requirements

- Create a note without specifying a title.
- Automatically assign creation and modification timestamps.
- Automatically place newly created content in the Inbox.
- Support plain text and Markdown.
- Allow URLs to be captured.
- Allow users to optionally specify a note type.
- Save changes automatically.
- Work without an internet connection.
- Generate a unique identifier locally so notes can be created independently on multiple devices.
- Allow users to create a note without navigating away from their current view.

The capture interface should be accessible from the main navigation and through a prominent action button.

## 2.2 Notes

The primary content type.

### Requirements

- Create, view, edit, and delete notes.
- Support optional titles.
- Support Markdown content.
- Automatically save changes.
- Star and archive notes.
- Assign multiple tags.
- Link notes to other notes.
- Display creation and modification dates.
- Display linked notes.
- Restore notes from Trash.
- Permanently delete notes.

Notes should have no mandatory folder or category assignment.

## 2.3 Note Types

Support four initial types:

| Type | Description |
|---|---|
| Note | General-purpose written content |
| Idea | A thought or concept worth developing |
| Link | A saved URL with optional commentary |
| Daily Entry | A chronological personal entry |

Types should provide lightweight distinctions rather than completely different editing systems.

The note type should be changeable after creation.

## 2.4 Inbox

A temporary collection of newly captured and unorganized content.

### Requirements

- Automatically receive newly captured notes.
- Display newest items first.
- Allow users to change note types.
- Allow users to assign tags.
- Allow users to star or archive items.
- Allow users to remove items from the Inbox after processing.

The Inbox should not be a separate storage system. It should be a view over the note's `stage` field: `stage = 'inbox'`.

A note leaves the Inbox when the user explicitly files it (`stage = 'filed'`).

## 2.5 Tags

A flexible organization mechanism.

### Requirements

- Create tags while editing notes.
- Assign multiple tags to a note.
- Remove tags from notes.
- Filter notes by tag.
- Display the number of notes associated with a tag.
- Allow unused tags to be deleted.
- Prevent duplicate tag names within the same account, ignoring case.

Tags should be optional and should not require a predefined hierarchy.

## 2.6 Linked Notes

Allow users to establish relationships between notes.

### Requirements

- Link one note to another.
- Display linked notes inside the editor.
- Navigate directly to linked notes.
- Remove existing links.
- Display backlinks: notes that reference the current note.
- Prevent duplicate relationships.
- Prevent references to nonexistent or permanently deleted notes.

Relationships should be directional in storage but bidirectional in presentation.

For example, if Note A references Note B, Note B should display Note A as a backlink.

## 2.7 Idea Lifecycle

Ideas should support a lightweight lifecycle independent of their note type.

Supported statuses:

| Status | Description |
|---|---|
| Developing | Being explored or expanded |
| Active | Currently being pursued |
| Archived | No longer actively pursued |

"Inbox" is a capture stage (`stage = 'inbox'`), not a lifecycle status. An idea
that is still in the Inbox has no required lifecycle status.

### Requirements

- Change an idea's status.
- Filter ideas by status.
- Display the current status in the note interface.
- Preserve previous content when changing status.
- Allow users to move an idea back to an earlier status.

Status should be optional for ordinary notes.

An idea's lifecycle status should be separate from the general archive state and Trash state.

## 2.8 Daily Log

A chronological view of daily entries.

### Requirements

- Create entries associated with a calendar date.
- Display entries grouped by date.
- Allow multiple entries per day.
- Support Markdown.
- Allow navigation between dates.
- Work offline.

Daily entries should remain regular notes internally, with a daily-entry type and an associated date.

## 2.9 Search

Provide a unified search interface.

### Requirements

- Search note titles.
- Search note content.
- Search tags.
- Filter by note type.
- Filter by lifecycle status.
- Filter by pinned state.
- Filter by archived state.
- Display matching results without requiring a page reload.
- Operate on locally available content while offline.

The initial implementation may use client-side indexing.

A more sophisticated search engine is outside the initial scope.

Search should exclude notes in Trash by default.

## 2.10 Resurfacing

A feature that periodically brings older ideas back to the user's attention.

### Requirements

- Select Inbox items only (`stage = 'inbox'`).
- Exclude notes captured less than 14 days ago by default. The threshold is stored in user preferences and can be changed.
- Display one or more suggestions in a dedicated section.
- Allow users to open, star, or dismiss suggestions. Dismissing snoozes the suggestion; it does not file or delete the note.
- Avoid repeatedly displaying the same suggestion within a short period. Use a fixed seven-day cooldown.

This feature should be deterministic and rule-based initially. No AI integration is required.

# 3. Application Navigation

Both clients should share the same conceptual navigation.

## 3.1 Main Navigation

1. Inbox
2. Notes
3. Ideas
4. Daily Log
5. Tags
6. Starred
7. Archive
8. Trash

Search should be accessible globally.

## 3.2 Main Interface

The main interface should prioritize:

- A prominent quick-capture action.
- A clean list of recent content.
- Search access.
- Minimal navigation.
- A visible synchronization indicator.

The interface should avoid excessive panels and unnecessary dashboard widgets.

## 3.3 Note Editor

The editor should contain:

- Optional title.
- Markdown content editor.
- Note type.
- Tags.
- Lifecycle status when applicable.
- Linked notes.
- Star/archive actions.
- Creation and modification metadata.

The editor should not require a separate save button.

## 3.4 Authentication Screens

Provide:

- Login screen.
- Registration screen.
- Google Sign-In action.
- Email/password login.
- Password reset.
- Logout.
- Appropriate loading and error states.

Authentication screens should remain minimal and consistent across both clients.

# 4. Technical Architecture

## 4.1 Android

| Component | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Architecture | MVVM |
| Async operations | Kotlin Coroutines and Flow |
| Backend | Firebase |
| Database | Cloud Firestore |
| Authentication | Firebase Authentication |
| Google authentication | Credential Manager |
| Dependency injection | Manual initially |

Use the official Firebase Android SDK.

Firestore persistent offline caching should be enabled and used for local reads and queued writes.

## 4.2 Web

| Component | Technology |
|---|---|
| Language | TypeScript |
| Framework | React |
| Build tool | Vite |
| Routing | React Router |
| State management | React state and Context initially |
| Database | Cloud Firestore |
| Authentication | Firebase Authentication |
| Offline persistence | Firestore IndexedDB persistence |
| Google authentication | Firebase Google provider |
| Deployment | Cloudflare Pages (Wrangler) |

The web application should be a single-page application and installable PWA.

Use the Firestore Web SDK rather than implementing a separate local synchronization system.

## 4.3 Firebase

Required Firebase services:

- Firebase Authentication.
- Cloud Firestore.
- Firebase Security Rules.

The web client is hosted on Cloudflare Pages.

Authentication methods:

- Google Sign-In.
- Email and password.

Both clients should use the same Firebase project.

No custom backend is required for the initial release.

# 5. Authentication

## 5.1 Google Sign-In

Users must be able to authenticate using their Google accounts.

Requirements:

- Use Firebase Authentication's Google provider.
- Support account persistence across application restarts.
- Handle authentication cancellation.
- Handle provider-related errors.
- Resolve the authenticated user to a Firebase UID.
- Support linking Google authentication to an existing email/password account.

## 5.2 Email and Password

Requirements:

- Account registration.
- Login.
- Logout.
- Password reset through email.
- Email and password validation.
- Appropriate authentication error handling.
- Persistent authentication sessions.
- Clear feedback for incorrect credentials and existing accounts.

## 5.3 Account Linking

Both authentication methods should provide access to the same account when properly linked.

Requirements:

- Support linking Google Sign-In with an existing email/password account.
- Handle existing accounts associated with the same email address.
- Avoid silently creating duplicate accounts.
- Require appropriate reauthentication when necessary.
- Preserve existing user data when linking providers.

Do not assume that matching email addresses alone automatically means two authentication providers have been linked.

## 5.4 Platform Implementation

**Android**

- Firebase Authentication Android SDK.
- Google authentication through Credential Manager.
- Email/password authentication through Firebase Authentication.

**Web**

- Firebase Authentication Web SDK.
- Google authentication through the Google provider.
- Email/password authentication through Firebase Authentication.

# 6. Data Model

All user data must be isolated by Firebase Authentication UID.

## 6.1 Firestore Structure

    users/
      {userId}/
        notes/
          {noteId}
        tags/
          {tagId}
        settings/
          preferences

Each note should be stored as an independent Firestore document.

## 6.2 Note Document

| Field | Type | Description |
|---|---|---|
| title | String | Optional note title |
| content | String | Markdown content |
| type | String | note, idea, link, daily_entry |
| tags | Array<String> | Assigned tag IDs |
| linkedNoteIds | Array<String> | Outgoing note references |
| status | String/null | Optional idea lifecycle status: developing, active, archived |
| url | String/null | Optional saved URL |
| dailyDate | String/null | Optional YYYY-MM-DD |
| stage | String | inbox, filed, archived |
| isStarred | Boolean | Star state |
| deletedAt | Timestamp/null | Soft deletion timestamp |
| resurfacedAt | Timestamp/null | Last resurfacing interaction |
| createdAt | Timestamp | Creation time |
| updatedAt | Timestamp | Last modification time |

Document IDs serve as note identifiers.

Use locally generated UUIDs for note IDs so both clients can create notes independently while offline.

`stage` is mutually exclusive. Trash is represented by `deletedAt` and does not change the stage, so restoring a note returns it to the stage it had before deletion.

Use server timestamps where possible, with locally generated timestamps for immediate offline presentation.

## 6.3 Tag Document

| Field | Type | Description |
|---|---|---|
| name | String | Tag name |
| color | String/null | Optional display color |
| createdAt | Timestamp | Creation time |

Tag names should be unique within a user's account, ignoring case. Tag document IDs are the normalized tag name (`name.trim().toLowerCase()`); names may not contain `/` and may not be exactly `.` or `..`.

## 6.4 Data Integrity

- Every note belongs to exactly one user.
- Every tag belongs to exactly one user.
- Linked notes must belong to the same user.
- Deleted notes must not appear in normal search results.
- Deleting a note should not automatically delete other notes.
- Removing a note should clean up references where possible.
- Unknown or deleted linked notes should not crash the interface.
- Permanently deleted notes must not be restored through ordinary application operations.

# 7. Offline Functionality and Synchronization

Offline operation is a core requirement, not an optional enhancement.

## 7.1 Expected Behavior

The application must support the following without an internet connection:

- Viewing previously cached notes.
- Creating notes.
- Editing notes.
- Moving notes to Trash.
- Restoring cached trashed notes.
- Assigning tags.
- Creating links.
- Searching locally available content.
- Changing lifecycle status.
- Pinning and archiving.

All operations should be reflected immediately in the interface.

## 7.2 Synchronization Process

Use Firestore's native offline persistence.

Expected flow:

1. User performs an operation.
2. The interface immediately reflects the change.
3. Firestore records the write locally.
4. The SDK queues writes while offline.
5. Connectivity returns.
6. Firestore automatically sends pending writes.
7. Other authenticated clients receive changes through snapshot listeners.

Do not implement a second synchronization queue.

## 7.3 Synchronization Indicator

Expose four states:

- **Synced:** No pending writes.
- **Saving:** A write is currently being processed.
- **Offline:** No network connectivity.
- **Pending synchronization:** Local changes are waiting to synchronize.

The indicator should be informative but unobtrusive.

## 7.4 Conflict Resolution

Firestore uses last-write-wins behavior for concurrent writes to the same document.

For the initial implementation:

- Accept Firestore's native conflict behavior.
- Avoid implementing collaborative editing.
- Keep documents reasonably small.
- Ensure the UI does not overwrite newer local edits with stale listener data.
- Avoid unnecessary full-document writes when updating individual fields.

Future versions may introduce revision history or conflict detection.

## 7.5 Offline Limitations

- The user must authenticate before accessing their account.
- Previously cached content should remain available offline.
- Uncached remote content cannot be retrieved without connectivity.
- Pending writes should survive application restarts through persistent storage.
- The application should clearly indicate when data has not yet synchronized.

# 8. User Experience Requirements

## 8.1 General

- Minimalist interface.
- Fast startup.
- No unnecessary animations.
- Consistent visual language across platforms.
- Responsive web layout.
- Native-feeling Android interactions.
- Accessible controls and readable typography.
- Automatic saving.
- Clear loading, empty, and error states.

## 8.2 Web-Specific

- Keyboard shortcuts for common actions.
- Global search shortcut.
- Quick capture shortcut.
- Responsive desktop and mobile layouts.
- PWA installation support.
- Application shell caching through a service worker.
- Appropriate handling of browser storage limitations.

## 8.3 Android-Specific

- Native navigation.
- System back-button support.
- Material 3 components.
- Quick capture accessible from the main screen.
- Proper keyboard and text-input handling.
- Support for system dark and light themes.
- Proper Android lifecycle handling.

# 9. Security Requirements

- Firebase Authentication is required for accessing user data.
- Firestore Security Rules must validate ownership.
- Users must only read and write documents under their own UID.
- Validate document fields and types in Security Rules.
- Prevent clients from accessing other users' documents.
- Do not store passwords or authentication tokens in application documents.
- Never include Firebase administrative credentials in client applications.
- Validate tag and linked-note ownership.
- Restrict permanent deletion to authenticated owners.
- Account deletion is out of scope for this application. Data can be removed directly from Firestore by the owner.

# 10. Non-Functional Requirements

| Requirement | Expected Behavior |
|---|---|
| Performance | Fast navigation and immediate local interaction |
| Availability | Core functionality available offline |
| Scalability | Independent documents rather than a single notes document |
| Maintainability | Shared conceptual schema across clients |
| Reliability | Pending offline writes persist across restarts |
| Portability | Markdown-based note content |
| Privacy | User data isolated by authentication UID |
| Usability | Common operations require minimal interaction |
| Consistency | Equivalent core behavior across platforms |

# 11. Development Milestones

## Milestone 1: Foundation

- Create Firebase project.
- Configure Android and Web Firebase applications.
- Configure Google authentication.
- Implement email/password authentication.
- Implement account linking.
- Define Firestore schema.
- Implement security rules.
- Establish basic application architecture.

## Milestone 2: Core Notes

- Create notes.
- Edit notes.
- View notes.
- Move notes to Trash.
- Restore notes.
- Permanently delete notes.
- Implement Markdown editing and rendering.
- Add pinning and archiving.
- Implement automatic saving.

## Milestone 3: Offline Support

- Configure Android persistence.
- Configure Web IndexedDB persistence.
- Implement synchronization status.
- Test offline writes.
- Test reconnection.
- Test application restarts while offline.
- Verify cross-device synchronization.

## Milestone 4: Organization

- Inbox.
- Tags.
- Note types.
- Starred notes.
- Archive.
- Trash.

## Milestone 5: Knowledge Management

- Linked notes.
- Backlinks.
- Idea lifecycle.
- Daily Log.
- Resurfacing.

## Milestone 6: Search and Polish

- Local search.
- Filtering.
- Keyboard shortcuts.
- Responsive layouts.
- Android UI polish.
- PWA support.

## Milestone 7: Cross-Platform Testing

- Create on Android, read on Web.
- Create on Web, read on Android.
- Edit the same note from both clients.
- Test concurrent edits.
- Test offline creation and modification.
- Test synchronization after reconnecting.
- Test deleted, restored, and archived notes.
- Verify security rules.
- Verify both authentication methods.

# 12. Testing Requirements

## 12.1 Functional Tests

- Note creation, modification, and deletion.
- Tag assignment.
- Note linking.
- Lifecycle transitions.
- Daily entry creation.
- Search and filtering.
- Archiving and restoration.
- Trash management.
- Authentication and account linking.

## 12.2 Offline Tests

- Create a note while offline.
- Edit a note while offline.
- Move a note to Trash while offline.
- Restore a note while offline.
- Restart the application while offline.
- Restore connectivity.
- Verify pending operations synchronize.
- Verify another client receives synchronized changes.

## 12.3 Cross-Platform Tests

- Android-to-Web synchronization.
- Web-to-Android synchronization.
- Concurrent modifications.
- Authentication consistency.
- Data integrity.
- Account linking consistency.

## 12.4 Security Tests

- Unauthorized reads.
- Unauthorized writes.
- Cross-user document access.
- Invalid document fields.
- Access after signing out.
- Unauthorized permanent deletion.

# 13. Out of Scope

The following features are explicitly excluded from the initial release:

- Real-time collaboration.
- AI assistants and AI-generated summaries.
- Complex rich-text editing.
- Nested folders.
- Kanban boards.
- Project management.
- Calendar integration.
- File attachments and cloud storage.
- Voice recordings.
- End-to-end encryption.
- Public note sharing.
- Custom backend services.
- Complex analytics.
- Account deletion.

These can be reconsidered after the core application is stable.

# 14. MVP Acceptance Criteria

The initial release is considered functional when:

1. A user can register using email and password.
2. A user can sign in using Google.
3. A user can link supported authentication providers to the same account.
4. A user can authenticate on both platforms.
5. A user can create, edit, view, and delete notes.
6. Notes support Markdown.
7. Notes can be organized using tags and basic types.
8. Deleted notes can be restored from Trash.
9. Both clients share the same Firestore data.
10. Both clients support offline reads and writes for cached data.
11. Pending changes automatically synchronize when connectivity returns.
12. Users can access their notes from either platform.
13. User data is isolated using Firestore Security Rules.
14. The application remains responsive during offline operations.

**Primary success criterion:**

A user can capture a thought on either device, disconnect from the internet, continue working, reconnect, and find the synchronized result on the other device without manually managing synchronization.

---

# 15. Implementation Guidelines

- Prefer simple solutions over unnecessary abstractions.
- Keep Android and Web implementations independent.
- Maintain a consistent Firestore document schema.
- Use Markdown as the common note-content format.
- Use Firestore's native offline capabilities rather than implementing custom synchronization.
- Keep the initial application free of unnecessary dependencies.
- Write tests for important business logic and synchronization-related behavior.
- Avoid introducing features outside this specification without a clear reason.
- Treat offline behavior and cross-platform consistency as architectural requirements from the beginning.
