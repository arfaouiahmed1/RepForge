// node build.mjs            writes the Android vectors
// node build.mjs page.html  writes one page with all figures instead
import fs from 'node:fs';
import { figures, WIDTH, HEIGHT } from './figures.mjs';

const OUT = '../../core/equipment/src/main/res/drawable/';
const hex = (color, alpha = 1) => (color.length === 9 ? color : alpha === 1 ? color : `#${Math.round(alpha * 255).toString(16).padStart(2, '0').toUpperCase()}${color.slice(1)}`);

let ids = 0;
const svg = parts => `<svg viewBox="0 0 ${WIDTH} ${HEIGHT}">${parts.map(({ d, fill, stroke, width, alpha, clip }) => {
  const web = color => (color?.length === 9 ? `#${color.slice(3)}${color.slice(1, 3)}` : color ?? 'none');
  const id = `c${ids++}`;
  return `${clip ? `<clipPath id="${id}"><path d="${clip}"/></clipPath>` : ''}<path d="${d}" fill="${web(fill)}"${clip ? ` clip-path="url(#${id})"` : ''}${stroke ? ` stroke="${stroke}" stroke-width="${width}" stroke-linecap="round"` : ''}${alpha != null ? ` opacity="${alpha}"` : ''}/>`;
}).join('')}</svg>`;

const vector = parts => {
  const path = ({ d, fill, stroke, width, alpha }, indent) => {
    const lines = [];
    if (fill) lines.push(`android:fillColor="${hex(fill, alpha)}"`);
    lines.push(`android:pathData="${d}"`);
    if (stroke) lines.push(`android:strokeWidth="${width}"`, `android:strokeColor="${hex(stroke, alpha)}"`, 'android:strokeLineCap="round"');
    return `${indent}<path\n${lines.map(l => `${indent}    ${l}`).join('\n')} />`;
  };
  const body = parts.map(part => (part.clip
    ? `    <group>\n        <clip-path android:pathData="${part.clip}" />\n${path(part, '        ')}\n    </group>`
    : path(part, '    ')));
  return `<?xml version="1.0" encoding="utf-8"?>
<!-- Drawn by design/figures. Change it there. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="${WIDTH}dp"
    android:height="${HEIGHT}dp"
    android:viewportWidth="${WIDTH}"
    android:viewportHeight="${HEIGHT}">
${body.join('\n')}
</vector>
`;
};

if (process.argv[2]) {
  fs.writeFileSync(process.argv[2], `<style>body{margin:0;display:grid;grid-template-columns:repeat(3,1fr);gap:12px;background:#111}svg{background:#0B4A36;border-radius:24px;width:100%}</style>${Object.values(figures).map(draw => svg(draw())).join('')}`);
} else {
  for (const [name, draw] of Object.entries(figures)) fs.writeFileSync(`${OUT}figure_${name}.xml`, vector(draw()));
}
