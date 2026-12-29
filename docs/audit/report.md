# Eighth full audit of Quick Settings, 2026-12-29

The second round in a row without anything Critical or High, so the rounds stop here.

| Severity | Found | Fixed | Open |
| --- | --- | --- | --- |
| Critical | 0 | 0 | 0 |
| High | 0 | 0 | 0 |
| Medium | 6 | 6 | 0 |
| Low | 6 | 2 | 4 |

The list is in `findings.md` (Q-75 to Q-86). The pinned actions and the release's certificate check
were tested: the right key passes, another key or no answer stops the release.

Residual risk: nothing ran on a real phone.

# Seventh full audit of Quick Settings, 2026-12-29

The first round after the motion and Material 3 pass.

| Severity | Found | Fixed | Open |
| --- | --- | --- | --- |
| Critical | 0 | 0 | 0 |
| High | 0 | 0 | 0 |
| Medium | 9 | 9 | 0 |
| Low | 7 | 4 | 2, and 1 won't fix |

Small points that belong together share a line in `findings.md` (Q-59 to Q-74).

Scanners: gitleaks on the full history found nothing; OSV-Scanner found nothing in what the app ships.

Residual risk: the new screens were drawn on a computer and the app ran on an emulator, not on a phone.

# Sixth full audit of Quick Settings, 2026-12-23

The second round in a row without anything Critical or High, so the rounds stop here.

| Severity | Found | Fixed | Open |
| --- | --- | --- | --- |
| Critical | 0 | 0 | 0 |
| High | 0 | 0 | 0 |
| Medium | 4 | 4 | 0 |
| Low | 9 | 2 | 7 |

The list is in `findings.md` (Q-16, Q-36, Q-38 and Q-49 to Q-58).

Residual risk: nothing ran on a phone, tablet or emulator.

# Fifth full audit of Quick Settings, 2026-12-23

The first of the rounds that go on until two in a row find nothing Critical or High.

| Severity | Found | Fixed | Open |
| --- | --- | --- | --- |
| Critical | 0 | 0 | 0 |
| High | 0 | 0 | 0 |
| Medium | 4 | 4 | 0 |
| Low | 5 | 5 | 0 |

The list is in `findings.md` (Q-40 to Q-48).

Residual risk: nothing ran on a phone or emulator. Q-41 has to be tried with TalkBack.

# Fourth full audit of Quick Settings, 2026-12-23

| Severity | Found | Fixed | Open |
| --- | --- | --- | --- |
| Critical | 0 | 0 | 0 |
| High | 1 | 1 | 0 |
| Medium | 9 | 9 | 0 |
| Low | 8 | 4 | 4 |

The list is in `findings.md` (Q-22 to Q-39). Q-17 and Q-18 of the third audit were fixed as well.
A separate reviewer checked the fixes; its remarks were fixed.

Proposals: Q-16 (below) and Q-36, leaving the two debugging settings out of what the first start
stores as normal. Then Reset never switches debugging on, but the Developer tile lights up and a
notification shows for everyone who has it on.

Residual risk: nothing ran on a phone or emulator. Q-22 rests on Android's documentation; try the
Ringer and Volume tiles and Reset on Android 17.

# Full audit of Quick Settings, 2026-12-23 (third round)

Areas: bugs, every screen, Android code, architecture, security, performance. The list with
evidence is in `findings.md`, the numbers in `baseline.md`, the threat model in `threat-model.md`.

| Severity | Found | Fixed | Open | Won't fix |
| --- | --- | --- | --- | --- |
| Critical | 0 | 0 | 0 | 0 |
| High | 1 | 1 | 0 | 0 |
| Medium | 1 | 1 | 0 | 0 |
| Low | 9 | 1 | 7 | 1 |

# Proposals (behaviour the owner chose or would notice)

- **Q-13, lock screen:** make the Stay awake and Screen timeout tiles ask to unlock, like the
  debugging tiles. Someone holding the locked phone can now keep its screen on longer. Small risk;
  the cost is an unlock prompt for two tiles.
- **Q-16, unusual timeouts:** keep a timeout the app does not offer as the "short" side of the
  tile, instead of replacing it with 1 minute.
- **Q-17, grayscale:** remember the chosen color correction mode also when correction was off.

# Verified sound

- Of the 26 Android settings the app uses, only the two extra dim ones are closed to reading (checked one by one against Android 12, 16 and main).
- Debugging and Private DNS changes need an unlocked phone; every write checks the permission first.
- Exported activities match the values they take from intents against fixed lists; all PendingIntents are immutable.
- The backup holds only the user's choices; remembered values stay on the phone.
- 543 rendered pictures (every popup and page; light, dark, German at 200% text) were drawn; a sample of the sheets was looked at and is clean apart from Q-20.

# Residual risks

- Nothing ran on a phone or emulator. Q-11 is fixed from reading Android's source and has to be tried on a phone (steps in the pull request).
- Where extra dim was changed outside the app, the app shows its own last value until the next tap.
- The reviewer for the visual pass stopped early (usage limit); its pictures were checked by sampling, not one by one. The hostile review of the fix was done by the session that wrote it.
- Only on GitHub, not checkable from here: branch protection, and whether the signing secrets can move into an Environment that needs approval.
