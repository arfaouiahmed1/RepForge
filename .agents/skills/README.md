# Agent skills

Loaded by Antigravity from `.agents/skills/`; other agents can read them directly.

| Skill | Use it for | Source and licence |
|---|---|---|
| `anti-slop` | Docs, UI copy, commit text, design review | Written for this project |
| `material-design-3-ui` | Material 3 and M3 Expressive components, colour, type, motion | [skydashnet/material-design-3-ui-skill](https://github.com/skydashnet/material-design-3-ui-skill) v1.1.1, MIT (`LICENSE`) |
| `frontend-design` | The web page in `web/` | Anthropic, Apache-2.0 (`LICENSE.txt`) |
| `code-reviewer` | Read-only review with evidence for every finding | Written for this project |
| `compose-animations` | Choosing and reviewing Compose animation APIs | [chrisbanes/skills](https://github.com/chrisbanes/skills) at `2299272`, Apache-2.0 (`LICENSE`). Its links to sibling skills not copied here lead nowhere |
| `compose-m3-motion` | Material 3 motion in Compose | Reference from [aldefy/compose-skill](https://github.com/aldefy/compose-skill) at `6e838c0`, MIT (`LICENSE`) |

## Google's Android skills

Vendored from [android/skills](https://github.com/android/skills) (Apache-2.0, `LICENSE.txt` in
each folder) at the commit pinned in [`../android-skills.txt`](../android-skills.txt). Do not edit
them here; change the list and run `scripts/sync-android-skills.sh`.

| Skill | Use it when you |
|---|---|
| `android-cli` | need the `android` command or official docs lookup |
| `adaptive` | lay out screens for tablets, foldables or large windows |
| `edge-to-edge` | handle system bars and keyboard insets |
| `navigation-3`, `navigation-event` | add navigation or predictive back |
| `jetpack-compose-performance` | chase recompositions or jank |
| `testing-setup` | add test infrastructure or screenshot tests |
| `glance-canonical-layouts`, `glance-appwidget-updates-and-memory` | build home-screen widgets |
| `wear-compose-m3`, `wear-widgets` | build anything on the watch |
| `android-permissions-security`, `android-intent-security` | touch the manifest, permissions or intents |
| `r8-analyzer` | change keep rules or app size |
| `appfunctions` | expose an action to assistants |
