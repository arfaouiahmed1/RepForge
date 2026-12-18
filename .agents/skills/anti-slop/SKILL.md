---
name: anti-slop
description: Remove generic AI patterns from text, UI design and code. Use when writing or reviewing a README, docs, release notes, commit or PR text, UI copy, a page or app design, or code that should read as the work of one careful person; also when the user says something looks or sounds like AI, generic, templated or slop.
---

# Anti-slop

Slop is output that would fit any project. The cure is specifics and decisions, not a list of banned words. One sign proves nothing; several together mean rewrite.

## Before making anything
1. Who is it for, and what should they do or know afterwards?
2. What is true of this project and no other? Real numbers, names, limits, screenshots. Build from that.
3. What would the default answer look like? Use it only if you can say why it fits here.

## Text
| Sign | Instead |
|---|---|
| Praise without facts ("powerful", "seamless") | the fact: "starts in 80 ms", measured |
| Inflated importance ("pivotal", "a testament to") | say what it does and stop |
| "Not just X, but Y"; setting up a claim to knock it down | state Y |
| Groups of three out of habit | as many as there are |
| "Serves as", "boasts", "features" | "is", "has" |
| Vague sources ("experts say") | name and link it, or cut it |
| Bold label on every bullet, emoji headings, Title Case | prose where ideas connect, lists for real lists |
| Openers that announce, closers that summarise | start at the point, end at the last useful fact |
| Every sentence the same length and shape | read it aloud and break the rhythm |

Match the author's own writing when there is some to read. Keep their voice, not a "human" costume: no fake typos, no invented anecdotes.

## Design
A project's own design rules win (here: `DESIGN.md` and `.agents/rules/design.md`). Otherwise treat these as defaults to justify, not reach for:
- purple or blue gradient washes; cream with a serif and terracotta; near-black with one neon accent
- identical rounded cards in a grid, one radius and one soft shadow everywhere
- hero with a big number, a small label and a gradient; tiny all-caps labels above every heading; 01/02/03 on things that are not steps
- an icon beside every heading; fade-and-slide on every section; hover lift on every card

Pick palette, type and layout from the subject. Choose one memorable element and keep the rest quiet. Structure must carry information. Show two clearly different directions when the look is open, and let the user pick. Keep contrast, visible focus, reduced motion and small screens working.

## Code
- Comments that narrate the next line, banner comments, docstrings repeating the signature: delete.
- Helpers, wrappers, interfaces and options with one use: inline.
- `try/except` that hides the error, fallbacks that invent data, checks for impossible states: delete.
- Names like `data`, `handler`, `utils`, `processItems`: name the actual thing.
- Style that differs from the file around it: follow the file.
- Tests that only prove the mock works: test behaviour.

## Final pass
1. Swap in another project's name. Whatever still reads true is generic: make it specific or cut it.
2. Remove one thing. If nothing is lost, leave it out and repeat.
3. Check facts, links and commands. Polished and wrong is the worst slop.

This is about quality, not hiding how something was made. Where a project requires AI disclosure, disclose it.

Background: Wikipedia's "Signs of AI writing" and Anthropic's `frontend-design` skill (use that one too for new web UI).
