# Engineering learnings

Hard-won notes from building RepForge on Android, Wear OS and GitHub Actions. Read this before
touching CI, signing, widgets, vector assets or the screenshot walk.

## CI, caching and releases

- **Give every Gradle job write access to the cache on push branches.** Without
  `cache-read-only: ${{ github.event_name == 'pull_request' }}` on the `backend` job in
  `.github/workflows/ci.yml`, `gradle/actions/setup-gradle` left the cache read-only on
  `rebuild` and Maven Central returned HTTP 429 (`Too Many Requests`) for Ktor artifacts.
- **Matrix jobs run in parallel against the same repo.** Every new module needs its own
  `:feature:<name>:lintDebug` and `:feature:<name>:testDebugUnitTest` entry in `ci.yml`,
  or CI silently skips it. `:feature:train` tests were missed until explicitly added.
- **Format checks run `spotlessCheck` against ktlint 1.8.0 (`android_studio`, 120 columns).**
  On machines without JDK/Gradle, check line lengths and import sorting by hand before
  pushing. One 123-char line in `GridWidget.kt` would have failed format CI.
- **Action pins use full commit SHAs.** Keep the version tag in a trailing comment
  (`# v6.5.0`) so Dependabot and humans can read it.
- **Commit messages are checked by `scripts/check-commit-msg.sh`.** Format is
  `type(scope): lower-case summary`, max 72 characters, no trailing period, and no banned
  words (`enhance`, `leverage`, `robust`, `seamless`, `comprehensive`, `streamline`).
- **Release signing uses PKCS#12 and works without local `keytool`.** `app/build.gradle.kts`
  and `wear/build.gradle.kts` leave `storeType` unset so Java 21 auto-detects both JKS and
  PKCS#12. An RSA-4096 self-signed cert exported with OpenSSL
  (`-macalg sha256 -keypbe AES-256-CBC -certpbe AES-256-CBC`, alias `repforge`) passed
  `apksigner verify` in `release.yml` and published `v0.5.0-rc.1`.
- **Never upload GitHub secrets through `cmd /c set /p="value"<nul | gh secret set`.**
  `cmd.exe` outputs the literal double quotes as part of the secret. Pipe exact bytes from
  a file (`cmd /c "gh secret set NAME < file"`) or use `--body` for short non-secret values.
- **Release tags match `VERSION`.** `release.yml` accepts `vX.Y.Z` and `vX.Y.Z-rc.N`,
  checks `VERSION` and the matching `## [X.Y.Z]` section in `CHANGELOG.md`, attaches signed
  APKs/AAB plus `SHA256SUMS`, attests build provenance, and pushes the backend image.
- **The `rebuild` branch is an orphan branch.** It shares no merge-base with `origin/main`.
  Opening a normal PR between `rebuild` and `main` will not have a common ancestor; decide
  whether to replace `main` or keep separate branches before merging.

## Emulator previews

- **GitHub emulator screenshot runs flake occasionally on GPU startup.** Dark run `51867615629`
  failed with `Failed to find ColorBuffer` and `Nothing on screen matches: Set up my gym`
  before first draw; re-running on `e1c8c87` passed both light and dark cleanly. Check the
  actual log before changing app code for a single red emulator run.
- **Verify screenshot clipping against the actual layout code.** On `light-27-you`, the `0`
  and `330` tiles looked clean at a glance, but `YouScreen.kt:139-142` fixes `Tile` height to
  `150.sp` with a two-line title above `BigNumber(maxSize = 84.sp)`, slicing the bottom edges.
- **Widgets are not covered by `scripts/screenshots.sh`.** Glance widgets (`TodayWidget`,
  `GridWidget`) compile and pass lint in CI, but still need manual launcher verification on
  a device or dedicated test.

## Android, Compose and Glance

- **Always use `core/designsystem` components instead of raw Material inputs.** `Inputs.kt`
  exists, yet eight screens/sheets bypassed it with stock `OutlinedTextField` boxes (such as
  `Daily target` in `feature/food/FoodForms.kt`). Check `DESIGN.md` section 5 before adding
  any input, sheet or dialog.
- **Dynamic figure recolouring relies on exact hex values.** `ExercisePicture.kt` calls
  `recoloured(figureColors(colors, ground))`, which only maps `#3F7462`, `#5E9482`,
  `#062E21`, `#04231A`, `#D3F75C` and `#AECF3E`. Any extra alpha-tinted variant (such as
  `#F204231A` or `#8C5E9482` in the legacy `lateral_raise` and `triceps_pushdown` XMLs)
  escapes recolouring and shows the wrong palette under Cobalt, Ember or Slate.
- **Keep `VectorDrawable` path data well below 32,767 characters per `<path>`.** Verify path
  counts, max `pathData` length and exact `fillColor` sets after generating or editing any
  drawable XML.
- **Prefix all module resources.** Modules share one resource pool; lint enforces prefixes
  like `widget_` and `settings_`.

## Exercise illustrations and SVG vectorization

- **Procedural stick-rig paths read as stiff and robotic.** Building limbs from sine-offset
  bones (`design/figures/body.mjs`) leaves cylindrical joints and identical rotated faces.
  Use generated flat editorial illustrations on a solid `#127858` chroma background, then
  convert them with `design/figures/vectorize.py`.
- **`vtracer` Python API changed in recent releases.** Use `vtracer.Config(...).convert_pixels(rgba, w, h)`
  instead of the removed `convert_image_to_svg_py`.
- **Normalize relative SVG commands before scaling.** `vtracer` emits relative `m/l/c/h/v`
  commands. Adding viewport offsets to relative coordinates scrambles paths; convert every
  command to uppercase absolute `M/L/C/Q/Z` first, and bake any `transform="translate(...)"`
  into coordinates because Android `VectorDrawable` `<path>` ignores `transform`.
- **Use a 5x5 median filter before quantization, then restore dark face details.** Median
  smoothing removes JPEG mottling while keeping flat vector edges sharp, but erases small
  eyebrows and eyes. Restore `#2B1A14` pixels from the un-filtered image inside head/skin
  regions, then overlay small hair-colour islands with `filter_speckle=2`.
- **Only shift lit/shade skin centroids together when an image's bright skin peak drifts.**
  Shifting `body` alone to `q65` pulls shaded skin into `body` and mottles the torso; use
  `q80` and shift `body` and `shade` together only when the shift exceeds 14 RGB units.
- **Do not commit generated preview folders.** `design/figures/.gitignore` ignores `out/`.
  Render sheets into `out/` locally to review every SVG before committing the XMLs.
- **Expect image-generation quota limits.** `image-generator` hit HTTP 429
  (`RESOURCE_EXHAUSTED`) after roughly six multi-pass generations. Generate in small batches
  and save/vectorize each approved image immediately so progress is not lost.

## Windows shell gotchas

- **PowerShell 5.1 has no `&&`/`||` and breaks inner quotes in `node -e`.** Put multi-line
  Node or Python scripts into here-strings (`@' ... '@ | python -`) or scratch `.mjs` files.
- **Never combine `$ErrorActionPreference = "Stop"` with `2>&1` on native executables.**
  OpenSSL writing normal status lines to stderr becomes a terminating error in PowerShell 5.1.
- **`gh run view --jq` splits unquoted expressions in PowerShell 5.1.** Prefer
  `gh run view <id> --json ... | ConvertFrom-Json`.
