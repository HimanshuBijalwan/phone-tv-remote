// Finds the channel somebody said. Google writes Hindi speech in Devanagari ("स्टार प्लस"), the list is in English letters, so both are turned into sounds and compared.
const Say=(()=>{
const C={क:'k',ख:'k',ग:'g',घ:'g',ङ:'n',च:'c',छ:'c',ज:'j',झ:'j',ञ:'n',ट:'t',ठ:'t',ड:'d',ढ:'d',ण:'n',त:'t',थ:'t',द:'d',ध:'d',न:'n',प:'p',फ:'f',ब:'b',भ:'b',म:'m',य:'y',र:'r',ल:'l',व:'v',श:'s',ष:'s',स:'s',ह:'h',ळ:'l'},
V={अ:'a',आ:'a',इ:'i',ई:'i',उ:'u',ऊ:'u',ए:'e',ऐ:'e',ओ:'o',औ:'o',ऑ:'o',ऍ:'e',ऋ:'ri'},M={'ा':'a','ि':'i','ी':'i','ु':'u','ू':'u','े':'e','ै':'e','ो':'o','ौ':'o','ॉ':'o','ॅ':'e','ृ':'ri'},
L={a:'e',b:'bi',c:'si',d:'di',e:'i',f:'ef',g:'ji',h:'ec',i:'ai',j:'je',k:'ke',l:'el',m:'em',n:'en',o:'o',p:'pi',q:'kyu',r:'ar',s:'es',t:'ti',u:'yu',v:'vi',w:'dablyu',x:'eks',y:'vai',z:'jed'};
function roman(w){w=w.normalize('NFD').replace(/\u093c/g,'').normalize('NFC');let o='';for(let i=0;i<w.length;i++){const c=w[i],n=w[i+1];if(C[c]){o+=C[c];if(M[n]){o+=M[n];i++}else if(n=='\u094d')i++;else if(n&&/[\u0904-\u0939\u0902\u0901]/.test(n))o+='a'}else if(V[c])o+=V[c];else if(c=='\u0902'||c=='\u0901')o+='n';else if(/[०-९]/.test(c))o+='०१२३४५६७८९'.indexOf(c);else if(/[a-z0-9]/i.test(c))o+=c}return o}
const NUM={nain:'9',nine:'9',tu:'2',tv:'tivi',ethin:'18',etin:'18',eighteen:'18',tventi:'20',twenty:'20',nevs:'nyuj',nyus:'nyuj',dijni:'disni'};
function latin(w,caps){w=w.toLowerCase();if(caps||w.length<5&&!/[aeiouy]/.test(w)&&/[a-z]/.test(w))return[...w].map(c=>L[c]||c).join('');
return w.replace(/tion/,'san').replace(/ey$/,'i').replace(/ph/g,'f').replace(/sh|sch/g,'s').replace(/ch/g,'c').replace(/ck/g,'k').replace(/c(?=[eiy])/g,'s').replace(/^c(?=[aourlk])|(?<!^)c(?=[aourlt])/g,m=>'k').replace(/([bdgjkpt])h/g,'$1').replace(/x/g,'ks').replace(/q/g,'k').replace(/w/g,'v').replace(/z/g,'j').replace(/ee/g,'i').replace(/oo/g,'u').replace(/y$/,'i')}
const split=s=>s.replace(/&/g,' and ').replace(/\+/g,' plus ').replace(/([a-z\u0900-\u0965])(\d)/gi,'$1 $2').replace(/(\d)([a-z\u0900-\u0965])/gi,'$1 $2').split(/[^A-Za-z0-9\u0900-\u096f]+/).filter(Boolean);
const word=(w,caps)=>{const r=/[\u0900-\u096f]/.test(w)?roman(w):latin(w,caps);return(NUM[r]||r).replace(/(.)\1+/g,(m,c)=>/\d/.test(c)?m:c)};
const QUAL=/^(hd|sd|एचडी|एसडी|hindi|हिंदी|हिन्दी|channel|चैनल)$/i;
// What people call them, where Jio's own name differs.
const ALSO={'Sony SAB':['SAB TV'],'Sony SAB HD':['SAB TV'],'SET HD':['Sony TV','Sony','Sony Entertainment'],'Set SD':['Sony TV','Sony','Sony Entertainment'],'ABP News India':['ABP News'],'News 18 India':['News 18']},bare=x=>x.length>7&&x.endsWith('tivi')?x.slice(0,-4):x;
const sound=(s,caps)=>split(s).filter(w=>!QUAL.test(w)).map(w=>word(w,caps&&/^[A-Z]{2,4}$/.test(w))).join('');
const vow=c=>/[aeiouy]/.test(c),wt=c=>vow(c)?.3:c=='h'?.4:1,near=(a,b)=>a==b?0:vow(a)&&vow(b)?.15:/[sjz]/.test(a)&&/[sjz]/.test(b)||/[bv]/.test(a)&&/[bv]/.test(b)||/[dt]/.test(a)&&/[dt]/.test(b)||/[kgc]/.test(a)&&/[kgc]/.test(b)?.4:Math.max(1,wt(a)+wt(b)-.4);
function like(a,b){if(!a||!b)return 0;let p=[0];for(const c of b)p.push(p[p.length-1]+wt(c));const tb=p[b.length];let ta=0;for(const x of a){const q=[p[0]+wt(x)];for(let j=0;j<b.length;j++)q.push(Math.min(p[j]+near(x,b[j]),p[j+1]+wt(x),q[j]+wt(b[j])));p=q;ta+=wt(x)}return 1-p[b.length]/Math.max(ta,tb,1.2)}
const DO=/(^|\s)(laga(o|na|do|iye)?|lagaa?o|chala(o|na|do)?|khol(o|na|do)?|dikha(o|na|do)?|play|open|watch|channel|chanel|लगा(ओ|ओं|ना|इए|दो)?|चला(ओ|ओं|ना|इए|दो)?|खोल(ो|ना|दो)?|दिखा(ओ|ना|दो)?|चैनल|प्ले|ओपन)(?=\s|$)/gi,
REST=/(^|\s)(please|plz|zara|jara|par|pe|ko|ka|ki|wala|vala|do|de|dena|dekhna|hai|karo|kar|प्लीज|ज़रा|जरा|पर|पे|को|का|की|वाला|दो|दे|देना|देखना|है|करो|कर)(?=\s|$)/gi,
HEAD=/^\s*(tv|टीवी)\s+(par|pe|mein|me|पर|पे|में)\s+/i;
const BACK=/^\s*(pichh?la|purana|last|previous|पिछला|पुराना|लास्ट|पहले वाला|pehle wala)(\s+(channel|chanel|चैनल))?\s*$/i;
const strip=q=>{q=q.replace(HEAD,'');for(let i=0;i<3;i++)q=q.replace(DO,' ').replace(REST,' ');return q.trim()};
return{sound,like,
/** {last:1}, {c:channel} or null. sure: the person asked for a channel, not a video. */
find(all,chs,sure,better){const heard=all.map(q=>({q,s:strip(q),yes:sure||new RegExp(DO.source,'i').test(q)}));if(heard.some(h=>/you\s?tube|यू\s?ट्यूब/i.test(h.q)))return null;
if(BACK.test(all[0].replace(REST,' ').replace(new RegExp('\\s(लगाओ|lagao|laga|लगा|चलाओ|chalao)(?=\\s|$)','gi'),' ')))return{last:1};
let best=null;for(const c of chs){const n=[...new Set([c[1],...(ALSO[c[1]]||[])].flatMap(x=>[sound(x),sound(x,1)]))];for(let i=0;i<heard.length;i++){const h=heard[i],s=sound(h.s);if(!s)continue;const v=Math.max(...n.map(x=>Math.max(like(s,x),bare(s)!=s||bare(x)!=x?like(bare(s),bare(x))-.04:0)))-i*.02,hd=/\b(hd)\b|एचडी/i.test(h.q)&&/\bHD\b/i.test(c[1])?.01:0;
if(!h.yes&&c[4]!=1||v<(!h.yes?.9:c[4]!=1||s.length<8?.92:.82))continue;if(!best||v+hd>best.v+.001||Math.abs(v+hd-best.v)<=.001&&better(c,best.c)<0)best={c,v:v+hd}}}return best}}})();
