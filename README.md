# Quick Settings

Extra Quick Settings tiles, in Android's own colors. The app's main screen shows a section per
popup: its wide tile, with its single tiles below, drawn the way Quick Settings draws them. Tap a
tile to open its popup, **+** to add it to Quick Settings and the sliders to set it up.

## Popups
A popup tile opens a window (laid out like Android's Internet dialog) with related settings:

| Popup | Settings |
| --- | --- |
| **Screen** | Brightness (slider; the X goes back to auto), screen timeout (1, 5 or 30 min; yours can stay the default), always-on display, tap to wake, rotation |
| **Color** | Night Light with warmth, extra dim with intensity, grayscale, color inversion |
| **Sound** | Sound or vibrate, media, ring, notification and alarm volume, touch vibration, pop-up notifications |
| **Developer** | USB debugging, wireless debugging, animation speed (off, 0.5×, 1×), stay awake while charging |
| **Network** | Private DNS: off, automatic or one of your saved hostnames (add and remove them here) |

Every setting has a **default**: what is normal for you. The tile lights up and names whatever
differs; **Reset** in the popup puts it all back. The sliders on a tile choose its default and
whether a notification (with a Reset button) shows while it differs; on at first for Screen,
Developer and Network. The sliders on a popup's tile choose which settings the popup shows, and
**Use current values as defaults** takes the values as they are now. The first start takes the phone's current
values as the defaults, so little lights up after installing. Debugging and Night Light start
with "off" as the default: they may be on just then, and Reset should never switch them on.

Long-press a popup tile to open Android's matching settings page.

## Single tiles
One tap, no popup: **Screen timeout** (default ↔ long), **Always-on display**, **Tap to wake**,
**Rotation** (auto → portrait → landscape), **Grayscale**, **Ringer** (sound ↔ vibrate),
**Volume** (Android's volume panel), **Touch vibration**, **Pop-up notifications**, **Private DNS**
(hostname ↔ Automatic), **USB debugging**, **Wireless debugging**, **Animations**
(1× → off → 0.5×), **Stay awake** and **Keyboard** (Android's keyboard picker). Long-press one to
open the popup it belongs to.

Not possible for an app, even with adb: mobile data, airplane mode, mono audio, show taps and
smooth display (Android keeps them for itself), and silent mode (needs Do Not Disturb access).

## Shortcuts
Touch and hold the app icon for four shortcuts, one per popup: **Screen**, **Color**, **Sound**
and **Network** (Developer has none). Each opens its popup. Drag one to the home screen, or
use it with Quick Tap (double-tap the back of a Pixel) or a gesture app such as RegiStar.

## Setting it up
Open the app. A banner shows while a permission is missing; the menu (⋮) has **Permissions** and
**Instructions**.
1. Allow **Modify system settings** and **Notifications**.
2. Most settings need a one-time command from a computer with
   [adb](https://developer.android.com/tools/releases/platform-tools) (USB debugging on).
   Permissions explains adb step by step and has a **Copy** button, or type:
   ```
   adb shell pm grant to.wim.quicksettings android.permission.WRITE_SECURE_SETTINGS
   ```
   For a debug build from a pull request, use `to.wim.quicksettings.debug`.
3. Tap a tile on the main screen to add it (Android 13+), or open Quick Settings, tap the
   pencil and drag the tiles in.

Built from the Android app template; the sections below are the template's.

---

## Installing the app on your phone

### From a GitHub Release (the normal way)
1. On your phone, open the repository on GitHub and tap **Releases** (or go to `…/releases/latest`).
2. Under **Assets**, tap `<app>-<version>.apk` to download it.
3. Open the downloaded file. The first time, Android asks you to allow installing apps from your
   browser ("Install unknown apps"). Allow it, go back, and tap **Install**.
4. Updates: install the newer APK the same way. Your data is kept.

### Testing a pull request
Every pull request builds a **debug APK**:
1. Open the pull request → **Checks** → **CI** → scroll to **Artifacts**.
2. Download `<app>-<version>-debug.apk` and install it like above.

For a change that is hard to judge from unit tests (a gesture, a screen that must survive
turning the phone), the **Emulator tests** run the app on an Android emulator and keep a
screenshot of every step. They only run when started: **Actions → Emulator tests → Run
workflow**, pick the pull request's branch (or ask Claude to start them). The screenshots are on
the branch `emulator-results/<branch>`, linked as "Results" in the run's summary.

The debug app installs **next to** the released app (it has its own ID ending in `.debug` and
its own data), so you will see two icons with the same name. Uninstall the debug one when you're
done testing.

---

## Using this template

Work through this list once for every new app. You can ask Claude Code to do steps 2–4
(for example: *"Rename this app to Plant Diary with package com.yourname.plantdiary and replace
the icon with a green leaf"*). Steps 5–7 involve secrets and must be done by you.

- [ ] **1. Create the repository.** On GitHub, open this template → **Use this template** →
      **Create a new repository**.
- [ ] **2. Rename the package / application ID.** Choose a unique ID you will never change
      again, e.g. `com.yourname.plantdiary` (lowercase letters, digits, dots).
  - In `app/build.gradle.kts`, change `val appId = "com.example.template"`.
  - Move the folders `app/src/main/kotlin/com/example/template` and
    `app/src/test/kotlin/com/example/template` to match the new ID, and update the `package`
    and `import com.example.template…` lines in the `.kt` files.
  - In `settings.gradle.kts`, change `rootProject.name` (used in the APK file name).
  - In `.github/workflows/release.yml`, change `PACKAGE_NAME` in the (commented-out) Play job.
- [ ] **3. Rename the app.** Change `app_name` in `app/src/main/res/values/strings.xml` and in
      every `values-xx/strings.xml`. Update the title of this README.
- [ ] **4. Replace the icon.** The icon is a vector in
      `app/src/main/res/drawable/ic_launcher_foreground.xml` with a plain white background in
      `res/drawable/ic_launcher_background.xml`. In Android Studio: right-click `res` →
      **New → Image Asset**. Keep the important part inside the centre 66 dp of the 108 dp canvas.
- [ ] **5. Create a signing key and add the four secrets.** See [Signing key](#signing-key) below.
- [ ] **6. Apply the GitHub settings.** See [GitHub settings](#github-settings).
- [ ] **7. Make the first release.** See [Making a release](#making-a-release).
- [ ] **8. Back up the keystore and passwords.** See [Backing up the key](#backing-up-the-key).
      **If you lose them, the app can never be updated again**: phones only accept updates
      signed with the same key.
- [ ] **9. Update `PRIVACY.md`, `docs/architecture.md`** and the top of this README for your app.
- [ ] **10. Choose a licence.** See [Licence](#licence). The default is *all rights reserved*.

### Signing key

Releases are signed with your own key, stored as four **secrets**. You need a
computer with Java once (any JDK, or Android Studio, which includes one).

**Create the keystore.** Pick a strong password and use it for both prompts (with a PKCS12
keystore, the key password *is* the keystore password).

macOS / Linux (Terminal):
```sh
keytool -genkeypair -v -keystore upload.jks -storetype PKCS12 \
  -alias upload -keyalg RSA -keysize 4096 -validity 10000
```
Windows (PowerShell). If `keytool` is not found, use Android Studio's copy:
`& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe"` instead of `keytool`.
```powershell
keytool -genkeypair -v -keystore upload.jks -storetype PKCS12 `
  -alias upload -keyalg RSA -keysize 4096 -validity 10000
```
It asks for your name etc. Any values are fine; they are visible in the APK's certificate.

**Encode it as base64** (this copies it to the clipboard):

| System | Command |
|---|---|
| Windows (PowerShell) | `[Convert]::ToBase64String([IO.File]::ReadAllBytes("$PWD\upload.jks")) \| Set-Clipboard` |
| macOS | `base64 -i upload.jks \| pbcopy` |
| Linux | `base64 -w 0 upload.jks \| xclip -selection clipboard` (or `base64 -w 0 upload.jks > upload.b64` and copy the file's content) |

**Add the secrets.** The key file goes in an *environment* that only `main` can use, so no other
branch can be signed with it. The other three are useless without the key file.

1. **Settings → Environments → New environment**, name `release`. Set **Deployment branches and
   tags** to selected branches, with `main` as the only one.
2. In that environment: **Add environment secret** `ANDROID_KEYSTORE_BASE64`. Don't also add it as a
   repository secret: every branch can read those.
3. **Settings → Secrets and variables → Actions → New repository secret** for the other three.

| Secret | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | the base64 text from the clipboard |
| `ANDROID_KEYSTORE_PASSWORD` | the keystore password |
| `ANDROID_KEY_ALIAS` | `upload` (the `-alias` you used) |
| `ANDROID_KEY_PASSWORD` | the key password (same as the keystore password for PKCS12) |

Or with the GitHub CLI: `gh secret set ANDROID_KEYSTORE_BASE64 --env release < upload.b64`, and
`gh secret set ANDROID_KEYSTORE_PASSWORD` (it prompts for the value), and so on.

The release workflow is forgiving about copy/paste mistakes in the base64 secret (line breaks,
quotes, missing `=` and so on). If something is still wrong, the run explains what without showing
the secret. It also checks the passwords and alias before building.

### Backing up the key

Store **`upload.jks` and both passwords** in at least two safe places, e.g. a password manager
(as an attachment) and an encrypted USB stick. Do **not** put them in the repository, email or
chat. GitHub secrets cannot be read back, so they are not a backup. Then delete `upload.b64` and
any other copies on your computer that aren't backups.

### Making a release

1. Make sure `main` contains what you want to release and CI is green. The release checks this once and
   stops within a minute if CI on that commit is still running or failed: run it again once CI is green.
2. **Actions → Release → Run workflow**, branch `main`, choose:
   - `patch` (1.2.**3**): fixes, small changes
   - `minor` (1.**3**.0): new features
   - `major` (**2**.0.0): big changes
   - `none`: only build a downloadable APK (no version, no release)
3. When it finishes, the new release (with the APK) is on the **Releases** page.

The first `patch`/`minor`/`major` release becomes `0.0.1` / `0.1.0` / `1.0.0`.
GitHub refuses a run on any other branch, also with `none`. Pushing a tag does nothing.

The workflow **refuses** to publish when you're not on `main`, when the tag already exists, when the
version would not be higher than the last one, or when nothing changed since the last release.

Each release also includes `<app>-<version>-mapping.txt`. You need it to read crash stack traces
from release builds (see [`docs/testing.md`](docs/testing.md)).

**Version numbers:** a release `X.Y.Z` gets `versionCode = X*10000 + Y*100 + Z` (so `Y` and `Z`
must stay below 100). All other builds are named after `git describe`, e.g. `1.2.0-3-gabc1234`
(3 commits after 1.2.0), or `0.0.0-dev` without tags, so they never look like a release.

### Google Play (optional)

`release.yml` contains a commented-out `play-internal` job that builds an AAB and uploads it to the
**internal testing** track. To use it:
1. Create the app in the [Play Console](https://play.google.com/console) with the same
   application ID, and upload the first AAB by hand (`./gradlew bundleRelease` with the signing
   setup), as Play requires. Opt in to Play App Signing, using your key as the *upload key*.
2. In Google Cloud, create a service account, create a JSON key for it, and in the Play Console
   (**Users and permissions**) invite its e-mail with the "Release to testing tracks" permission.
3. Add the JSON as the repository secret `PLAY_SERVICE_ACCOUNT_JSON`.
4. Set `PACKAGE_NAME` in the job and uncomment it. It runs after every published release.

### Licence

`LICENSE` says **all rights reserved**: nobody may use, copy or share the code without your
permission. This is the safe default, also for a public repository. Update the name and year in
`LICENSE` for each new app.

To let others reuse the code, replace the whole text of `LICENSE` with a standard open-source
licence from [choosealicense.com](https://choosealicense.com/) (fill in name and year), for example:
- **MIT**: anyone may do anything with the code, as long as they keep your copyright notice.
- **Apache-2.0**: like MIT, plus an explicit patent grant; common for Android code.

Or ask Claude Code: *"Switch this app to the MIT licence."* Add a dated entry to
`docs/decisions.md` when you change it.

### GitHub settings

Apply these once per repository (**Settings**):

1. **General → Template repository**: tick it, but only for the template itself, not for apps made from it.
2. **General → Pull Requests**: allow **squash merging** (you may untick merge commits and
   rebase merging) and tick **Automatically delete head branches**.
3. **Branches → Add branch ruleset** (or classic *branch protection rule*) for `main`:
   - Require a pull request before merging.
   - Require status checks to pass → add **`Test, lint and build`** (the CI job; it appears in the
     list after CI has run once).
   - Block force pushes.

   Add a tag ruleset for `v*` too, with **Restrict updates** and **Restrict deletions**.

   Don't add **Android emulator** as a required check: it only runs when started by hand, so
   every other pull request would wait for it forever.

   Branch protection/rulesets on **private** repositories need **GitHub Pro** (or Team).
   On a free account they work only for **public** repositories. Without it, CI still runs and
   shows ✅/❌ on every pull request, but GitHub won't *stop* you merging a red one, so only
   merge when the checks are green.

The same settings with the [GitHub CLI](https://cli.github.com/) (replace `OWNER/REPO`):
```sh
gh repo edit OWNER/REPO --template            # template repository only
gh repo edit OWNER/REPO --enable-squash-merge --delete-branch-on-merge
gh api -X PUT repos/OWNER/REPO/branches/main/protection --input - <<'JSON'
{
  "required_status_checks": { "strict": true, "contexts": ["Test, lint and build"] },
  "enforce_admins": false,
  "required_pull_request_reviews": { "required_approving_review_count": 0 },
  "restrictions": null,
  "allow_force_pushes": false,
  "allow_deletions": false
}
JSON
```

---

## For developers

Requirements: JDK 21 and the Android SDK (or Android Studio). Common commands:

```sh
./gradlew testDebugUnitTest lintDebug                 # what every change must pass (CI builds the APKs)
./gradlew assembleRelease                              # minified release build (unsigned without keystore.properties)
python3 -m unittest discover -s scripts/tests          # tests for the scripts
bash scripts/emulator-flows.sh                         # emulator tests, with one emulator running (docs/testing.md)
./gradlew installDebug                                 # install on a connected phone/emulator
```

Docs: [`docs/architecture.md`](docs/architecture.md) · [`docs/testing.md`](docs/testing.md) ·
[`docs/decisions.md`](docs/decisions.md) · [`PRIVACY.md`](PRIVACY.md)
