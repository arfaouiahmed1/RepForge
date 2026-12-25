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
    const head = 'M118 168 C113 167.5 110.5 164 110 160 C110 155 107.5 151.5 104 151.6 C101.6 151.7 100.8 153.6 99.6 154.4 C99 151.8 96.8 151 95.6 152.8 C94.8 150.4 92.6 150 91.4 151.6 C91.2 150 90.4 148 88.6 146.2 C86.6 145 84.6 147.2 82.4 149.8 C80.6 151 79.4 149.6 77 149.4 C66 150.4 59.4 160 60.4 171.6 C61.6 183 72 189 85 188 C96 187.6 104 189 114 190Z';
    const hair = 'M76.6 149.4 C65.6 150.6 58.6 160 59.6 172 C60.8 183.4 71 189.4 86 188 C89.4 184.4 87.4 180.6 84 178.6 C80 176 80.6 170.6 82 166.6 C78 164.4 75.6 156.6 76.6 149.4Z';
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
      <path d="M88.6 176 C94 178.4 103 172.6 109.4 162.4 C111 166 113 168 118 168 L116 190 L90 188Z" fill="var(--shade)"/>
      <path d="M82.4 168.6 c2.8 -3 7 -1.4 6.4 2.6 c-.6 4 -4.4 5.8 -6 3z" fill="var(--shade)"/>
      <path d="M84.6 155 c1.4 1 1.8 2.6 1.6 4 M95.6 153 c-.4 1.6 -.2 2.6 .2 3.6" stroke="var(--hair)" stroke-width="1" fill="none" stroke-linecap="round"/>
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
