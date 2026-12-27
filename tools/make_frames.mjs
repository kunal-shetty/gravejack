// Draws the 9-slice frames (Android .9.png) at every density. One art pixel is 2dp.
//   node tools/make_frames.mjs
import { writeFileSync, mkdirSync } from "node:fs";
import { deflateSync, crc32 } from "node:zlib";
const S = 16, res = new URL("../app/src/main/res/", import.meta.url);
const hex = (h) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16)).concat(255);
function png(w, h, px) {
  const raw = Buffer.alloc((w * 4 + 1) * h);
  for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) raw.set(px[y * w + x] || [0, 0, 0, 0], y * (w * 4 + 1) + 1 + x * 4);
  const chunk = (t, d) => { const b = Buffer.concat([Buffer.from(t), d]), o = Buffer.alloc(8 + b.length); o.writeUInt32BE(d.length); b.copy(o, 4); o.writeUInt32BE(crc32(b) >>> 0, 4 + b.length); return o; };
  const head = Buffer.alloc(13); head.writeUInt32BE(w); head.writeUInt32BE(h, 4); head[8] = 8; head[9] = 6;
  return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk("IHDR", head), chunk("IDAT", deflateSync(raw)), chunk("IEND", Buffer.alloc(0))]);
}
// Corners are cut in two steps. inner: a second line inside the bevel, left open at the corners.
// edge: outline, lit: top and left bevel, dark: bottom and right bevel, fill, stud: corner stud, lip: thickness under a raised button
function frame({ edge, lit, dark, fill, stud, inner, lip = 0, drop = 0 }) {
  const a = Array(S * S).fill(null), set = (x, y, c) => c && (a[y * S + x] = hex(c)), top = drop, bot = S - 1;
  for (let y = top; y <= bot; y++) for (let x = 0; x < S; x++) {
    const l = x, r = S - 1 - x, t = y - top, b = bot - y, face = b - lip;
    const side = Math.min(l, r), corner = side + Math.min(t, b), inset = Math.min(side, t, face);
    if (corner < 2) continue;
    if (l === 0 || r === 0 || t === 0 || b === 0 || corner === 2) set(x, y, edge);
    else if (face < 1) set(x, y, dark);
    else if (t === 1 || l === 1) set(x, y, lit);
    else if (face === 1 || r === 1) set(x, y, dark);
    else if (inner && inset === 3 && side + Math.min(t, face) > 8) set(x, y, inner);
    else set(x, y, fill);
  }
  if (stud) for (const [cx, cy] of [[2, top + 2], [S - 4, top + 2], [2, bot - 3 - lip], [S - 4, bot - 3 - lip]])
    { set(cx, cy, stud); set(cx + 1, cy, stud); set(cx, cy + 1, stud); set(cx + 1, cy + 1, edge); }
  return a;
}
const P = { l: 5, t: 5, r: 5, b: 5 }, B = { l: 5, t: 2, r: 5, b: 5 };
const FRAMES = {
  panel: [{ edge: "#0a0713", lit: "#5a4a86", dark: "#2c2348", fill: "#17122a", inner: "#2c2348", stud: "#d8ceb0" }, P],
  panel_curse: [{ edge: "#12040a", lit: "#d04562", dark: "#6b1a2f", fill: "#1d0e1c", inner: "#4a1526", stud: "#ff8fa0" }, P],
  slot: [{ edge: "#0a0713", lit: "#1c1533", dark: "#3b2f5c", fill: "#0f0b1c" }, { l: 2, t: 2, r: 2, b: 2 }],
  button_up: [{ edge: "#0a0713", lit: "#6a5a9c", dark: "#1b1432", fill: "#2f2552", lip: 3 }, B],
  button_down: [{ edge: "#0a0713", lit: "#1b1432", dark: "#4a3b75", fill: "#392c60", drop: 3 }, B],
  button_primary_up: [{ edge: "#14062b", lit: "#b98aff", dark: "#3d1773", fill: "#6a2fb5", stud: "#e6d4ff", lip: 3 }, B],
  button_primary_down: [{ edge: "#14062b", lit: "#3d1773", dark: "#9b63ee", fill: "#7d3fd0", stud: "#e6d4ff", drop: 3 }, B],
};
for (const [d, k] of [["mdpi", 2], ["hdpi", 3], ["xhdpi", 4], ["xxhdpi", 6], ["xxxhdpi", 8]]) {
  mkdirSync(new URL(`drawable-${d}/`, res), { recursive: true });
  for (const [name, [spec, pad]] of Object.entries(FRAMES)) {
    const a = frame(spec), n = S * k, w = n + 2, px = Array(w * w).fill(null), ink = [0, 0, 0, 255];
    for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) px[(y + 1) * w + x + 1] = a[Math.floor(y / k) * S + Math.floor(x / k)];
    for (let i = 7 * k; i < 9 * k; i++) { px[i + 1] = ink; px[(i + 1) * w] = ink; } // the part that stretches
    for (let i = pad.l * k; i < n - pad.r * k; i++) px[(w - 1) * w + i + 1] = ink; // the part that holds content
    for (let i = pad.t * k; i < n - pad.b * k; i++) px[(i + 1) * w + w - 1] = ink;
    writeFileSync(new URL(`drawable-${d}/${name}.9.png`, res), png(w, w, px));
  }
}
console.log(Object.keys(FRAMES).length, "frames at 5 densities");
