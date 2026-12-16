# StepTwelve: technical notes

The spec, architecture, build, release and testing details for StepTwelve. For what the app does and how to install it, see [README.md](README.md).

> **Privacy first, always.** Contact names and call notes can reveal fellowship membership and very personal recovery details. StepTwelve:
> - has **no internet permission** and needs no network access of any kind
> - shows **no ads** and has **no analytics, crash reporting, or tracking SDKs**
> - keeps all its data in **app-private local storage**, protected by **Android's built-in device encryption**
> - never lets data leave the phone unless **you** export it yourself
>
> When a feature request conflicts with privacy, privacy wins.

---

## Features

### 1. Tag-filtered contact list
- Reads the device contacts and shows only contacts whose **display name** matches one of your tags. Optionally (Settings, off by default) the contact's note, company and job title are matched too.
- **Default tags:** `12step`, `saa`, `aa`, `newcomer`, `sponsee`, `sponsor`.
- Tags are editable: add, remove, rename, reset to defaults.
- **Matching rules:**
  - Case-insensitive.
  - Whole-token matching, so `aa` matches "John AA" or "John (AA)" but **not** "Aaron". Tokens split on whitespace and punctuation (any character that is not a letter or digit, e.g. `()[]-_/.,|`).
  - Spacing and dashes are normalized, so `12step` also matches "12 step" and "12-step".
- Filter chips at the top of the list let you narrow to one or more tags.
- Search box for name filtering within the tagged set.

### 2. Call status at a glance
- Reads the system call log and matches calls to tagged contacts by phone number. Normalize with `PhoneNumberUtils.compare` or libphonenumber so that formats like `+1 (555) 123-4567` and `5551234567` match.
- Each contact row shows:
  - Last call date, relative ("today", "3 days ago").
  - Direction and outcome icon: outgoing/incoming/missed, connected vs. no answer (duration 0 means not connected).
  - A **"Called today"** check mark, so you can see where you are in the day's calls.
- **Sort options:** longest since last contact (default, so neglected people rise to the top; never-contacted people first), name, most recent.
- "Last contact" means your most recent reach-out (outgoing call, connected or not, or a manual entry) or an incoming call that connected. Missed incoming calls don't count.

### 3. Per-call notes
- After a call, attach a note to **that specific call log entry**, keyed by call log ID plus timestamp and number as a fallback, since IDs can change after a call-log restore.
- Optional quick tags on a note: `answered`, `voicemail`, `no answer`, `texted instead`, `follow up`.
- **Post-call prompt (optional, on by default):** when the app comes back to the foreground after you dialed a tagged contact from inside StepTwelve, show a "How did the call go?" sheet pre-filled with that call.

### 4. Call history per contact
- Contact detail screen with the full call history for that person (from the call log), newest first, with any notes attached inline.
- Quick actions: **Call** (`ACTION_DIAL`, so no `CALL_PHONE` permission), **Text** (`ACTION_SENDTO sms:`), **Add manual entry**.

### 5. Timelog
- A single chronological feed of all outreach across contacts: calls plus notes, grouped by day.
- Filter by tag, by contact, by outcome, or by date range.
- Good for reviewing your week before a meeting or with a sponsor.

### 6. Manual entries
- The system call log only knows about regular phone calls. WhatsApp, Signal, in-person chats after a meeting, and texts are invisible to it.
- "Add manual entry" logs an outreach event with a date/time, a type (`call (other app)`, `text`, `in person`), and a note. Manual entries appear in the contact history and the timelog just like real calls.

### 7. Daily outreach goal
- Set a daily goal (default **3 calls**). A home-screen header shows `2 / 3 today`.
- Counts outgoing calls to tagged contacts (connected or not, since reaching out is what counts) plus manual entries.
- Weekly summary card: calls made, people reached, notes written.
- Keep it gentle. No guilt messaging and no punishing streak resets. A missed day just shows as a missed day.

### 8. Reminders
- Optional daily reminder notification at a time you choose ("Time for outreach calls?").
- Optional per-contact follow-up: from a note, "Remind me to call again in N days."
- The notification text is generic by default ("StepTwelve reminder") so it doesn't reveal anything on the lock screen.
- Tapping a follow-up or scheduled-call notification opens that contact.

### 8a. Scheduled calls
- A sponsor's advice, built in: plan calls for a set time instead of cold calling.
- **Schedule** on a contact's page opens a sheet with quick picks (tomorrow, in 3 days, next week), a date and time, and an optional "what about?" note.
- **Text them to check this time works** opens the texting app with a prefilled message ("Hi! Are you free for a quick call tomorrow at 7:00 PM?").
- **Also add to my calendar app** (off by default) opens the calendar app's new-event screen with `ACTION_INSERT`, so no calendar permission is needed. The title is "Call <name>" with tags stripped from the name (`TagMatcher.stripTags`) and no notes, because calendars usually sync to the cloud. The user can change it there before saving.
- A reminder notification fires in the ten minutes before the call (same generic lock-screen text as other reminders).
- No done flag: a scheduled call counts as **kept** when any reach-out to the contact (outgoing call, connected or not, or a manual entry) falls between 2 hours before and 24 hours after its time, however the call was made. Until 1 hour after its time it is **upcoming**; after that, **missed**.
- Home shows a *Scheduled calls* card above the list with upcoming calls (each with a Call button) and missed ones from the last 7 days (*Reschedule* or *Dismiss*, no guilt wording). Contacts with an upcoming call get a clock icon. Reach-outs that kept a scheduled call are labeled *Planned* in the contact history and timelog.
- The post-call prompt offers **Schedule the next one**, which opens the schedule sheet at the same time next week.

### 9. Privacy and discretion
- **No `INTERNET` permission** in the manifest. Treat this as a hard rule and fail CI if it's ever added.
- **Local-only storage** for everything the app creates (notes, manual entries, tags, settings), kept in app-private internal storage and protected by Android's default encryption. See *Security* below.
- **No third-party SDKs that phone home.** Only AndroidX/Jetpack and Kotlin libraries. Every dependency must work fully offline.
- **App lock:** optional biometric or device-credential unlock (`BiometricPrompt`) on open and after N minutes in the background.
- **Screen privacy:** optional `FLAG_SECURE`, which blocks screenshots and hides content in the recent-apps switcher.
- **Discreet launcher name and icon:** optional activity-alias that shows the app as **"Circle Back"** with a neutral icon in the launcher. In-app branding stays "StepTwelve".
- `android:allowBackup="false"` and data-extraction rules that exclude everything, so no silent cloud backup of notes.

### 10. Export / import as a ZIP file (user-controlled)
- **Export all app data to a single `.zip`** (for example `steptwelve-export-2026-11-20.zip`), saved wherever you choose through the Storage Access Framework (`ACTION_CREATE_DOCUMENT`). The app never picks a location or uploads anything itself.
- ZIP contents:
  ```
  manifest.json   # app version, export schema version, export timestamp
  notes.json      # all call notes and manual entries (full fidelity, used for import)
  notes.csv       # same data, human-readable, opens in any spreadsheet app
  tags.json       # tag list
  settings.json   # goal, reminder time, privacy toggles
  scheduled_calls.json  # scheduled calls
  ```
- Contacts and the call log themselves are **not** exported, only the app's own data plus the minimum needed to re-link notes (normalized number, timestamp, contact display name at time of note).
- **Import** from the same ZIP format (via `ACTION_OPEN_DOCUMENT`) to restore or move to a new phone. Validate the schema version, show a preview ("42 notes, 4 tags"), and offer *merge* or *replace*.
- Before exporting, show a plain warning: *"This file contains your outreach notes. Once it leaves the app it is not protected by StepTwelve. Store it somewhere safe."*
- Optional password protection (off by default): every entry is AES-256 encrypted with zip4j (offline-only, no manifest entries). Import detects encrypted exports and asks for the password; a wrong password is reported, never silently ignored. 7-Zip and most archive tools can open these files too.
- Build the ZIP with `java.util.zip` (no extra dependency needed for the default path).
- Every file and field is documented in [docs/export-format.md](docs/export-format.md).

---

## Non-goals
- No accounts, sync, cloud, or sharing features.
- No reading SMS content.
- No modifying the user's contacts or call log (read-only).
- No Play Store distribution for v1. Google Play restricts `READ_CALL_LOG` to default dialer and similar apps, so v1 targets **sideloading** from GitHub Releases (and possibly F-Droid later).

---

## Tech stack
- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3, with dark theme and dynamic color
- **Architecture:** single-activity, MVVM, `ViewModel` + `StateFlow`, Navigation-Compose
- **DI:** manual (`AppContainer`), which keeps the project small
- **Persistence:** Room (SQLite) for notes and tags, DataStore for settings, both in app-private internal storage
- **Export:** `java.util.zip` (plain) or zip4j (AES-256 when a password is set) + kotlinx.serialization (JSON) and a small CSV writer
- **Background:** `AlarmManager` (inexact windows) plus a boot/package-replaced/time-change receiver that reschedules. WorkManager is deliberately not used: its manifest adds `ACCESS_NETWORK_STATE`, which the no-network check forbids.
- **Min SDK:** 26, **Target SDK:** latest stable
- **Build:** Gradle Kotlin DSL with a version catalog (`libs.versions.toml`)

## Security and storage
- **Local storage only.** The Room database and DataStore files live in the app's private internal storage (`/data/data/<package>/`), which other apps cannot read.
- **Default Android encryption.** Rely on Android's built-in file-based encryption (mandatory on devices launched with Android 10+). Store everything in **credential-encrypted storage** (the default), so the data is encrypted at rest and unreadable until the phone is unlocked after boot. Do **not** use device-protected storage.
- No custom crypto layer for v1. That keeps the app simple and avoids hand-rolled crypto mistakes. App lock and `FLAG_SECURE` cover the "someone picks up my unlocked phone" case.
- **No leaks through backups:** `android:allowBackup="false"`, plus `dataExtractionRules` and `fullBackupContent` that exclude everything, so nothing goes to Google Drive backups or device-to-device transfer. The ZIP export is the only way data leaves the app.
- **No network at all:** no `INTERNET` or `ACCESS_NETWORK_STATE` permission. Add a CI/Gradle check that fails the build if either appears in the merged manifest (including permissions pulled in by libraries).
- Contacts and call log data is **read live from the system providers and never copied** into the database, except the minimum needed to anchor a note (call ID, timestamp, normalized number, contact lookup key).
- Never write note contents to Logcat. Strip logs in release builds.
- Write a short threat-model note in `SECURITY.md`: protects against other apps, cloud backups, and a locked or powered-off phone; does not protect against a rooted or compromised device, or against an exported ZIP once it leaves the app.

## Permissions
| Permission | Why | Required |
|---|---|---|
| `READ_CONTACTS` | Find tagged contacts | Yes |
| `READ_CALL_LOG` | Show call history and called-today status | Yes |
| `POST_NOTIFICATIONS` | Reminders (Android 13+) | Optional |
| `USE_BIOMETRIC` | App lock (added by androidx.biometric) | Optional |
| `RECEIVE_BOOT_COMPLETED` | Re-create reminder alarms after a reboot | Yes (no runtime prompt) |

- Request permissions in context, with a short explanation screen first. The app must stay usable in a degraded mode if call log access is denied: contacts and manual entries still work.
- **No** `INTERNET`, `CALL_PHONE`, `READ_SMS`, or location permissions.

---

## Data model (Room)
```kotlin
@Entity data class Tag(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,           // "saa", stored normalized (no spaces/dashes)
    val enabled: Boolean = true
)

@Entity data class CallNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val callLogId: Long?,         // CallLog.Calls._ID, null for manual entries
    val contactLookupKey: String, // ContactsContract lookup key (stable across syncs)
    val contactName: String,      // display name when the note was written (for exports)
    val normalizedNumber: String,
    val timestamp: Long,          // call or entry time (epoch ms)
    val entryType: EntryType,     // PHONE_CALL, OTHER_APP_CALL, TEXT, IN_PERSON
    val outcome: Outcome?,        // ANSWERED, VOICEMAIL, NO_ANSWER, TEXTED, null
    val note: String,
    val followUpAt: Long?,        // optional reminder time
    val createdAt: Long,
    val updatedAt: Long
)

@Entity data class ScheduledCall(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactLookupKey: String,
    val contactName: String,      // display name when scheduled
    val normalizedNumber: String,
    val scheduledAt: Long,        // planned call time (epoch ms)
    val note: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0
)
```
Settings (daily goal, reminder time, post-call prompt, lock and lock delay, FLAG_SECURE, discreet icon, sort order, sobriety date) go in Preferences DataStore in app-private storage. Database migrations: v1 to v2 adds the `sponsee`/`sponsor` default tags; v2 to v3 (auto-migration) adds `CallNote`; v3 to v4 (auto-migration) adds `ScheduledCall`. Schemas are exported to `app/schemas/`.

## Screens
1. **Onboarding:** six steps on first launch: welcome, privacy promise, contacts permission, tag setup, call log permission (optional), done. Skipped for installs that already have contacts access.
2. **Home / Contacts:** goal header with a 7-day strip and weekly summary, scheduled calls card, sort menu, search, tag filter chips, sorted list with last-contact label, called-today check and last-call icon.
3. **Contact detail:** quick actions (Call, Text, Entry, Schedule), upcoming and missed scheduled calls, and call history with inline notes.
4. **Note editor:** bottom sheet with outcome chips, note text, an optional follow-up reminder, and (after a call) "Schedule the next one".
5. **Schedule sheet:** quick day picks, date and time, note, "Text them", and the optional calendar checkbox.
6. **Timelog:** chronological feed grouped by day, filtered by date range (7/30/90 days, all), outcome, tag and contact name.
7. **Settings:** tags, goal, reminders, app lock, screen privacy, discreet launcher, export/import, about/licenses.

---

## Suggested milestones
1. **M1, skeleton:** project setup, Compose theme, navigation, permission flow, CI check that the manifest has no `INTERNET` permission.
2. **M2, contacts and tags:** tag CRUD, whole-token matcher with unit tests (the `aa` vs. "Aaron" cases), filtered contact list.
3. **M3, call log:** number normalization and matching, last-call status, called-today, sorting, contact detail history.
4. **M4, notes:** Room database in private storage, backup exclusion rules, note editor, notes inline in history, post-call prompt.
5. **M5, timelog and manual entries.**
6. **M6, goal, reminders, app lock, FLAG_SECURE, discreet alias.**
7. **M7, ZIP export/import,** then polish, accessibility pass (TalkBack, font scaling), and a signed `v1.0.0` release published on GitHub Releases.

**Status:** all milestones are built and tested on a Pixel 8 over adb, including the extras: note/company tag matching, password-protected export and the onboarding walkthrough.

## Architecture
- `data/`: providers (contacts, call log) read live through `ContentResolver` with `ContentObserver`s, Room (tags, notes), DataStore (settings). `OutreachRepository` joins everything into one `OutreachSnapshot` that every screen shares.
- `domain/`: pure Kotlin, unit-tested: `TagMatcher`, `Outreach` (per-contact calls, notes, events, sorting), `Goals`, `SinceLabel`.
- `backup/`: `ExportCodec` (pure, unit-tested ZIP format) and `BackupManager` (Storage Access Framework glue).
- `reminders/`: `ReminderScheduler` (AlarmManager), `ReminderReceiver` (posts notifications with a generic public version), `RescheduleReceiver`.
- `ui/`: Compose screens plus an activity-scoped `MainViewModel` that owns the note editor, the post-call prompt and dialing.
- Launcher: `MainActivity` has no launcher filter; two activity-aliases (`LauncherDefault`, `LauncherDiscreet`) are swapped when the app goes to the background (swapping while open would close the task).

## Porting and reuse
StepTwelve is Android-only, and there's no plan for other platforms. If you want to port it or reuse parts of it, start with these:

- **The export format** ([docs/export-format.md](docs/export-format.md)). A port that reads and writes it can import Android backups, so users can move between apps.
- **`domain/` and `backup/ExportCodec.kt` are plain Kotlin, with no Android imports.** They hold the tag matching, the per-contact outreach model, sorting, goal counting, the "3d ago" labels and the ZIP format. Keep it that way: Android APIs belong in `data/`, `reminders/` and `ui/`. (The data classes in `data/` that `domain/` uses carry Room annotations, but no Android logic.)
- **The tests are the reference behavior.** `TagMatcherTest` pins the tag-matching rule ("AA" matches "John AA" but not "Aaron"; `12step` matches "12-step"). `OutreachTest`, `SinceLabelTest` and `ExportCodecTest` cover sorting, labels and the export round-trip.
- **The parts each platform rewrites:** reading contacts and the call log, dialing, alarms and notifications, the app lock, screen privacy, the launcher icon swap, and the UI. Not every platform allows reading the call log (iOS doesn't), so a port may have to rely more on manual entries.

## Testing
- Unit tests: tag matcher, phone number normalization and matching, goal counting, ZIP export → import round-trip (data identical after restore), schema-version handling.
- Database and provider tests run on the JVM with Robolectric (no device needed, and they never touch a real install): Room migration 1 to 3 against the exported schemas, default tag seeding, tag normalization, note saving with follow-up alarms (via `ShadowAlarmManager`), fake Contacts and CallLog providers for number matching and extra-field matching, and a full export/merge/replace round-trip through `BackupManager`.
- `./gradlew assembleDebug -PtestInstall=name` builds a side-by-side copy (`app.steptwelve.name`) for testing fresh-install flows such as onboarding on a real device without touching the main install.
- Manual QA: deny each permission and confirm graceful fallback; reboot and confirm reminders persist; confirm `adb backup` and cloud backup contain no app data; confirm the merged manifest has no network permissions; run with airplane mode on and confirm everything works.

## Building
Requires JDK 17 and the Android SDK (platform 36).
```bash
./gradlew assembleDebug        # debug APK at app/build/outputs/apk/debug/
./gradlew test                 # unit tests
./gradlew check                # unit tests, lint, and the no-network-permission manifest check
./gradlew assembleRelease      # signed release (needs keystore.properties, see below)
```
Install with `adb install app/build/outputs/apk/debug/app-debug.apk`, or copy the APK to the phone and allow installs from that source.

`assemble*` and `check` run `verify<Variant>NoNetworkPermissions`, which fails the build if the merged manifest (including library manifests) requests `INTERNET` or `ACCESS_NETWORK_STATE`.

## CI/CD and releases
- **CI** (`.github/workflows/ci.yml`): every push to `main` and every pull request runs `./gradlew check assembleDebug`.
- **Release** (`.github/workflows/release.yml`): pushing a tag like `v1.2.3` builds a signed release APK, verifies the signature, and publishes `steptwelve-1.2.3.apk` plus a `.sha256` checksum on the [Releases page](../../releases). A tag with a suffix (`v1.2.3-beta.1`) is published as a pre-release.
  - `versionName` comes from the tag (`1.2.3`), and `versionCode` is `major * 1000000 + minor * 1000 + patch`, so every release upgrades the previous one in place.

### One-time signing setup
Every release must be signed with the **same key**, or Android refuses to install the update over the old version (users would have to uninstall and lose their notes). Generate the key once and back it up somewhere safe:
```bash
keytool -genkeypair -v -keystore steptwelve-release.jks -alias steptwelve \
  -keyalg RSA -keysize 4096 -validity 10000
```
Add these repository secrets (Settings > Secrets and variables > Actions):

| Secret | Value |
|---|---|
| `STEPTWELVE_KEYSTORE_BASE64` | `base64 -w0 steptwelve-release.jks` |
| `STEPTWELVE_KEYSTORE_PASSWORD` | keystore password |
| `STEPTWELVE_KEY_ALIAS` | `steptwelve` |
| `STEPTWELVE_KEY_PASSWORD` | key password |

For local release builds, create `keystore.properties` in the repo root (git-ignored, never commit it):
```properties
storeFile=steptwelve-release.jks
storePassword=...
keyAlias=steptwelve
keyPassword=...
```

### Cutting a release
```bash
git tag v0.1.0
git push origin v0.1.0
```

---

## A note on spirit
This app exists to make picking up the "500-pound phone" a little lighter. It should feel calm and kind, never like a productivity tracker that scolds you. Reaching out counts, whether or not anyone answers.

## License
Released into the public domain under the [Unlicense](LICENSE).

## Chip art

The sobriety chips are generated by `art/chips/make_chips.py`, which writes each design as an SVG in `art/chips/` and as an Android vector drawable in `app/src/main/res/drawable/chip_*.xml`. Edit the designs in the script and rerun `python3 art/chips/make_chips.py`; don't edit the generated files by hand.
