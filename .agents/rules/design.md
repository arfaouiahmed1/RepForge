# Design rules

[DESIGN.md](../../DESIGN.md) is the spec and `design/mockups/forge` is the picture of it. These
rules are how to apply them. For Material 3 details, use the `material-design-3-ui` skill.

1. **Use what exists first.** The table in DESIGN.md section 5 names the component for each job.
   Write a new one only when neither `core/designsystem` nor Material has it, and add it to that
   table.
2. **One loud thing per screen.** One number, one drawing or one block of colour dominates.
   Everything else is quiet.
3. **Orange is lifting, blue is resting.** Never use the `lift` and `rest` colours elsewhere.
4. **Draw the real thing.** Show weight as plates, pins and dumbbells from `core/equipment`, not
   as a text field.
5. **Motion from the theme only.** Use `MaterialTheme.motionScheme`: spatial specs for movement
   and shape, effects specs for colour and opacity. Only things that follow real time, like the
   rest clock, set their own duration. Everything must work with animations turned off.
6. **Accessibility is not optional.** Text pairs meet 4.5:1 (add new pairs to
   `ColorContrastTest`; do not lower alpha on text). Touch targets are at least 48dp. Every icon
   that means something has a content description; decorative ones have none.
7. **Avoid the generic look.** No gradients behind content, no grid of identical rounded cards,
   no icon beside every heading, no fade-and-slide on every section, no tiny all-caps label
   above every title.
8. **Show it.** Any pull request that changes something visible includes before and after
   screenshots in light and dark. The Preview workflow makes them.
