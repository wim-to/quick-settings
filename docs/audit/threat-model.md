# Threat model: Quick Settings, 2026-12-23

**Worth attacking:** the phone's protective settings (USB and wireless debugging, Private DNS), the adb-granted permission the app holds, and the release signing key. No accounts, money or personal content.

**Who:** someone holding the locked phone; another app on the phone; a contributor or dependency in the build.

| Boundary | What crosses it | Result |
| --- | --- | --- |
| Lock screen | tile taps, notification actions | Sound for debugging and Private DNS (unlock first). Stay awake and screen timeout can be changed while locked: proposal Q-13 |
| Exported activities | intents from other apps | Sound: they open the app's own screens, and match the values in an intent against fixed lists |
| Android's settings tables | values written by anyone with the right | Sound for reading (unknown values are shown, not guessed); Q-11 was a wrong assumption about what can be read |
| Restored backup | the settings file | Values are validated; a value of the wrong type is not handled (Low, open) |
| The app's own write permission | every write | Sound: only catalogue keys, fixed tables, values from fixed lists; hostnames validated on entry |
| Pull requests and releases | workflow code, signing secrets | Q-12 fixed; Q-14 open |
