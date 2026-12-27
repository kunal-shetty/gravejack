// Scores random hands with the rules inside index.html, so the Java rules can be checked against them.
//   node tools/make_fixtures.mjs
import { readFileSync, writeFileSync } from "node:fs";
const html = readFileSync(new URL("../index.html", import.meta.url), "utf8");
const logic = html.match(/<script id="logic">([\s\S]*?)<\/script>/)[1];
const make = new Function(logic + `;
// The two scoring fixes made in the Java version
CHARMS.dial.hand=(x,t,G)=>G.moon===2&&!moonOff(G)&&x.x(2);
CHARMS.xcoin.hand=(x,t,G)=>G.coins>=4&&x.x(2.5);
return ()=>{
 const G=newRun();G.night=1+rnd(7);G.watch=rnd(3);G.moon=rnd(4);G.coins=rnd(30);G.plays=1+rnd(5);G.swaps=rnd(4);
 G.calm=rnd(8)===0;G.stormS=rnd(4);G.storms=shuffle(Object.keys(STORMS)).slice(0,1+rnd(3));
 for(const k in HANDS){G.lv[k]=1+rnd(6);if(rnd(2))G.cnt[k]=rnd(9)}
 G.jinx=pickR(Object.keys(HANDS));G.used=Object.keys(HANDS).filter(()=>rnd(4)===0);
 G.bw=rnd(5)?0:80;G.bx=rnd(5)?1:1.5;
 const ids=shuffle(Object.keys(CHARMS));G.charms=[];
 for(let i=rnd(6);i>0;i--){const m={id:ids.pop(),k:rnd(30),z:rnd(8)===0};if(m.id!=='mirror'&&rnd(3)===0){const o=ids.pop();if(o!=='mirror')m.w={id:o,k:rnd(30)}}G.charms.push(m)}
 const n=1+rnd(5),ranks=1+rnd(13),suits=1+rnd(4),b=2+rnd(14-ranks),run=rnd(4)===0&&n===5,lo=1+rnd(10),cs=[];
 for(let i=0;i<n;i++)cs.push({id:i,r:run?(lo+i===1?14:lo+i):b+rnd(ranks),s:rnd(suits),e:rnd(4)?'':pickR(['waxed','flaring','prism'])});
 shuffle(cs);
 const r=scoreHand(G,cs);
 return {night:G.night,watch:G.watch,moon:G.moon,coins:G.coins,plays:G.plays,swaps:G.swaps,calm:G.calm,stormS:G.stormS,storms:G.storms,lv:G.lv,cnt:G.cnt,
  jinx:G.jinx,used:G.used,bw:G.bw,bx:G.bx,charms:G.charms,cards:cs,
  want:{t:r.t,sc:cs.filter(c=>r.sc.includes(c)).map(c=>c.id),w:r.w,f:r.f,total:r.total,pol:r.pol,dead:!!r.dead,steps:r.steps.map(s=>s.txt.replace('wax','bones').replace('flame','curse')),goal:goal(G),fav:favourite(G),pay:payout(G)}};
}`)();
const cases = Array.from({ length: 3000 }, make), seen = {};
cases.forEach((c) => (seen[c.want.t] = (seen[c.want.t] || 0) + 1));
writeFileSync(new URL("../app/src/test/resources/scores.json", import.meta.url), JSON.stringify(cases));
console.log(cases.length, "cases", seen);
