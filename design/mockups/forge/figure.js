// Exercise figures: smooth silhouettes built from spines with a width on each side.
// limb([[x, y, left, right], ...]) returns one closed path; muscles are clipped to the body.
const Fig = (() => {
  const spline = (p, move) => {
    let d = move ? `M${p[0][0].toFixed(1)} ${p[0][1].toFixed(1)}` : `L${p[0][0].toFixed(1)} ${p[0][1].toFixed(1)}`;
    for (let i = 0; i < p.length - 1; i++) {
      const a = p[i - 1] || p[i], b = p[i], c = p[i + 1], e = p[i + 2] || c;
      d += `C${[b[0] + (c[0] - a[0]) / 6, b[1] + (c[1] - a[1]) / 6, c[0] - (e[0] - b[0]) / 6, c[1] - (e[1] - b[1]) / 6, c[0], c[1]].map(v => v.toFixed(1)).join(' ')}`;
    }
    return d;
  };
  const limb = pts => {
    const L = [], R = [];
    pts.forEach(([x, y, l, r], i) => {
      const a = pts[i - 1] || pts[i], b = pts[i + 1] || pts[i];
      const dx = b[0] - a[0], dy = b[1] - a[1], n = Math.hypot(dx, dy) || 1;
      L.push([x + dy / n * l, y - dx / n * l]);
      R.unshift([x - dy / n * r, y + dx / n * r]);
    });
    return spline(L, true) + spline(R, false) + 'Z';
  };
  let uid = 0;
  const bench = () => {
    const id = 'f' + uid++;
    const thigh = [[238, 170, 19, 19], [262, 168, 21, 20], [290, 168, 18, 17], [312, 172, 14, 13], [324, 182, 12, 13]];
    const shin = [[317, 172, 13, 12], [317, 190, 11, 14], [314, 208, 9, 15], [310, 228, 7.5, 9.5], [307, 252, 7, 7]];
    const arm = [[127, 178, 9, 9], [128, 168, 19, 18], [131, 153, 20, 19], [136, 136, 16, 16], [141, 116, 12.5, 12], [142, 104, 11, 10.5], [140, 90, 12, 11.5], [137, 72, 8.5, 8.5], [135, 54, 6.5, 6.5]];
    const torso = 'M108 189 C104 180 106 166 114 158 C124 146 142 138 160 139 C178 141 190 150 206 153 C222 155 238 149 252 150 C264 154 266 182 256 190 C238 192 222 183 200 182 C176 181 150 191 108 189Z';
    const head = 'M108 160 C105 157 103 157 101 156 C100 153 98 152 96 152 C95 149 93 149 92 147 C90 143 87 143 85 147 C83 150 79 149 76 151 C66 154 60 164 62 174 C64 184 74 189 86 188 C96 188 104 189 114 190 L122 164Z';
    const hair = 'M78 150 C66 153 59 164 61 175 C63 185 74 190 87 188 C90 184 86 180 85 175 C82 173 79 169 80 164 C81 159 80 154 78 150Z';
    const shoe = 'M299 248 C305 251 311 250 315 247 C319 254 330 257 338 262 C342 265 342 270 338 270 L300 270 C296 266 296 254 299 248Z';
    const far = (dx, dy, d) => `<path transform="translate(${dx} ${dy})" d="${d}" fill="var(--far)"/>`;
    return `<svg viewBox="30 0 340 286" role="img" aria-label="Barbell bench press, arms almost locked out. Chest is the main muscle, shoulders and triceps help.">
      <defs>
        <clipPath id="${id}t"><path d="${torso}"/></clipPath><clipPath id="${id}a"><path d="${limb(arm)}"/></clipPath><clipPath id="${id}l"><path d="${limb(thigh)}"/></clipPath>
      </defs>
      <ellipse cx="205" cy="272" rx="150" ry="7" fill="var(--shadow)"/>
      <g fill="var(--steel)">
        <rect x="46" y="92" width="10" height="180" rx="5"/><path d="M50 118h22a5 5 0 0 0 5-5v-9h-7v6H50z"/>
        <rect x="92" y="204" width="10" height="66" rx="4"/><rect x="226" y="204" width="10" height="66" rx="4"/><rect x="82" y="264" width="30" height="8" rx="4"/><rect x="216" y="264" width="30" height="8" rx="4"/><rect x="96" y="232" width="136" height="7" rx="3.5"/>
      </g>
      ${far(20, -5, limb(shin))}${far(20, -5, shoe)}${far(14, -5, limb(thigh))}${far(9, -4, limb(arm))}
      <rect x="66" y="188" width="196" height="18" rx="9" fill="var(--pad)"/><rect x="66" y="198" width="196" height="8" rx="4" fill="var(--padlow)"/>
      <path d="${head}" fill="var(--body)"/><path d="${hair}" fill="var(--hair)"/>
      <path d="M91 168 c3 -3 7 -1 6 3 c-1 4 -5 5 -6 2z" fill="var(--shade)"/>
      <path d="${limb(shin)}" fill="var(--body)"/>
      <path d="M303 196 C300 210 304 226 308 238 C300 228 296 210 303 196Z" fill="var(--shade)"/>
      <path d="${shoe}" fill="var(--shoe)"/><path d="M297 264h43c1 3 0 6-3 6h-37c-2 0-3-3-3-6z" fill="var(--sole)"/>
      <path d="${torso}" fill="var(--body)"/>
      <g clip-path="url(#${id}t)">
        <path d="M100 194 C140 180 180 172 262 178 L262 200 L100 200Z" fill="var(--shade)"/>
        <path d="M112 166 C120 140 160 130 182 142 C186 156 170 168 148 170 C132 171 120 172 112 166Z" fill="var(--prime)"/>
        <path d="M128 150 C146 142 164 143 180 147" stroke="var(--primehi)" stroke-width="3" fill="none" stroke-linecap="round" opacity=".55"/>
        <path d="M192 153 C194 160 194 166 191 171 M206 156 C208 162 208 167 205 172 M178 164 C182 168 183 172 181 176" stroke="var(--shade)" stroke-width="2.4" fill="none" stroke-linecap="round"/>
      </g>
      <path d="${limb(thigh)}" fill="var(--body)"/>
      <path d="M224 152 C240 146 262 146 288 149 C292 160 291 174 287 186 C266 191 246 192 232 190 C222 182 220 162 224 152Z" fill="var(--shorts)"/>
      <path d="M232 190 C246 192 266 191 287 186 C288 183 289 180 289 177 C268 182 246 182 226 178 C227 183 229 188 232 190Z" fill="var(--shortslow)"/>
      <path d="M296 160 C306 161 314 166 318 173" stroke="var(--shade)" stroke-width="2.4" fill="none" stroke-linecap="round"/>
      <path d="${limb(arm)}" fill="var(--body)"/>
      <g clip-path="url(#${id}a)">
        <path d="M104 166 C104 146 114 130 126 124 C140 132 148 146 146 160 C143 176 132 190 122 190 C110 188 104 178 104 166Z" fill="var(--second)"/>
        <path d="M147 168 C150 152 142 138 145 112 C152 104 166 112 164 130 L160 168Z" fill="var(--prime)"/><path d="M112 158 C114 146 119 138 126 132" stroke="var(--primehi)" stroke-width="3" fill="none" stroke-linecap="round" opacity=".6"/>
        <path d="M150 104 C146 92 142 76 140 56 L160 56 L160 106Z" fill="var(--shade)"/>
      </g>
      <g><circle cx="134" cy="46" r="38" fill="var(--plate)"/><circle cx="134" cy="46" r="38" fill="none" stroke="var(--platerim)" stroke-width="5"/>
        <circle cx="134" cy="46" r="24" fill="none" stroke="var(--platerim)" stroke-width="1.6" opacity=".6"/><circle cx="134" cy="46" r="11" fill="var(--steel)"/><circle cx="134" cy="46" r="5" fill="var(--platerim)"/></g>
    </svg>`;
  };
  return { bench };
})();
