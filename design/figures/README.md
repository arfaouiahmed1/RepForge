# Exercise figures

All ten starter exercises (`bench_press`, `back_squat`, `deadlift`, `overhead_press`,
`incline_press`, `dumbbell_curl`, `triceps_pushdown`, `pull_up`, `leg_curl`, `lateral_raise`)
are editorial flat illustrations converted to Android `VectorDrawable` XML by `vectorize.py`
(median smoothing, palette quantization matching `FigureColors.kt`, and `vtracer` spline tracing).

`body.mjs` and `figures.mjs` keep the legacy procedural rig for reference only.

```sh
# Convert a generated flat-palette PNG/JPG into design/figures/out/vec_<name>.svg and Android XML:
uv run --no-project --with vtracer --with pillow --with numpy --with scipy \
  python vectorize.py <name> <input.jpg> --write-xml

# Legacy procedural rig (do not overwrite the editorial XMLs):
node shot.mjs                  # draws the rig figures into out/all.png
node shot.mjs pull_up 2        # one of them, zoomed in
```
