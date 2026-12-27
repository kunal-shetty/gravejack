// Turns the SVG art in index.html into 32px pixel art PNGs. Each pixel takes the most common colour under it.
//   node tools/make_art.mjs
import { readFileSync, writeFileSync, mkdtempSync } from "node:fs";
import { execFileSync } from "node:child_process";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { pathToFileURL, fileURLToPath } from "node:url";
const CHROME = process.env.CHROME || "C:/Program Files/Google/Chrome/Application/chrome.exe";
const html = readFileSync(new URL("../index.html", import.meta.url), "utf8");
const from = html.indexOf("const COL="), to = html.indexOf("/* sound:");
const art = new Function("G", html.slice(from, to) + `
const x='http://www.w3.org/2000/svg',fix=s=>s.replace('<svg ','<svg xmlns="'+x+'" '),o={};
const dead=(s,m)=>Object.entries(m).reduce((a,[f,t])=>a.split(f).join(t),s);
// Spookier versions of the original drawings
Object.assign(ART,{
 stone:'<path d="M14 58V26q0-20 18-20t18 20v32z" fill="#8d92a6"/><path d="M32 17v20M24 24h16" fill="none" stroke-width="4"/><path d="M8 58h48" stroke-width="5" stroke="#4d6b4a"/>',
 ring:dead(ART.ring,{'#ff7a3d':'#e0364f'}),leaf:dead(ART.leaf,{'#5fae6c':'#5b7a4e'}),clover:dead(ART.clover,{'#63b26a':'#7a8a5a','#4b9a5d':'#5f7048','#7cc77f':'#8f9b6a','#2f6b3c':'#5a5038'}),
 jam:'<path d="M14 18h36v34q0 7-7 7H21q-7 0-7-7z" fill="#8fd0b8"/><rect x="16" y="6" width="32" height="11" rx="3" fill="#6b5138"/><path d="M21 34q0-10 11-10t11 10q0 7-5 9v6H26v-6q-5-2-5-9z" fill="#f1ead2"/><circle cx="27" cy="35" r="3" fill="#231d33"/><circle cx="37" cy="35" r="3" fill="#231d33"/>',
 yarn:dead(ART.yarn,{'#7fa98a':'#c9c6d6'}),fan:dead(ART.fan,{'#c9527c':'#3a2d52','#f4b9c9':'#7b5ea8'}),purse:dead(ART.purse,{'#a9713f':'#5a4670','#c98f55':'#7b63a0'}),
 bag:'<path d="M22 4h20l12 16-8 40H18L10 20z" fill="#6b4a34"/><path d="M25 10h14l8 11-6 33H23l-6-33z" fill="#8a6245"/><path d="M32 18v24M25 26h14" stroke-width="4" fill="none"/>',
 whistle:dead(ART.whistle,{'#a7b5cc':'#efe6c8'}),button:dead(ART.button,{'#5573a8':'#7a2f3f','#7f9bcb':'#b04a5c'})});
PA.calm='<path d="M24 6h16v12l8 10v26q0 4-4 4H20q-4 0-4-4V28l8-10z" fill="#d8eef5"/><path d="M17 34h30v20q0 3-3 3H20q-3 0-3-3z" fill="#6fb6e0"/><path d="M32 36v16M25 42h14" stroke="#fff" stroke-width="4"/>';
PA.spark=PA.spark.replace('#ff9466','#a24bff');PA.flask=PA.flask.replace('#ffd98a','#efe6c8');
PA.spare='<path d="M10 40q0-16 14-14 4-14 18-10 14 4 10 18 8 12-6 16H20Q8 52 10 40z" fill="#bfe9ee"/><path d="M22 40q6-6 12 0t12-2" fill="none"/>';
COL.splice(0,4,'#3d55c4','#b81f38','#2c7a45','#6a3b96');
ICON[1]='<path d="M12 1c4 7 8 10 8 15a8 7 0 0 1-16 0c0-5 4-8 8-15z"/>';
ICON[3]='<path fill-rule="evenodd" d="M12 2C6 2 2 6 2 11c0 4 2 6 4 7v4h12v-4c2-1 4-3 4-7 0-5-4-9-10-9zM6 10h4v4H6zm8 0h4v4h-4zm-3 6h2v2h-2z"/>';
for(const k in ART)o['charm_'+k]=[fix(wrapI(ART[k])),32,32];
for(const k in PA)o['item_'+k]=[fix(wrapI(PA[k])),32,32];
ICON.forEach((p,i)=>o['suit_'+i]=['<svg xmlns="'+x+'" viewBox="0 0 24 24" fill="'+COL[i]+'">'+p+'</svg>',16,16]);
MOONP.forEach((p,i)=>o['moon_'+i]=['<svg xmlns="'+x+'" viewBox="0 0 24 24">'+p+'</svg>',16,16]);
o.reaper=['<svg xmlns="'+x+'" viewBox="0 0 96 96"><path d="M84 6v86" stroke="#6b4a34" stroke-width="4"/><path d="M86 10Q58 0 40 14q26-6 46 8z" fill="#c9cfdf"/><path d="M4 96q2-34 20-42Q18 12 46 8q28 4 22 46 18 8 20 42z" fill="#1d1633"/><path d="M24 54Q18 12 46 8q-18 8-14 44z" fill="#34275a"/><path d="M29 38q0-19 17-19t17 19q0 24-17 26-17-2-17-26z" fill="#07050d"/><path d="M33 37q0-14 13-14t13 14q0 8-5 11v9H38v-9q-5-3-5-11z" fill="#efe6c8"/><path d="M36 34h7v8h-7zM49 34h7v8h-7zM45 44h3v4h-3z" fill="#120c1f"/><path d="M38 34h3v3h-3zM51 34h3v3h-3z" fill="#a24bff"/><path d="M40 52v5M44 52v5M48 52v5M52 52v5" stroke="#120c1f" stroke-width="1.6"/><path d="M80 52h9v12h-9z" fill="#efe6c8"/><path d="M80 56h9M80 60h9" stroke="#120c1f" stroke-width="1.4"/></svg>',64,64];
const jar=c=>'<svg xmlns="'+x+'" viewBox="-1 -6 64 64"><g stroke="#231d33" stroke-width="2.2" stroke-linejoin="round"><path d="M20 14h22v5q8 5 8 15 0 14-12 14H24q-12 0-12-14 0-10 8-15z" fill="#d8d3e6"/><path d="M13 32q9-5 18 0t18-1q2 17-11 17H24q-12 0-11-16z" fill="'+c+'"/><rect x="18" y="6" width="26" height="9" rx="3" fill="#a97c50"/></g></svg>';
Object.entries({waxed:'#efe6c8',flaring:'#e0364f',prism:'#9fe6ee',snuff:'#7a7288',spore:'#a3cf86'}).forEach(([k,c])=>o['dust_'+k]=[jar(c),32,32]);
COL.forEach((c,i)=>o['dust_dye_'+i]=[jar(c),32,32]);
o.intro_skull=['<svg xmlns="'+x+'" viewBox="0 0 96 96"><path d="M48 2C20 2 5 20 6 44c0 12 4 18 9 22l3 14 9 3 2 10h38l2-10 9-3 3-14c5-4 9-10 9-22C91 20 76 2 48 2z" fill="#e8dcb8" stroke="#1a0710" stroke-width="3"/><path d="M48 5C26 5 9 20 9 42q8-26 39-30 20 0 34 14Q72 5 48 5z" fill="#fff6d8"/><path d="M83 30q5 26-9 34l-4 14-6 2-1 11h-7l3-14 14-10q12-14 10-37z" fill="#a8926a"/><path d="M17 44q12-8 25 2 3 16-8 21-15 2-19-9-1-8 2-14zM79 44q-12-8-25 2-3 16 8 21 15 2 19-9 1-8-2-14z" fill="#12030a"/><path d="M48 58l-7 15 5-1 2-4 2 4 5 1z" fill="#12030a"/><path d="M30 79h36v12H30z" fill="#1a0710"/><path d="M29 78h6v13h-6zM37 78h6v15h-6zM45 78h6v15h-6zM53 78h6v15h-6zM61 78h6v13h-6z" fill="#fff6d8" stroke="#1a0710" stroke-width="1.6"/><path d="M58 4l-5 11 7 7-6 10M24 13l5 8-6 7" stroke="#1a0710" stroke-width="2" fill="none"/></svg>',96,96];
o.intro_jaw=['<svg xmlns="'+x+'" viewBox="0 0 96 40"><path d="M17 0l9 3 3 12h38l3-12 9-3-3 24-13 14H33L20 24z" fill="#d6c79c" stroke="#1a0710" stroke-width="3"/><path d="M30 33l5 4h26l6-5-4-6H34z" fill="#a8926a"/><path d="M30 5h6v13h-6zM38 3h6v15h-6zM46 3h6v15h-6zM54 3h6v15h-6zM62 5h5v13h-5z" fill="#fff6d8" stroke="#1a0710" stroke-width="1.6"/></svg>',96,40];
o.rite=['<svg xmlns="'+x+'" viewBox="0 0 64 64"><g stroke="#231d33" stroke-width="2.2" stroke-linejoin="round"><path d="M14 8h38v44q0 6-6 6H12q6 0 6-7V14q0-6-4-6z" fill="#d9c7a0"/><circle cx="35" cy="30" r="11" fill="none" stroke="#b81f38" stroke-width="3"/><path d="M35 20l6 17-15-11h18L29 37z" fill="none" stroke="#b81f38"/></g></svg>',32,32];
return o`)(null);
const page = `<body><script>
const art=${JSON.stringify(art)},K=12,out={};
(async()=>{for(const n in art){const [svg,w,h]=art[n],im=new Image();im.width=w*K;im.height=h*K;
 im.src='data:image/svg+xml;charset=utf-8,'+encodeURIComponent(svg.replace('<svg ','<svg width="'+w*K+'" height="'+h*K+'" '));await im.decode();
 const c=document.createElement('canvas');c.width=w*K;c.height=h*K;const x=c.getContext('2d');x.drawImage(im,0,0,w*K,h*K);const d=x.getImageData(0,0,w*K,h*K).data;
 const s=document.createElement('canvas');s.width=w;s.height=h;const y=s.getContext('2d'),q=y.createImageData(w,h);
 for(let j=0;j<h;j++)for(let i=0;i<w;i++){const m=new Map();for(let b=0;b<K;b++)for(let a=0;a<K;a++){const p=4*((j*K+b)*w*K+i*K+a),al=d[p+3],k=al<40?0:((d[p]<<24|d[p+1]<<16|d[p+2]<<8|(al>235?255:al))>>>0);m.set(k,(m.get(k)||0)+1)}
  let v=0,n=-1;m.forEach((c,k)=>{if(c>n){n=c;v=k}});q.data.set([v>>>24,v>>>16&255,v>>>8&255,v&255],4*(j*w+i))}
 y.putImageData(q,0,0);out[n]=s.toDataURL('image/png').split(',')[1]}
 const p=document.createElement('pre');p.id='out';p.textContent=JSON.stringify(out);document.body.replaceChildren(p)})();
</script></body>`;
const dir = mkdtempSync(join(tmpdir(), "art-")), file = join(dir, "art.html");
writeFileSync(file, page);
const dom = execFileSync(CHROME, ["--headless=new", "--disable-gpu", "--user-data-dir=" + join(dir, "p"), "--virtual-time-budget=20000", "--dump-dom", pathToFileURL(file).href], { maxBuffer: 1 << 26, timeout: 60000, stdio: ["ignore", "pipe", "ignore"] }).toString();
const out = JSON.parse(dom.match(/<pre id="out">(.*?)<\/pre>/s)[1]);
const res = fileURLToPath(new URL("../app/src/main/res/drawable-nodpi/", import.meta.url));
for (const n in out) writeFileSync(join(res, n + ".png"), Buffer.from(out[n], "base64"));
console.log(Object.keys(out).length, "images");
