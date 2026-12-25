# Exercise figures

`body.mjs` is a posable lifter, `figures.mjs` the poses and equipment. The bench press is older and drawn in
`design/mockups/forge/figure.js`. The faint shape is where the lift starts. Red is the main muscle, coral a helper.

```sh
node build.mjs                 # writes the Android vectors into core/equipment
node shot.mjs                  # draws them all into out/all.png
node shot.mjs back_squat 2     # one of them, zoomed in
```
