// Equipment drawings. Each shows the exact weight the way you would set it up in the gym.
const Gear = (() => {
  const PL = { 25: ['#D7262B', '#fff', 100, 30], 20: ['#1557B0', '#fff', 100, 26], 15: ['#F5B800', '#06281D', 90, 23], 10: ['#1E8E4A', '#fff', 76, 21], 5: ['#fff', '#06281D', 58, 17], 2.5: ['var(--iron)', '#fff', 46, 14], 1.25: ['#9AA2AA', '#06281D', 38, 11] };
  const split = (kg, bar, owned) => {
    let side = (kg - bar) / 2; const out = [];
    for (const p of owned) while (side >= p - 1e-6) { out.push(p); side -= p; }
    return out;
  };
  // One end of a loaded bar. Live plates carry data-act so they can be tapped off.
  const barbell = (plates, W, H, live) => {
    const total = plates.reduce((a, p) => a + PL[p][3], 0);
    const k = live ? Math.min(2.3, (W - 128) / Math.max(1, total)) : H / 104;
    const t = live ? 1.5 : k, x0 = live ? 64 : 24;
    let x = x0;
    let o = `<rect y="${H / 2 - 3.4 * t}" width="${x0}" height="${6.8 * t}" fill="#7F8B93"/><rect y="${H / 2 - 3.4 * t}" width="${x0}" height="${2 * t}" fill="#C6CFD5"/>`;
    if (live) for (let i = 4; i < x0 - 16; i += 4) o += `<path d="M${i} ${H / 2 - 5}v10" stroke="#5E6A72" stroke-width="1"/>`;
    o += `<rect x="${x0}" y="${H / 2 - 5.4 * t}" width="${W - x0 - (live ? 14 : 4)}" height="${10.8 * t}" rx="${2 * t}" fill="#A9B4BB"/><rect x="${x0}" y="${H / 2 - 5.4 * t}" width="${W - x0 - (live ? 14 : 4)}" height="${3.4 * t}" rx="${1.6 * t}" fill="#DCE3E7"/>`;
    o += `<rect x="${x0 - 6 * t}" y="${H / 2 - 9 * t}" width="${6 * t}" height="${18 * t}" rx="${1.6 * t}" fill="#5E6A72"/>`;
    plates.forEach((p, i) => {
      const [c, ink, h, w] = PL[p], ph = H * h / 104, pw = w * k, y = (H - ph) / 2;
      o += `<g ${live ? `data-act="unplate" data-v="${i}" style="cursor:pointer"` : ''}><rect x="${x + .8}" y="${y}" width="${pw - 1.6}" height="${ph}" rx="${Math.min(12, pw * .28)}" fill="${c}"/>`;
      if (live) o += `<rect x="${x + 3}" y="${y + 8}" width="${pw * .16}" height="${ph - 16}" rx="${pw * .08}" fill="#fff" opacity="${p === 5 ? 0 : .28}"/><rect x="${x + pw * .8}" y="${y + 6}" width="${pw * .14}" height="${ph - 12}" rx="${pw * .07}" opacity=".16"/>`;
      if (p === 5) o += `<rect x="${x + 1.4}" y="${y + .6}" width="${pw - 2.8}" height="${ph - 1.2}" rx="${Math.min(12, pw * .28)}" fill="none" stroke="#06281D" stroke-opacity=".35" stroke-width="1.2"/>`;
      if (live && pw > 20) o += `<text transform="translate(${x + pw * .5} ${H / 2}) rotate(-90)" text-anchor="middle" dy=".35em" font-size="${Math.min(27, pw * .56)}" font-weight="850" fill="${ink}">${p}</text>`;
      o += '</g>'; x += pw;
    });
    if (live && plates.length) o += `<rect x="${x + 2}" y="${H / 2 - 19}" width="13" height="38" rx="4" fill="#06281D"/><path d="M${x + 8} ${H / 2 - 19}l10 -14" stroke="#06281D" stroke-width="5" stroke-linecap="round"/>`;
    return `<svg width="${W}" height="${H}" viewBox="0 0 ${W} ${H}" aria-hidden="true">${o}</svg>`;
  };
  // Hex dumbbell; heads grow with the weight.
  const dumbbell = (kg, W, H, live) => {
    const g = Math.min(1, .42 + kg / 75), h = H * .92 * g, w = W * .27 * (.62 + g * .4), gap = W * .3, cx = W / 2, cy = H / 2;
    const hex = (x, c1, c2, c3) => { const q = h * .24, r = Math.min(8, q); return `<path d="M${x + r} ${cy - h / 2}h${w - 2 * r}q${r} 0 ${r} ${r}v${h - 2 * r}q0 ${r} -${r} ${r}h-${w - 2 * r}q-${r} 0 -${r} -${r}v-${h - 2 * r}q0 -${r} ${r} -${r}z" fill="${c1}"/><path d="M${x} ${cy - h / 2 + r}q0 -${r} ${r} -${r}h${w - 2 * r}q${r} 0 ${r} ${r}v${q - r}h-${w}z" fill="${c2}"/><path d="M${x} ${cy + h / 2 - r}q0 ${r} ${r} ${r}h${w - 2 * r}q${r} 0 ${r} -${r}v-${q - r}h-${w}z" fill="${c3}"/>`; };
    const L = cx - gap / 2 - w, R = cx + gap / 2, bh = Math.max(5, H * .11);
    let o = `<rect x="${L + w - 4}" y="${cy - bh / 2}" width="${gap + 8}" height="${bh}" fill="#A9B4BB"/><rect x="${L + w - 4}" y="${cy - bh / 2}" width="${gap + 8}" height="${bh * .34}" fill="#E4EAED"/>`;
    if (live) { for (let i = L + w + 16; i < R - 12; i += 5) o += `<path d="M${i} ${cy - bh / 2 + 2}v${bh - 4}" stroke="#6C7880" stroke-width="1.2"/>`; }
    o += `<rect x="${L + w}" y="${cy - bh * .8}" width="${W * .025}" height="${bh * 1.6}" rx="2" fill="#5E6A72"/><rect x="${R - W * .025}" y="${cy - bh * .8}" width="${W * .025}" height="${bh * 1.6}" rx="2" fill="#5E6A72"/>`;
    o += hex(L, 'var(--iron)', 'var(--ironhi)', 'var(--ironlo)') + hex(R, 'var(--iron)', 'var(--ironhi)', 'var(--ironlo)');
    if (live) o += [L, R].map(x => `<text x="${x + w / 2}" y="${cy}" text-anchor="middle" dy=".35em" font-size="${w * .46}" font-weight="850" fill="#fff" textLength="${String(kg).length > 3 ? w * .8 : ''}">${kg}</text>`).join('').replace(/ textLength=""/g, '');
    return `<svg width="${W}" height="${H}" viewBox="0 0 ${W} ${H}" aria-hidden="true">${o}</svg>`;
  };
  // Weight stack: tap a plate to move the pin. Selected plates lift off the rest.
  const stack = (kg, W, H, live, max = 60, step = 5) => {
    const n = max / step, pins = Math.floor(kg / step), add = kg % step > 0, top = live ? 52 : 7, bottom = live ? 8 : 2;
    const lift = live ? 12 : 3, ph = (H - top - bottom - lift) / n, w = live ? W * .52 : W * .62, x = live ? 34 : (W - w) / 2;
    let o = `<rect x="${x + w * .16}" y="0" width="${live ? 7 : 2.5}" height="${H}" fill="#A9B4BB"/><rect x="${x + w * .84 - (live ? 7 : 2.5)}" y="0" width="${live ? 7 : 2.5}" height="${H}" fill="#A9B4BB"/>`;
    o += `<path d="M${x + w / 2} 0V${top}" stroke="var(--iron)" stroke-width="${live ? 5 : 2}"/>`;
    if (add) o += `<rect x="${x + w * .28}" y="${live ? top - 18 : top - 4}" width="${w * .44}" height="${live ? 16 : 3}" rx="${live ? 5 : 1}" fill="#FF835F"/>` + (live ? `<text x="${x + w / 2}" y="${top - 6}" text-anchor="middle" font-size="11.5" font-weight="800" fill="#06281D">+2.5</text>` : '');
    for (let i = 1; i <= n; i++) {
      const on = i <= pins, y = top + (i - 1) * ph + (on ? 0 : lift);
      o += `<g ${live ? `data-act="pin" data-v="${i * step}" style="cursor:pointer"` : ''}><rect x="${x}" y="${y}" width="${w}" height="${ph - (live ? 2.5 : 1)}" rx="${live ? 5 : 1}" fill="${on ? '#D3F75C' : 'var(--iron)'}"/>`;
      if (live) o += `<text x="${x + 13}" y="${y + ph / 2 - 1}" dy=".35em" font-size="${Math.min(15, ph * .66)}" font-weight="800" fill="${on ? '#06281D' : '#C6CFD5'}">${i * step}</text><circle cx="${x + w / 2}" cy="${y + ph / 2 - 1}" r="3.4" fill="${on ? '#06281D' : '#0E1114'}" opacity=".75"/><rect x="${x}" y="${y}" width="${W - x}" height="${ph}" fill="transparent"/>`;
      if (i === pins && live) o += `<path d="M${x + w / 2} ${y + ph / 2 - 1}H${x + w + 26}" stroke="#FF835F" stroke-width="6" stroke-linecap="round"/><circle cx="${x + w + 36}" cy="${y + ph / 2 - 1}" r="13" fill="#FF835F"/>`;
      o += '</g>';
    }
    return `<svg width="${W}" height="${H}" viewBox="0 0 ${W} ${H}" aria-hidden="true">${o}</svg>`;
  };
  // Pull-up bar with a plate on a belt when weight is added.
  const body = (kg, W, H) => {
    const c = W / 2, r = Math.min(H * .3, 12 + kg * 2.2) * (kg > 0 ? 1 : 0), t = H / 100;
    return `<svg width="${W}" height="${H}" viewBox="0 0 ${W} ${H}" aria-hidden="true"><rect x="${W * .06}" y="${10 * t}" width="${W * .88}" height="${Math.max(3, 7 * t)}" rx="3" fill="#7F8B93"/><rect x="${W * .06}" y="${10 * t}" width="${W * .88}" height="${Math.max(1, 2.4 * t)}" rx="1.5" fill="#DCE3E7"/><rect x="${W * .1}" y="0" width="${4 * t + 1}" height="${12 * t}" fill="#5E6A72"/><rect x="${W * .9 - 4 * t}" y="0" width="${4 * t + 1}" height="${12 * t}" fill="#5E6A72"/>${kg > 0 ? `<path d="M${c - 14 * t} ${17 * t}L${c} ${40 * t}L${c + 14 * t} ${17 * t}" fill="none" stroke="var(--iron)" stroke-width="${Math.max(1.5, 3 * t)}" stroke-dasharray="${5 * t} ${2 * t}"/><circle cx="${c}" cy="${40 * t + r}" r="${r}" fill="#1E8E4A"/><circle cx="${c}" cy="${40 * t + r}" r="${r * .24}" fill="#DCE3E7"/>${H > 150 ? `<text x="${c}" y="${40 * t + r * 1.66}" text-anchor="middle" font-size="${r * .42}" font-weight="850" fill="#fff" dy=".3em">${kg}</text>` : ''}` : ''}</svg>`;
  };
  return { PL, split, barbell, dumbbell, stack, body };
})();
