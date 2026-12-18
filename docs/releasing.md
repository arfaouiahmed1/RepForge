# Releasing

Releases are built only by `.github/workflows/release.yml`. Nothing is built or uploaded by
hand, and only a maintainer decides that a release happens.

## One-time setup: the signing key

The upload key signs every release; losing it means users cannot update. Create it once,
on a trusted machine, and keep an offline backup.

```sh
keytool -genkeypair -v -keystore repforge-release.jks -alias repforge \
  -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 repforge-release.jks > repforge-release.jks.b64
```

Add four repository secrets (Settings → Secrets and variables → Actions), or with `gh`:

```sh
gh secret set RELEASE_KEYSTORE_BASE64 < repforge-release.jks.b64
gh secret set RELEASE_KEYSTORE_PASSWORD
gh secret set RELEASE_KEY_ALIAS --body repforge
gh secret set RELEASE_KEY_PASSWORD
```

Then delete `repforge-release.jks.b64`. Never commit either file; `.gitignore` blocks
`*.jks` and `*.keystore`.

## Cutting a release

1. On a branch, bump `VERSION` (`MAJOR.MINOR.PATCH`) following SemVer: MAJOR when users must
   do something by hand to upgrade, MINOR for new features, PATCH for fixes only.
2. In `CHANGELOG.md`, rename `## [Unreleased]` to `## [X.Y.Z] - YYYY-MM-DD` and start a new
   empty `## [Unreleased]` above it.
3. Merge that pull request once CI is green.
4. Tag the merge commit on `main` and push the tag:

   ```sh
   git switch main && git pull --ff-only
   git tag -a vX.Y.Z -m "RepForge X.Y.Z"
   git push origin vX.Y.Z
   ```

5. Watch the Release workflow. It refuses a tag that differs from `VERSION` or has no
   changelog section, then tests, builds signed apps, writes `SHA256SUMS`, attests the `RepForge-*` files with build provenance,
   pushes `ghcr.io/<owner>/repforge-backend:X.Y.Z` and publishes the GitHub release.
6. Install the APK from the release page on a real device before announcing it.

Pre-releases use `vX.Y.Z-rc.N` tags with the same `VERSION`; GitHub marks them as
pre-releases, and their files and backend image carry the full `X.Y.Z-rc.N` name so they never
overwrite the final release.

## Before the first public release

- Show the open-source licences inside the app. The font's licence (SIL OFL 1.1, see `NOTICE`)
  requires its notice to travel with every copy, and the release APK bundles the font.

## Checking a download

```sh
sha256sum -c --ignore-missing SHA256SUMS
gh attestation verify RepForge-X.Y.Z.apk --repo arfaouiahmed1/RepForge
```

## When a release is bad

Do not delete it. Fix forward with a patch release the same day and say in the changelog
what was wrong. Previous releases stay installable.
