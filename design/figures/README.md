# Exercise figures

Nine exercises (`bench_press`, `back_squat`, `deadlift`, `overhead_press`, `incline_press`,
`dumbbell_curl`, `triceps_pushdown`, `pull_up`, `leg_curl`) are editorial flat illustrations
converted to Android `VectorDrawable` XML by `vectorize.py` (median smoothing, palette
quantization matching `FigureColors.kt`, and `vtracer` spline tracing).

Only `lateral_raise` remains on the procedural rig in `body.mjs` and `figures.mjs`.

```sh
# Convert a generated flat-palette PNG/JPG into design/figures/out/vec_<name>.svg and Android XML:
uv run --no-project --with vtracer --with pillow --with numpy --with scipy \
  python vectorize.py <name> <input.jpg> --write-xml

# Legacy procedural rig (do not overwrite the six editorial XMLs):
node shot.mjs                  # draws the rig figures into out/all.png
node shot.mjs pull_up 2        # one of them, zoomed in
```
