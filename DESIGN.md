# RepForge design system

The spec for every RepForge surface. The code is in `core/designsystem` (theme and components),
`core/equipment` (bars, dumbbells, stacks) and `core/brand` (logo and colours as Android
resources). The mockup it was drawn from is in `design/mockups/forge`; its README says how to
open it. Sections marked **Specified** are not built yet.

## 1. The idea

A workout moves through three rooms, and you know which one you are in from across the gym.

| Room | Looks like | One job |
|---|---|---|
| Load | Quiet green, with the real equipment drawn large | Put the right weight on |
| Lift | The whole screen glows orange | Do the set, press Done |
| Rest | The whole screen is blue and drains like a tank | Wait, say how hard it was |

Everything outside a workout is flat blocks of lime, coral, sky and forest on a pale mint or dark
pine background, with very large narrow numbers.

## 2. Colour

[RepForgeColors.kt](core/designsystem/src/main/kotlin/com/repforge/core/designsystem/theme/RepForgeColors.kt)
is the only Kotlin file with hex values. `core/brand` repeats the few that Android needs as XML
and `web/style.css` the few the project page needs. `ColorContrastTest` fails the build when a
text pair drops below 4.5:1.

| Role | Light | Dark | For |
|---|---|---|---|
| `colorScheme.background` | Mint `#DFEDE4` | Pine `#0C1B15` | The canvas |
| `colorScheme.onBackground` | Night `#06281D` | Frost `#E2F2E8` | Text and icons |
| `colorScheme.primary` | Night `#06281D` | Lime `#D3F75C` | The one large button |
| `colorScheme.secondaryContainer` | `#CBDFD2` | `#284236` | Round and joined buttons |
| `colorScheme.surfaceBright` | White | `#1A2E25` | Rows |
| `colorScheme.error` | `#A3220A` | `#FFB4A3` | Something went wrong |
| `RepForgeTheme.colors.lime`, `coral`, `sky` | same in both | same in both | Colour blocks, text in `onBlock` |
| `RepForgeTheme.colors.forest` | same in both | same in both | Dark block, text in `onForest` |
| `RepForgeTheme.colors.lift…`, `rest…` | same in both | same in both | The lift and rest screens only |

Rules:

- Pair a fill only with its own `on` colour.
- Orange means lifting and blue means resting. Neither appears anywhere else.
- `SteelColors` is for metal and competition discs. A disc's colour comes from its weight.
- There is no dynamic colour: the colours carry meaning here.

## 3. Type

One family, Google Sans Flex, bundled as a variable font. Contrast comes from its width axis.

| Voice | Width, weight | Where |
|---|---|---|
| Numbers | 62, 900 | `BigNumber`, `numberStyle(size)`, the `display` roles |
| Headings | 80, 850 | the `headline` roles |
| Main button | 88, 850 | `ActionStyle` |
| Everything else | 100, 500 to 800 | the `title`, `body` and `label` roles |

- Each screen has one number that is far larger than the rest.
- `BigNumber` shrinks to fit. A number is never cut off or wrapped.
- Digits are tabular, so a clock does not wobble.
- Sentence case everywhere.

## 4. Layout

- One column with 14 dp at the edges (`ScreenPadding`).
- The main button is 88 dp tall and sits at the bottom, under the thumb.
- Related rows form one block (`SegmentedColumn`): large outer corners, small inner ones.
- Depth comes from colour. There are no shadows and no outlined cards.
- Content clears the system bars. Full-colour screens run underneath them.
- **Specified:** layouts for tablets, foldables and landscape.

## 5. Components

Look here first, then at Material 3 Expressive (stable in Compose since material3 1.5.0). Write a
new component only when neither has it.

| Job | Use |
|---|---|
| The one thing to do on a screen | `ActionButton` |
| Icon action | `RoundIconButton` |
| Pick one of a few | `ChoiceRow` |
| Nudge a value, or a few small actions | `ActionRow` |
| Type text or a number | `ForgeTextField`, `ForgeNumberField`: flat, never an outlined box |
| A number to nudge or type | `NumberStepper` |
| From one number to another | `RangeStepper` |
| A value against a range | `RangeBar`, or the `band` of a `BarChart` |
| Calorie split across macros | `MacroSplitBar` |
| Take back what was just removed | `UndoBar` |
| A block of colour | `Tile` |
| Grouped rows | `SegmentedColumn` with `SegmentedRow` |
| Title of a screen that is not a tab | `ScreenHeader` |
| Sets of a lift | `SetBadge` |
| A key number | `BigNumber` |
| Icons | `RepForgeIcons`: 24 dp strokes with round ends |
| Short unknown wait | Material `LoadingIndicator` |
| Edit without leaving the screen | `Sheet`, whose `action` stays above the keyboard |
| Confirm something that deletes data | Material `AlertDialog` |
| Tabs | Material `ShortNavigationBar`, `WideNavigationRail` from medium width. **Specified** |

## 6. Equipment

You set a weight by handling the thing you will lift.

- `Barbell`: tap a plate in the tray to load both sides, tap a plate on the bar to take it off.
  Discs are drawn to relative size, with competition colours in kilograms.
- `Dumbbell`: the heads grow with the weight.
- `WeightStack`: tap or drag to move the pin.
- `PullUpBar`: added weight hangs from a belt.

Drawings are code and scale to any size. Each one tells a screen reader the total. Figures of
people are vector drawables. The bench press is the only one so far, and an exercise without a
figure shows its equipment.

## 7. Motion, sound and touch

- Take specs from `MaterialTheme.motionScheme`: spatial ones for movement, size and shape,
  effects ones for colour and opacity. The exceptions follow real time, like the rest tank.
- Plates, pins and bars make their own sound and matching vibration (`core/sound`). Each has its
  own switch, and the app says the same thing on screen, so neither is needed to use it.
- Only a new best is celebrated.
- With animations turned off, every screen shows its final state.

## 8. The mark

The Forged R: an anvil-topped R with a forward cut, lime with a coral cut on forest. The files
are `ic_repforge_mark*.xml` in `core/brand`, with a one-colour version for themed icons. Move or
scale it whole; do not animate its parts.

## 9. Accessibility

- Text is at least 4.5:1. Large text and the edges of controls are at least 3:1.
- Touch targets are at least 48 dp.
- Colour never carries a meaning alone: lift and rest differ in words and layout too.
- Drawings and bare numbers have a spoken description (`describedAs`).
- Screens must work at 1.6 times the normal font size and on a short phone.

Not checked yet: TalkBack on a real phone, large fonts, and animations turned off.
