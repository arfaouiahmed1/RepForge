// node build.mjs writes the Android vectors. shot.mjs draws the same parts as a picture.
import fs from 'node:fs';
import { fileURLToPath } from 'node:url';
import { figures, WIDTH, HEIGHT } from './figures.mjs';

const OUT = '../../core/equipment/src/main/res/drawable/';
const hex = (color, alpha = 1) => (color.length === 9 ? color : alpha === 1 ? color : `#${Math.round(alpha * 255).toString(16).padStart(2, '0').toUpperCase()}${color.slice(1)}`);

let ids = 0;
const svg = (parts, view = [0, 0, WIDTH, HEIGHT]) => `<svg viewBox="${view.join(' ')}">${parts.map(({ d, fill, stroke, width, alpha, clip }) => {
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

export const page = (names, view) => `<style>body{margin:0;display:grid;grid-template-columns:repeat(${Math.min(3, names.length)},1fr);gap:12px;background:#111}svg{background:#0B4A36;width:100%}</style>${names.map(name => svg(figures[name](), view || undefined)).join('')}`;

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  for (const [name, draw] of Object.entries(figures)) fs.writeFileSync(new URL(`${OUT}figure_${name}.xml`, import.meta.url), vector(draw()));
}
