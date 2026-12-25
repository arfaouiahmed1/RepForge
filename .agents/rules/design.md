# Design rules

[DESIGN.md](../../DESIGN.md) is the spec. These rules are how to apply it. For Material 3
details, use the `material-design-3-ui` skill.

1. **Use what exists first.** Open
   `core/designsystem/src/main/kotlin/com/repforge/core/designsystem/catalog/Catalog.kt` and
   reuse a component. If it is not there, DESIGN.md section 5 names the official Material 3
   Expressive component for the job: use that one, themed. Write a custom component only when
   none fits, add it to the catalog, and check light, dark and 1.6x font size.
2. **One focal point per screen.** One element is loud (a hero metric, the giant start
   button or the rest timer). Everything else is quiet: surface containers, body type, no
   ember colour.
3. **Ember means action or progress.** Use `primary` and `primaryContainer` only for the
   thing the user should press or the number that is moving. Never as decoration.
4. **Shapes carry meaning.** Use the `RepForgeShapes` role for the job (`Hero`, `Metric`,
   `Pill`, `Timer`, ...). Do not give everything the same rounded card.
5. **Motion from the theme only.** Use `MaterialTheme.motionScheme`: spatial specs for movement
   and shape, effects specs for colour and opacity. No hand-written durations. Everything must
   still work with animations turned off.
6. **Accessibility is not optional.** Text pairs meet 4.5:1 (the contrast test enforces the
   palette; do not lower alpha on text). Touch targets are at least 48dp. Every icon that
   means something has a content description; decorative ones have none.
7. **Avoid the generic look.** No purple or blue gradients, no grid of identical rounded
   cards, no icon beside every heading, no fade-and-slide on every section, no tiny all-caps
   label above every title.
8. **Show it.** Any pull request that changes something visible includes before and after
   screenshots in light and dark.
