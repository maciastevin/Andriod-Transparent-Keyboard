# Andriod Transparent Keyboard (prototype)

Prototype Android keyboard (input method) with:

- Transparent background, so the app shows through
- Standard layout in portrait, split layout in landscape
- Clipboard panel with the last items copied on the device
- Does not resize the app behind it (zero visible top inset, touch region limited to the keys)

Status: **prototype, not yet tested on a device.** The no-resize behavior is the main thing to verify.

## Build

Open the folder in Android Studio (Ladybug or newer). Let it sync Gradle and install the SDK for API 35, then run the `app` configuration on your phone (USB debugging on).

Or from the command line, after Android Studio has created the Gradle wrapper:

    ./gradlew installDebug

## Test on the phone

1. Open **Transparent Keyboard** from the launcher.
2. Tap **Enable keyboard** and turn it on.
3. Tap **Choose keyboard** and select Transparent Keyboard.
4. Open any app with a text field, such as Notes, and tap the field.
5. Check:
   - The keyboard is see-through, and the app's content shows behind it.
   - The app does not shift or resize when the keyboard opens (portrait and landscape).
   - Rotate to landscape: the split layout appears, with a transparent gap in the middle.
   - Tap the transparent gap: it should pass the tap to the app.
   - Tap **Clipboard**: copy some text elsewhere, then tap Paste.
   - Fields behind the keyboard can be tapped.

Report results with the phone model, Android/One UI version, the app tested, and what happened.

## Known limits of this prototype

- Clipboard history lives in memory only. It is cleared when the keyboard service stops.
- Only letters, comma, period, space, shift, delete, and enter. No numbers or symbols page yet.
- Keyboard opacity is fixed.
- Standard and split are chosen by orientation. No manual switch yet.
- Apps that set their own resize behavior may still resize. Whether that happens is what this test checks.

## Background

See the spec sheet and the mock design linked from the project notes.
