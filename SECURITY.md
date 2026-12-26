# Security

## Reporting a vulnerability

Please report it privately through
[GitHub's private vulnerability reporting](https://github.com/arfaouiahmed1/RepForge/security/advisories/new),
not as a public issue. Include what you found, how to reproduce it, and the version or
commit. The maintainer aims to reply within a week.

## Supported versions

RepForge is currently in pre-release (`v0.5.0-rc.1`). Fixes go to the latest release or
pre-release only.

## What the project does to stay safe

- Pushes to `main` and `rebuild` and every pull request are scanned for committed secrets
  (gitleaks). CodeQL analyses the workflows and the Python code. Pull requests run
  dependency review when GitHub's dependency graph is enabled.
- GitHub Actions are pinned to commit SHAs and run with read-only permissions unless a job
  needs more.
- Release signing keys exist only as encrypted GitHub secrets. Release artefacts ship with
  `SHA256SUMS` and build provenance attestations.
- The backend container image runs as a non-root user.

## Data and permissions

Training, body-weight and food logs stay on your device in local Room databases (`user.db`,
`foods.db`, `off_cache.db`) and DataStore preferences. There is no account, analytics or ad
SDK. You can back up or delete all local data from Settings.

Declared Android permissions:

- `INTERNET` (`core/food`): barcode and manual product lookups against Open Food Facts.
- `CAMERA` (`feature/food`): on-device barcode scanning with CameraX and ZXing.
- `POST_NOTIFICATIONS`, `POST_PROMOTED_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `VIBRATE`
  (`core/sound`): workout notifications, rest countdown alerts and haptics.
- `health.WRITE_EXERCISE` (`core/health`): optional Health Connect workout sharing, off by
  default.
- `WAKE_LOCK` (`wear`): keeps the watch rest alert reliable during a workout.
