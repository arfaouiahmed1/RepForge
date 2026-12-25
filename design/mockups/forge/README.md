# Forge mockup

Clickable phones for every screen in [docs/product.md](../../../docs/product.md). Lifts, food and body
numbers are sample data. Sounds are generated in the browser and stand in for real recordings.

`app.js` holds the screens, `gear.js` the equipment drawings, `figure.js` the bench press figure,
`sound.js` the sounds and `app.css` the colours.

Build one self-contained page, from this folder:

```sh
F=../../../core/designsystem/src/main/res/font/google_sans_flex.ttf
T="$(mktemp -d)"
uv run --with fonttools fonttools varLib.instancer "$F" GRAD=0 opsz=36 -o "$T/flex.ttf"
uv run --with fonttools --with brotli pyftsubset "$T/flex.ttf" --flavor=woff2 \
  --unicodes="U+20-7E,U+D7,U+2212,U+2013,U+2019,U+B7,U+2026" --output-file="$T/flex.woff2"
uv run python build.py gallery.src.html "$T/flex.woff2" "$T/gallery.html"
```

Open `gallery.html`. Add `#dark` for the dark theme, `#g=2` for one group.
