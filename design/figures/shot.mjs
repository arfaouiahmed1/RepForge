// node shot.mjs                 all figures on one sheet
// node shot.mjs back_squat      one figure, large
// node shot.mjs back_squat 2    the same, zoomed in; then x and y of the middle, from 0 to 1
// Writes out/<name>.png with a headless Chromium browser: set BROWSER if none is found.
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { pathToFileURL } from 'node:url';
import { page } from './build.mjs';
import { figures, HEIGHT, WIDTH } from './figures.mjs';

const [name, zoom = 1, x = 0.5, y = 0.5] = process.argv.slice(2);
if (name && !figures[name]) throw new Error(`Pick one of: ${Object.keys(figures).join(', ')}`);
const roots = [process.env['ProgramFiles(x86)'], process.env.ProgramFiles].filter(Boolean);
const browser = [process.env.BROWSER, ...roots.map(root => path.join(root, 'Microsoft/Edge/Application/msedge.exe')), '/usr/bin/chromium', '/usr/bin/google-chrome']
  .find(file => file && fs.existsSync(file));
if (!browser) throw new Error('Set BROWSER to a Chromium browser');

const out = path.join(import.meta.dirname, 'out');
fs.mkdirSync(out, { recursive: true });
const html = path.join(out, 'page.html'), png = path.join(out, `${name ?? 'all'}.png`);
const w = WIDTH / zoom, h = HEIGHT / zoom;
fs.writeFileSync(html, page(name ? [name] : Object.keys(figures), name && [Math.max(0, x * WIDTH - w / 2), Math.max(0, y * HEIGHT - h / 2), w, h]));
const size = name ? [1360, 1144] : [1500, Math.ceil(Object.keys(figures).length / 3) * 430];
execFileSync(browser, ['--headless', '--disable-gpu', '--hide-scrollbars', `--window-size=${size}`, `--screenshot=${png}`, pathToFileURL(html).href], { stdio: 'ignore' });
console.log(png);
