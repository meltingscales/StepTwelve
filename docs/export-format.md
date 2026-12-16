# StepTwelve export format

This describes the ZIP file that **Settings > Export** writes and **Import** reads, so another app, a script, or a port to another platform can read and write StepTwelve backups.

The source of truth is `app/src/main/java/app/steptwelve/backup/ExportCodec.kt`, and `ExportCodecTest.kt` has round-trip examples. Current schema version: **1**.

## The ZIP file

| Entry | Required | Read on import | Contents |
|---|---|---|---|
| `manifest.json` | yes | yes | Identifies the file and its schema version |
| `notes.json` | no | yes | Call notes and manual entries |
| `tags.json` | no | yes | Tag list |
| `settings.json` | no | yes | App settings |
| `scheduled_calls.json` | no | yes | Scheduled calls (added in app 1.1.0; older exports don't have it) |
| `notes.csv` | no | **no** | A spreadsheet-friendly copy of the notes, for people only |

- All text is UTF-8. The JSON is pretty-printed, but readers must not depend on formatting.
- Entries are at the root of the ZIP, with no folders. Unknown entries are ignored.
- Each entry may be at most 32 MiB. Larger entries are rejected.
- **Plain exports** use ordinary DEFLATE ZIP entries.
- **Password-protected exports** encrypt every entry, `manifest.json` included, with WinZip AES-256 (the format zip4j, 7-Zip and most archive tools support). There is no unencrypted marker: a reader detects encryption from the entry headers and then asks for a password.

## Compatibility rules

- Readers ignore unknown JSON keys, so newer versions can add fields without breaking older readers.
- Missing keys take the default values listed below.
- `manifest.app` must equal `"StepTwelve"`.
- A reader rejects a `schemaVersion` higher than it knows ("made by a newer version") and anything below 1.
- Bump `schemaVersion` only for changes an older reader would get wrong, such as renaming or removing a field or changing its meaning. Adding an optional field doesn't need a bump.

## `manifest.json`

```json
{
  "app": "StepTwelve",
  "appVersion": "1.0.0",
  "schemaVersion": 1,
  "exportedAt": 1763769600000
}
```

| Field | Type | Meaning |
|---|---|---|
| `app` | string | Always `"StepTwelve"` |
| `appVersion` | string | Version of the app that wrote the file. Informational only. |
| `schemaVersion` | int | Format version, currently `1` |
| `exportedAt` | int | When the export was made, in Unix epoch milliseconds (UTC) |

## `notes.json`

An array of note objects. A note is either attached to a phone call from the system call log (`entryType` `PHONE_CALL`) or a **manual entry** for outreach the phone doesn't log (a WhatsApp call, a text, a chat after a meeting).

```json
[
  {
    "id": 12,
    "callLogId": 4821,
    "contactLookupKey": "3789r1-2B4D4F",
    "contactName": "Sam AA",
    "normalizedNumber": "+15551234567",
    "timestamp": 1763680000000,
    "entryType": "PHONE_CALL",
    "outcome": "ANSWERED",
    "note": "Talked about step 4. Call again Friday.",
    "followUpAt": 1763978400000,
    "createdAt": 1763680300000,
    "updatedAt": 1763680300000
  }
]
```

| Field | Type | Meaning |
|---|---|---|
| `id` | int | Database ID on the exporting phone. **Ignored on import**; the importing side assigns new IDs. |
| `callLogId` | int or null | Android `CallLog.Calls._ID` of the call. `null` for manual entries. Can change after a call-log restore, so it is not the only anchor. |
| `contactLookupKey` | string | Android `ContactsContract.Contacts.LOOKUP_KEY` of the contact. Platform-specific; other platforms should treat it as an opaque ID. |
| `contactName` | string | The contact's display name when the note was written, so exports stay readable without the contacts database |
| `normalizedNumber` | string | The phone number as a comparison key: E.164 (`+15551234567`) when it can be parsed, otherwise digits only. Can be empty for manual entries on a contact without a number. |
| `timestamp` | int | When the call or outreach happened, in epoch milliseconds (UTC). For calls, equal to the call log's `DATE`. |
| `entryType` | string | `PHONE_CALL`, `OTHER_APP_CALL`, `TEXT` or `IN_PERSON`. Everything except `PHONE_CALL` is a manual entry. |
| `outcome` | string or null | `ANSWERED`, `VOICEMAIL`, `NO_ANSWER`, `TEXTED`, or `null` if not set |
| `note` | string | Free text. May be empty. |
| `followUpAt` | int or null | When to remind the user to call again, in epoch milliseconds, or `null` |
| `createdAt` | int | When the note was created, in epoch milliseconds |
| `updatedAt` | int | When the note was last edited, in epoch milliseconds |

**Which call a note belongs to.** A note belongs to a call-log entry when either:

- `callLogId` equals the call's ID **and** `timestamp` is within 60 seconds of the call's date, or
- `normalizedNumber` equals the call's number key **and** `timestamp` equals the call's date exactly.

**Duplicates on merge.** A merge import skips a note when an existing note has the same `normalizedNumber`, `timestamp`, `entryType`, `note` and `contactLookupKey`. Importing the same file twice therefore adds nothing.

## `tags.json`

```json
[
  { "id": 1, "label": "12step", "enabled": true },
  { "id": 2, "label": "aa", "enabled": true },
  { "id": 3, "label": "newcomer", "enabled": false }
]
```

| Field | Type | Default | Meaning |
|---|---|---|---|
| `id` | int | `0` | Ignored on import |
| `label` | string | required | The tag in normalized form (see below) |
| `enabled` | bool | `true` | Disabled tags are kept but don't filter contacts |

**Normalized form.** Lowercase the label, split it on every character that isn't a Unicode letter or digit, and join the pieces with nothing between them. `"12-Step"` becomes `12step`, and `"Big Book"` becomes `bigbook`. Labels are unique after normalizing.

**How tags match a contact.** Split the contact's name (and optionally its note, company and job title) the same way into lowercase tokens. A tag matches when one or more **consecutive** tokens, joined together, equal the normalized tag. So `aa` matches "John AA" and "Jo (AA)" but not "Aaron", and `12step` matches "12 step", "12-step" and "12step". `TagMatcherTest.kt` is the reference test suite for this rule.

On merge, tags are matched by normalized label: new labels are added, existing ones are kept. Replace swaps the whole list.

## `settings.json`

```json
{
  "dailyGoal": 3,
  "reminderEnabled": false,
  "reminderMinuteOfDay": 1140,
  "postCallPrompt": true,
  "appLock": false,
  "lockAfterMinutes": 1,
  "screenPrivacy": false,
  "discreetIcon": false,
  "sortOrder": "NEGLECTED",
  "matchExtraFields": false,
  "onboardingDone": false,
  "sobrietyDate": "2025-03-14"
}
```

| Field | Type | Default | Meaning |
|---|---|---|---|
| `dailyGoal` | int | `3` | Reach-outs per day the header counts toward |
| `reminderEnabled` | bool | `false` | Daily reminder notification on or off |
| `reminderMinuteOfDay` | int | `1140` | Reminder time as minutes after local midnight (1140 = 19:00) |
| `postCallPrompt` | bool | `true` | Ask for a note after a call started from the app |
| `appLock` | bool | `false` | Require biometric or device unlock |
| `lockAfterMinutes` | int | `1` | Minutes in the background before the app locks again |
| `screenPrivacy` | bool | `false` | Block screenshots and hide the app in recent apps |
| `discreetIcon` | bool | `false` | Show the launcher icon as "Circle Back" |
| `sortOrder` | string | `NEGLECTED` | Contact list order: `NEGLECTED` (longest since contact first), `NAME` or `RECENT` |
| `matchExtraFields` | bool | `false` | Also match tags in each contact's note, company and job title |
| `onboardingDone` | bool | `false` | The first-run screens have been shown |
| `sobrietyDate` | string or null | `null` | Sobriety date as `yyyy-MM-dd`, shown on the Clean time tab. An invalid date is dropped on import |

## `scheduled_calls.json`

An array of calls planned for a set time. There is no done flag: the app treats a scheduled call as kept when the user reached out to that contact (an outgoing call or a manual entry) between 2 hours before and 24 hours after `scheduledAt`.

```json
[
  {
    "id": 3,
    "contactLookupKey": "3789r1-2B4D4F",
    "contactName": "Sam AA",
    "normalizedNumber": "+15551234567",
    "scheduledAt": 1766113200000,
    "note": "Step 4 check-in",
    "createdAt": 1765800000000,
    "updatedAt": 1765800000000
  }
]
```

| Field | Type | Default | Meaning |
|---|---|---|---|
| `id` | int | `0` | Ignored on import |
| `contactLookupKey` | string | required | Same as in `notes.json` |
| `contactName` | string | required | The contact's display name when the call was scheduled |
| `normalizedNumber` | string | required | Same as in `notes.json`. Can be empty. |
| `scheduledAt` | int | required | Planned call time, in epoch milliseconds (UTC) |
| `note` | string | `""` | What the call is about. May be empty. |
| `createdAt` | int | `0` | When it was created, in epoch milliseconds |
| `updatedAt` | int | `0` | When it was last edited, in epoch milliseconds |

**Duplicates on merge.** A merge import skips a scheduled call when one with the same `contactLookupKey` and `scheduledAt` already exists. Replace swaps the whole list.

## `notes.csv`

A human-readable copy of `notes.json`, sorted oldest first, with CRLF line endings and RFC 4180 quoting. Columns:

```
date_time_utc,contact,number,type,outcome,note,follow_up_utc
```

Times are ISO 8601 in UTC (`2026-11-20T23:06:40Z`). `type` and `outcome` are the lowercase enum names. Any cell starting with `=`, `+`, `-` or `@` gets a leading `'` so spreadsheet apps don't run it as a formula. Import never reads this file.

## What is never exported

Contacts and the call log themselves. A note keeps only what it needs to re-link to them: the call ID, the timestamp, the normalized number, the contact lookup key and the display name at the time.
