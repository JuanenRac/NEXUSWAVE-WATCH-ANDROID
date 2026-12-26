# Changelog

## [Unreleased]

## [0.0.3] - Show the password while typing

- Project manifest: maturity `functional` and evidence `simulator`, shown by the README files and the banner. Tried with automated tests and simulation, not on real hardware.
- Shared project tool: `ctest` runs with `--no-tests=error`, so a test build that registers no test fails instead of passing.
- The changelog is no longer merged with `merge=union`, which left entries repeated or in the wrong section.
- The password or token of the sign-in has an eye that shows what is typed and hides it again.

## [0.0.2] - More tests and a check that the release APK starts

- More tests: handoff messages, sealed tokens and server answers that arrive cut or changed.
- CI: a push starts the workflows only on `main`, so a pull request is no longer checked twice.
- CodeQL workflow: newer pinned version of the CodeQL action.
- The project manifest and the texts of the README files (eight languages) describe what the repository does today in place of calling it a skeleton.

### Added

- Workflow `Release APK starts` (`.github/workflows/release-smoke.yml`, with `tools/release_smoke.sh`): builds the release APK, signs it with a throwaway key made in the run, starts it twice in an emulator and fails when the app closes. It runs on pull requests that change the app or its build, and by hand. No release key is in it.

## [0.0.1] - Alarms, chains, RDS and themes on the watch

- README in eight languages brought up to date with what is on `main`, generated from NEXUSWAVE-DOCS. The picture is taken again on the emulator, and the architecture figure is redrawn.
- Repository skeleton: manifest, documentation in eight languages, shared checks and CI.
- State and alarms on a Wear OS watch: first minimal structure with its tests.

### Added

- Active alarms of the server with their title in the eight languages (the catalogue of NEXUSWAVE-CORE). Operators, technicians and administrators can acknowledge one, after a confirmation; an observer, and whoever reads with the read token, only sees them.
- Main and backup chains (selected path, mode, locks and health of the paths) and the RDS name next to each audio level, read only. No order that moves a chain or a transmitter is sent from the watch.
- Colour themes: the dark ones of NEXUSWAVE-STUDIO and the high contrast one, chosen with a button and remembered. Tests of the parsers, the requests, the contrast and the texts. Tried only against test doubles: not on a watch.
- Manual workflow `APK build (manual)` (`.github/workflows/apk-build.yml`): builds the release APK unsigned, twice, with `SHA256SUMS`, a build manifest and a build provenance attestation. No signing key is in the workflow; the APK is signed on the maintainer's machine. It creates no release.
- Take the session of the phone application: it is kept encrypted with the Android Keystore and erased when the phone signs out. Signing out on the watch does not end the session of the phone. Eight languages and tests. Not tried on real devices.
- The watch connects to an installed NEXUSWAVE-SERVER (HTTPS, port 18543 by default) and shows the nodes online, the offline ones as alerts and the audio levels of the chain, read only. It signs in with a user and password, with the one-time code when the account has a second factor, or with the read token.
- The certificate of the server is pinned by its SHA-256 fingerprint, which the watch shows for comparison before anything is sent. The token is stored only encrypted with a key of the Android Keystore; the password and the code are not stored.
- The new texts are in the eight languages.

- Screenshots in the eight READMEs, taken from the running software (`docs/screenshots/`); the captions say where the data comes from. The `Screenshots` workflow of NEXUSWAVE-DOCS takes them again.

- Tests of the alert inbox cover the empty inbox, overflow order with and without critical alerts, a repeated id (content, position, becoming critical), the limits of zero and one, freeing a slot and ordering.
- The project manifest states its level of evidence (`evidence`: `none`, nothing has been shown to work on a bench or in use) and whether the repository depends on hardware (`hardware_bound`: `false`).
- **Compiles against Android SDK 37.1:** the updated Compose libraries need that minor API level; the target and minimum versions of the app do not change.

### Changed

- The banner has the same composition as in the sister ecosystem: the emblem on the left, the name, the group and the technologies.
- The name and e-mail of the author are now in the file headers and in an author section of the README in the eight languages.
- The shared validator requires `evidence` and `hardware_bound` in the project manifest.
- The workflows use the newer pinned versions of the actions they call.
