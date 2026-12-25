# Code rules

## Everywhere

- Match the style of the file you are in. Kotlin follows ktlint (`android_studio` style,
  120 columns, trailing commas); Python follows ruff.
- No wildcard imports.
- Comments explain why, never what the next line does. No banner comments, no comments that
  mention tasks, tickets, plans, agents or AI.
- Name things after what they are: `restRemainingSeconds`, not `data`, `value2` or `helper`.
- No helper, interface or wrapper with a single caller: write the code where it is used.
- Never catch an exception just to hide it. Catch only what you can handle, and never catch
  `CancellationException` or `Throwable` in coroutine code.
- No hard-coded secrets, URLs to personal machines, device names, usernames or paths. Library
  versions and SDK levels live only in `gradle/libs.versions.toml`; the release number lives
  only in `VERSION`.

## Android and Compose

- Every colour, type style and shape comes from `core/designsystem` tokens
  (`MaterialTheme`, `RepForgeTheme.colors`, `numberStyle`). Raw `Color(0x...)` values are
  allowed only in `RepForgeColors.kt`.
- Every string a user can see goes in `res/values/strings.xml`.
  Names start with the feature (`session_done`): all modules share one pool and a repeated name
  silently overwrites the other. Lint checks this. Use `pluralStringResource`
  for counts.
- A composable takes `modifier: Modifier = Modifier` as its first optional parameter.
- Read state with `collectAsStateWithLifecycle()`, not `collectAsState()`.
- Anything clickable is at least 48dp and has `role = Role.Button` or a real button.
- Do not add a permission to a manifest unless code in the same pull request uses it.
- Do not add a dependency without adding it to the version catalog first.

## Architecture

The full rules are in `docs/architecture.md`; read it before adding a screen, a repository or a
module. The ones that get broken most:

- A ViewModel exposes one `UiState` and never holds a `Context`, `Activity` or `Resources`.
- The UI talks to ViewModels, ViewModels talk to repositories, repositories talk to Room.
  Never call a DAO or a network client from a composable or ViewModel.
- Never use `fallbackToDestructiveMigration()`. Write the Room migration and its test.
- Lazy list items need a stable `key`; never use an index or `hashCode()`.
- Never write to state during composition.

## Tests

- New logic gets a unit test that checks behaviour: given this input, expect that output.
- Use fakes that implement the real interface, not mocks. Do not write tests that only prove a
  mock was called, or that a value is not null.
- A test that fails sometimes is a bug. Fix it; do not mark it ignored.

## Backend and data

- Validate every request body and query parameter; reject bad input with 400.
- An endpoint that is not implemented returns 501, never a fake success.
- Never log tokens, passwords or health data.
