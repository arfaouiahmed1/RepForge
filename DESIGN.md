# RepForge Design System

This is the design spec for every RepForge surface. Code that implements it lives in
`core/designsystem` (Compose) and `core/brand` (logo and colours as Android resources).
Sections marked **Specified** describe something that is not built yet; build it to this
spec or change the spec first.

## 1. Atmosphere & Identity

RepForge feels like a warm, precise training workshop: forged charcoal provides weight,
paper surfaces keep the product human, and ember appears only where action or progress
deserves heat. The signature is the Forged R, an anvil-topped monogram with a forward
cut that suggests both a loaded bar and measurable upward progress. Brand moments are
restrained; one strong mark and one meaningful motion beat repeated decoration.

## 2. Color

`FitnessVisualTokens` in `core/designsystem` is the canonical Compose source. Android
resource colours in `core/brand` mirror these tokens only where the platform needs XML
(launcher icons, window background), and `web/style.css` mirrors them for the project page.
`ColorContrastTest` fails the build if a text pair drops below 4.5:1.

| Role | Compose token | Light | Dark | Usage |
|---|---|---:|---:|---|
| Primary | `colorScheme.primary` | Ember 40 `#9C2A00` | Ember 80 `#FFB59E` | Primary action, active progress |
| Primary container | `colorScheme.primaryContainer` | Ember 90 `#FFDBCF` | Ember 30 `#7A2200` | Brand focal surfaces |
| Background / surface | `colorScheme.background` | Paper 98 `#FFF8F4` | Warm forge `#201A18` | App canvas |
| On surface | `colorScheme.onSurface` | Forge 10 `#1A1C1E` | Warm paper `#EDE0DB` | Primary text and icons |
| Surface container | `colorScheme.surfaceContainer` | `#F8EEE8` | `#271E1C` | Grouped content |
| Surface container high | `colorScheme.surfaceContainerHigh` | `#F2E6DF` | `#322823` | Elevated tonal sections |
| Secondary | `colorScheme.secondary` | Steel 40 `#005F9E` | Steel 80 `#8FCCFF` | Informational emphasis |
| Tertiary | `colorScheme.tertiary` | Brass 40 `#6B5E00` | Brass 80 `#DCC64E` | Rare achievement accent |
| Error | `colorScheme.error` | `#93000A` | `#FFB4AB` | Destructive and invalid states |

Rules:

- Pair each Material color role only with its matching `on*` role.
- Ember is interactive or progress-bearing, never ambient decoration.
- Tonal containers create most depth. Shadows are reserved for floating navigation.
- Raw color values live only in token definitions or platform XML token resources.

## 3. Typography

Google Sans Flex is bundled and configured in `RepForgeTypography.kt`. Its width,
optical-size, weight, grade, and roundness axes are part of each role.

| Role | Token | Size / line height | Usage |
|---|---|---:|---|
| Display XL | `RepForgeTypeRoles.DisplayHeroLarge` | 84sp / 72sp | Wide-screen brand hero only |
| Display | `RepForgeTypeRoles.DisplayHero` | 62sp / 56sp | Screen and compact brand hero |
| Headline | `RepForgeTypeRoles.HeadlineLoud` | 28sp / 30sp | Screen proposition and section anchor |
| Metric large | `RepForgeTypeRoles.MetricLarge` | 52sp / 52sp | Primary measured result |
| Metric medium | `RepForgeTypeRoles.MetricMedium` | 34sp / 34sp | Supporting measured result |
| Body | `RepForgeTypeRoles.BodySupport` | 14sp / 20sp | Explanatory copy |
| Label | `RepForgeTypeRoles.LabelExpressive` | 11sp / 16sp | Buttons, steps, compact labels |
| Label small | `RepForgeTypeRoles.LabelSmall` | 10sp / 14sp | Tertiary metadata only |

Sentence case is preferred for explanatory copy. Uppercase belongs to short training
commands, compact labels, and the split RepForge wordmark.

## 4. Spacing & Layout

`FitnessVisualTokens.FitnessSpacing` is the spacing source. The system is based on 8dp
with a 4dp half-step.

| Token | Value | Usage |
|---|---:|---|
| `xxs` | 4dp | Tight icon or label separation |
| `xs` | 8dp | Compact internal gap |
| `sm` | 12dp | Related control gap |
| `md` | 16dp | Standard component inset |
| `lg` | 24dp | Screen gutter and section gap |
| `xl` | 32dp | Major internal separation |
| `xxl` | 48dp | Brand hero separation |

Compact screens use one readable vertical flow with 24dp gutters. The onboarding flow
is centered and constrained to 720dp on larger windows. Content handles system bars and
vertical scrolling, including large font scales and short displays.

## 5. Material 3 Expressive

RepForge is built on the Expressive set of Compose Material 3 (stable since 1.5.0), themed with
the tokens above through `MaterialExpressiveTheme` and `MotionScheme.expressive()`. These choices
are settled: change this table before building something different.

### Which component

Use the official component. Write a custom one only when none of these fits, and say why in its
KDoc. "Built" means it is in the code today.

| Job | Component | Built |
|---|---|---|
| Main action | `Button` with `ButtonDefaults.shapes()` (morphs on press) | yes |
| Main action with variants (finish, finish and save as template) | `SplitButtonLayout` | no |
| Complete a set | `ToggleButton`, large (`MorphingSetButton`) | yes |
| Start a workout | `MaterialShapes.Cookie12Sided` surface (`GiantStartShape`) | yes |
| Grouped actions, steppers | `ButtonGroup` with `animateWidth` | yes |
| Pick one of a few (filters, units) | connected `ToggleButton` row | no |
| Actions during a workout (note, swap, timer, finish) | `HorizontalFloatingToolbar` | no |
| Add things | `FloatingActionButtonMenu` | no |
| Bottom navigation, compact width | `ShortNavigationBar` | catalog |
| Navigation, medium width and up | `WideNavigationRail` | no |
| Screen title | `LargeFlexibleTopAppBar` | no |
| Progress through a session | `LinearWavyProgressIndicator` (`WorkoutToolbar`) | yes |
| Rest countdown | `CircularWavyProgressIndicator` (`RestTimer`) | yes |
| Short unknown wait | `LoadingIndicator` (still experimental: opt in) | no |
| Grouped rows (set list, settings, lineup) | `SegmentedListItem` | no |
| Settings on or off | `ListItem` with `Switch` | no |
| Pick or edit without leaving the screen | `ModalBottomSheet` | no |
| Confirm something that destroys data | `AlertDialog` | no |
| Find an exercise | `SearchBar` with `FilterChip` | no |
| Browse exercise media | `HorizontalMultiBrowseCarousel` | no |

### Shape

- Corners come from the M3 scale in `FitnessShapeScale`. A shape inside a shape uses
  `inner = outer - padding`.
- `MaterialShapes` (cookie, burst, soft burst and the rest) are for the start button, badges,
  figure backdrops and celebrations. Never put a sentence or a list inside one.
- Mix round and square to point at the thing that matters. Shape change means state change:
  pressed, selected, done.

### Type

- Screens use `MaterialTheme.typography`. Each of the 15 roles has an `Emphasized` twin in
  Google Sans Flex, 200 weight units heavier.
- Emphasized marks the exception: the screen title, the key number, the selected item, the main
  action. Everything else uses the plain role.

### Motion

- Read specs from `MaterialTheme.motionScheme`. Movement, size and shape use the spatial specs
  (they overshoot); colour and opacity use the effects specs (they never do).
- Fast for small controls, default for most things, slow for full-screen changes.
- Hero moments are rare: completing the last set, and a new record. Nothing else celebrates.

### Colour

- Ember (`primary`) for the action or the moving number, `secondary` (steel) for information,
  `tertiary` (brass) for achievements only.
- Container roles are fills. Text and icons take the matching `on` role.
- The brand palette is the default. Dynamic colour is a setting the user can turn on.

## 6. Brand components

### Forged R Mark

Built: `core/brand/src/main/res/drawable/ic_repforge_mark*.xml`, used by both launcher icons.

- **Structure**: Android vector foreground over a Forge tonal field.
- **Variants**: full Ember/Paper mark, monochrome themed-icon silhouette.
- **Sizing**: 72dp compact, 112dp loading, and 144dp hero.
- **States**: static by default; launch and loading contexts may animate the entire mark.
- **Accessibility**: meaningful instances announce "RepForge forged R"; decorative
  instances have no duplicate description.
- **Motion**: never animates individual vector paths. Transform and opacity only.

### Forge Loading State

**Specified.**

- **Structure**: centered Forged R plus concise preparation label on the app surface.
- **States**: indeterminate loading, static reduced-motion fallback.
- **Accessibility**: exposes an indeterminate progress semantic and a clear state label.
- **Motion**: a low-amplitude scale and opacity pulse using brand transition tokens;
  reduced motion renders the final static mark.

### Guest Onboarding

**Specified.**

- **Structure**: brand lockup, proposition, three evidence steps, primary guest CTA,
  and local-data reassurance in one scroll-safe column.
- **Variants**: compact stacked layout and expanded horizontal evidence rail.
- **States**: entering, ready, CTA pressed, CTA disabled while completion is persisted.
- **Accessibility**: semantic heading, logical reading order, at least 48dp controls,
  concise labels, AA contrast, and no account dark pattern.
- **Motion**: mark, evidence, and CTA settle in as three semantic stages. Reduced motion
  shows the ready state immediately.

### Giant Start Shape

Built: `GiantStartShape` in `component/MorphingSetButton.kt`.

- **Structure**: cookie-shaped high-emphasis action.
- **States**: default and press compression. The completed state belongs to `MorphingSetButton`.
- **Accessibility**: clear action label and large touch target.
- **Motion**: the theme's fast spatial spec, with haptic feedback.

## 7. Motion beyond components

**Specified:** the splash icon lifts 8dp and scales to 1.08 while the splash surface fades.
Onboarding stages settle from 0.88 scale and 24dp lift. Loading pulses from 0.96 to 1.0 scale.
All of these use `MaterialTheme.motionScheme`. When Android reports animations disabled, the
splash is removed immediately, loading is static, and onboarding starts fully revealed.

## 8. Depth & Surface

The strategy is tonal shift. Paper, surface-container, and primary-container roles build
the hierarchy without card borders. Asymmetric `RepForgeShapes` roles create contrast:
`Hero` for brand propositions, `CardLarge` for grouped evidence, `PrimaryActionSquircle`
for the main guest action, and `Pill` only for compact labels. Launcher artwork uses a
flat Forge field so platform masks and themed-icon treatment remain legible.

## 9. Accessibility Constraints & Accepted Debt

Constraints:

- Target WCAG 2.2 AA contrast: 4.5:1 body text and 3:1 large text / UI boundaries.
- Preserve TalkBack reading order and expose progress state for launch loading.
- Keep interactive targets at least 48dp and support large font scales without clipping.
- Respect Android's animator-duration setting with a complete static path.
- Do not require an account to begin; explain local storage before the guest action.

Known debt:

- Components use literal dp for padding instead of `FitnessSpacing` tokens.
- The wavy progress indicators and the selected nav icon idle motion have not been checked on a
  device with animations turned off.
- `DesignSystemCatalog` sample text is English-only; it is a review screen, not product UI.
