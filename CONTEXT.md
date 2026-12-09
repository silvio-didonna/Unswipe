# Unswipe

An offline history of the notifications an Android phone receives, so that a
notification the user swiped away can be found and read again.

## Language

### Capture

**Notification**:
A live notification shown by the system, identified by its key. One
**Notification** can be updated many times while it stays on screen.
_Avoid_: alert, push

**Source app**:
The app that posted a **Notification**.
_Avoid_: sender app, package

**Entry**:
One stored version of a **Notification**'s content, taken when that content
changed. Identical updates and progress-only updates do not create an **Entry**
(an identical update may still add an **Attachment** or **Messages** to the existing one).
_Avoid_: record, log item, history item

**Message**:
One line of a conversation inside an **Entry**, with its sender and time, for
chat apps that group several messages in one **Notification**. Chat apps resend
the whole conversation with every update, so an **Entry** keeps only the
**Messages** not yet stored for that **Notification**. A **Message** that
later disappears from the middle of the conversation is marked as deleted or
edited by the sender.
_Avoid_: line, chat item

**Attachment**:
An image saved with an **Entry** (the notification's large picture or a photo
in a **Message**), only when the user turned this on.
_Avoid_: media, file

**Action label**:
The text of a button a **Notification** offered, such as "Reply", stored as
part of the **Entry**.
_Avoid_: action, button

**Ignored app**:
A **Source app** whose **Notifications** are never stored.
_Avoid_: blocked app, muted app

### Removal

**Removal**:
The moment a **Notification** left the screen, with its **Removal reason**.
_Avoid_: deletion (that is the user deleting **Entries**)

**Removal reason**:
Why a **Notification** left the screen: **Swiped** by the user, **Cancelled**
by its **Source app**, or **Cleared** with "clear all".
_Avoid_: dismissal type

### Keeping and sharing

**Retention period**:
How long **Entries** are kept before automatic deletion.
_Avoid_: TTL, expiry

**Export**:
An unencrypted copy of chosen **Entries** written to a file the user picks.
_Avoid_: backup, dump

**Lock**:
The optional biometric or device-credential gate in front of the app's UI.
_Avoid_: PIN, password screen
