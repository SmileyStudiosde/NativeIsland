const models = [
  {
    "name": "Pixel 7 Pro",
    "code": "cheetah"
  },
  {
    "name": "Pixel 7",
    "code": "panther"
  },
  {
    "name": "Pixel 7a",
    "code": "lynx"
  },
  {
    "name": "Pixel 6",
    "code": "oriole"
  },
  {
    "name": "Pixel 6 Pro",
    "code": "raven"
  },
  {
    "name": "Pixel 6a",
    "code": "bluejay"
  },
  {
    "name": "Pixel 8",
    "code": "shiba"
  },
  {
    "name": "Pixel 8 Pro",
    "code": "husky"
  },
  {
    "name": "Pixel 8a",
    "code": "akita"
  },
  {
    "name": "Pixel 9",
    "code": "tokay"
  },
  {
    "name": "Pixel 9 Pro",
    "code": "caiman"
  },
  {
    "name": "Pixel 9 Pro XL",
    "code": "komodo"
  },
  {
    "name": "Pixel 9 Pro Fold",
    "code": "comet"
  },
  {
    "name": "Pixel 9a",
    "code": "tegu"
  },
  {
    "name": "Pixel 10",
    "code": "frankel"
  },
  {
    "name": "Pixel 10 Pro",
    "code": "blazer"
  },
  {
    "name": "Pixel 10 Pro XL",
    "code": "mustang"
  },
  {
    "name": "Pixel 10 Pro Fold",
    "code": "rango"
  },
  {
    "name": "Pixel 10a",
    "code": "stallion"
  },
  {
    "name": "AOSP Launcher3",
    "code": "com.android.launcher3"
  }
];
const $=q=>document.querySelector(q);
let en=navigator.language.startsWith('en');
try{en=(localStorage.getItem('language')|| (en?'en':'de'))==='en'}catch{}
const tr=(de,english)=>en?english:de;
const modes=[...document.querySelectorAll('.picker button')];
const tracks=[['Afterglow','Nova Lane',215],['Tidal Bloom','Nilo',192],['Orbits','North Arcade',248]];
const state=[{value:84,max:215},{value:294,max:600},{value:78,max:100,paused:true}];
let mode=0,song=0;
function showDevice(){
 const m=models[$('#model').selectedIndex];
 const tested=m.code==='cheetah', aosp=m.name.startsWith('AOSP');
 const result=$('#result');
 const title=document.createElement('strong'),text=document.createElement('p'),scope=document.createElement('code');
 title.textContent=tested?tr('Getestet bis 0.9.0-beta','Tested through 0.9.0-beta'):tr('Experimentell','Experimental');
 text.textContent=tested?'Android 17 · Pixel Launcher 907 · LSPosed API 102':tr('Noch nicht bestätigt. Launcher und System UI müssen die Prüfungen bestehen.','Unverified. Launcher and System UI must pass the runtime checks.');
 scope.textContent=(aosp?'com.android.launcher3':'com.google.android.apps.nexuslauncher')+' + com.android.systemui';
 result.replaceChildren(title,text,scope);
}
models.forEach(m=>$('#model').add(new Option(m.name,m.code)));
$('#model').onchange=showDevice;
const time=n=>Math.floor(n/60)+':'+String(n%60).padStart(2,'0');
function render(){
 const s=state[mode],music=mode===0,battery=mode===2;
 const title=music?tracks[song][0]:battery?tr('Akku','Battery')+' · 78%':time(s.value);
 $('.meta strong').textContent=title;
 $('.meta span').textContent=music?tracks[song][1]:battery?tr('Schnellladen','Fast charging'):s.paused?tr('Pausiert','Paused'):'Timer';
 $('.summary').setAttribute('aria-label',title+' · '+tr('Ansicht wechseln','Toggle preview'));
 $('.timeline time').textContent=battery?'78%':time(s.value);
 $('.timeline time:last-child').textContent=battery?'100%':time(s.max);
 $('progress').max=s.max;
 $('progress').value=s.value;
 $('.screen').classList.toggle('paused',!!s.paused);
 $('#play').setAttribute('aria-label',s.paused?tr('Fortsetzen','Play'):'Pause');
}
function expand(open){
 $('.screen').classList.toggle('compact',!open);
 $('.summary').setAttribute('aria-expanded',String(open));
}
$('.summary').onclick=$('.handle').onclick=()=>expand($('.screen').classList.contains('compact'));
function choose(n){
 mode=n;
 modes.forEach((b,i)=>b.setAttribute('aria-pressed',String(n===i)));
 $('.art').innerHTML=n?'<svg><use href="#'+(n===1?'clock':'power')+'"/></svg>':'';
 $('.island').dataset.mode=n;
 $('.art').style.filter=n?'none':'hue-rotate('+song*100+'deg)';
 $('.island').style.setProperty('--accent',['#ffac92','#ffca72','#86f4cb'][n]);
 $('.controls').hidden=n===2;
 $('#prev').hidden=$('#skip').hidden=n!==0;
 expand(true); render();
}
modes.forEach((b,i)=>b.onclick=()=>choose(i));
function next(delta){
 song=(song+delta+tracks.length)%tracks.length;
 state[0].value=0;state[0].max=tracks[song][2];choose(0);
}
$('#prev').onclick=()=>next(-1);
$('#skip').onclick=()=>next(1);
$('#play').onclick=()=>{
 const s=state[mode];
 if(mode===1&&!s.value)s.value=s.max;
 s.paused=!s.paused;render();
};
function translate(){
 document.documentElement.lang=en?'en':'de';
 document.title='NativeIsland · Dynamic Island '+tr('für','for')+' Android';
 $('#lang').textContent=en?'DE':'EN';
 document.querySelectorAll('[data-en]').forEach(node=>{
  node.dataset.de??=node.textContent;
  node.textContent=tr(node.dataset.de,node.dataset.en);
 });
 showDevice(); render();
}
$('#lang').onclick=()=>{
 en=!en;
 try{localStorage.setItem('language',en?'en':'de')}catch{}
 translate();
};
choose(0);translate();
setInterval(()=>{
 if(document.hidden||state[mode].paused||mode===2)return;
 const s=state[mode];
 if(mode===0 && ++s.value>=s.max) return next(1);
 if(mode===1 && --s.value<=0)s.paused=true;
 render();
},1000);
requestAnimationFrame(()=>requestAnimationFrame(()=>document.body.classList.add('ready')));
