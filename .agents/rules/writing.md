# Writing rules

For docs, commit messages, PR text, changelog lines and text in the app. The `anti-slop`
skill has the full checklist.

1. **Say the fact, not the praise.** "Logs a set in one tap", not "a seamless, powerful
   logging experience". Never use: seamless, robust, powerful, leverage, comprehensive,
   cutting-edge, empower, delve, elevate, streamline.
2. **Be specific to RepForge.** If a sentence would still be true after swapping in another
   app's name, rewrite it with a real number, name or limit, or delete it.
3. **Only claim what the code does.** Before you write that something works, find the code
   that does it. Unfinished features are called unfinished.
4. **Start with the point, stop at the last useful fact.** No "In this document we will...",
   no closing summary that repeats the page.
5. **Plain structure.** Prose where ideas connect; lists only for real lists. No bold label
   on every bullet, no emoji, no headings in Title Case.
6. **App text** is short and in sentence case, except training commands and compact labels
   (COMPLETE SET, REST), which are upper case as DESIGN.md says. It goes in string resources.
7. **Commit messages** follow CONTRIBUTING.md and describe what changed in the code, with
   real names and numbers.
