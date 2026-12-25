const {app,BrowserWindow,ipcMain,safeStorage,dialog,shell}=require('electron');
const {pathToFileURL}=require('url');
const path=require('path'),fs=require('fs');
const {spawnSync}=require('child_process');
const {Client,Authenticator}=require('minecraft-launcher-core');
const {Auth}=require('msmc');
const ROOT=path.join(app.getPath('userData'),'crow'),SF=path.join(ROOT,'state.json');
const UA={'User-Agent':'CrowClient/1.0 (desktop launcher)'};
const get=async u=>{const r=await fetch(u,{headers:UA});if(!r.ok)throw new Error('HTTP '+r.status+' '+u);return r};
const J=async u=>(await get(u)).json();
const ICO=new Map();
async function icon64(u){if(!u)return null;if(ICO.has(u))return ICO.get(u);
  try{const c=new AbortController(),t=setTimeout(()=>c.abort(),8000);const r=await fetch(u,{headers:UA,signal:c.signal});clearTimeout(t);if(!r.ok)throw 0;
    const ty=(r.headers.get('content-type')||'image/png').split(';')[0],b=Buffer.from(await r.arrayBuffer());if(b.length>600000)throw 0;
    const d='data:'+ty+';base64,'+b.toString('base64');ICO.set(u,d);return d}catch(e){return null}}
const DEF={user:null,profiles:[{id:'p1',name:'Crow Default',mc:'1.21.4',inst:{},def:0}],cur:0,skin:null,cape:null,ram:4,acct:null,bg:null,lib:{skin:[],cape:[]}};
let FAST=false;
try{const H=require('minecraft-launcher-core/components/handler'),orig=H.prototype.checkSum;
  /* MCLC re-hashes ~3000 asset files on EVERY launch. After one fully verified launch we only check that the file exists. */
  H.prototype.checkSum=function(hash,file){if(!FAST)return orig.call(this,hash,file);try{return Promise.resolve(fs.statSync(file).size>0)}catch(e){return Promise.resolve(false)}}}catch(e){}
async function fabricProfile(mc){const cf=path.join(ROOT,'fabric-'+mc+'.json');
  try{const c=JSON.parse(fs.readFileSync(cf,'utf8'));if(Date.now()-c.t<6*3600e3)return c.p}catch(e){}
  try{const lvs=await J(`https://meta.fabricmc.net/v2/versions/loader/${mc}`);if(!lvs.length)throw new Error('Fabric does not support Minecraft '+mc+' yet. Pick another version in Profiles.');
    const p=await J(`https://meta.fabricmc.net/v2/versions/loader/${mc}/${lvs[0].loader.version}/profile/json`);fs.mkdirSync(ROOT,{recursive:true});fs.writeFileSync(cf,JSON.stringify({t:Date.now(),p}));return p}
  catch(err){try{return JSON.parse(fs.readFileSync(cf,'utf8')).p}catch(e){throw err}}}
let win;const log=t=>win&&win.webContents.send('log',String(t));
const instDir=id=>path.join(ROOT,'instances',id);
const FOLDER={mod:'mods',resourcepack:'resourcepacks',shader:'shaderpacks'};
async function installProject(id,type,mc,inst,files,seen){
  if(seen.has(id))return;seen.add(id);
  const q=new URLSearchParams({game_versions:JSON.stringify([mc])});
  if(type==='mod')q.set('loaders',JSON.stringify(['fabric']));
  const vs=await J(`https://api.modrinth.com/v2/project/${id}/version?${q}`);
  if(!vs.length)throw new Error('No compatible version for '+mc);
  const v=vs[0],f=v.files.find(x=>x.primary)||v.files[0];
  const dir=path.join(inst,FOLDER[type]);fs.mkdirSync(dir,{recursive:true});
  const fp=path.join(dir,f.filename);fs.writeFileSync(fp,Buffer.from(await (await get(f.url)).arrayBuffer()));files.push(fp);
  if(type==='mod')for(const d of v.dependencies||[])if(d.dependency_type==='required'&&d.project_id)await installProject(d.project_id,'mod',mc,inst,files,seen).catch(()=>{});
}

const seal=t=>safeStorage.isEncryptionAvailable()?'e:'+safeStorage.encryptString(t).toString('base64'):'p:'+Buffer.from(t).toString('base64');
const unseal=t=>t.startsWith('e:')?safeStorage.decryptString(Buffer.from(t.slice(2),'base64')):Buffer.from(t.slice(2),'base64').toString();
const readState=()=>{try{return JSON.parse(fs.readFileSync(SF,'utf8'))}catch(e){return JSON.parse(JSON.stringify(DEF))}};
/* Java: find the major version and compare with what the Minecraft version needs */
function javaMajor(jp){try{const r=spawnSync(jp||'java',['-version'],{encoding:'utf8',timeout:8000});if(r.error)return null;const t=(r.stderr||'')+(r.stdout||''),m=/version "(\d+)(?:\.(\d+))?/.exec(t);if(!m)return null;return m[1]==='1'?+m[2]:+m[1]}catch(e){return null}}
function javaNeeded(mc){const p=mc.split('.').map(Number),mj=p[0]||1,mi=p[1]||0,pa=p[2]||0;if(mj>=26)return 25;return mi>=21||(mi===20&&pa>=5)?21:mi>=18?17:mi===17?16:8}
async function msToken(rt){
  const am=new Auth('select_account');
  const xbox=rt?await am.refresh(rt):await am.launch('electron',{width:520,height:700,title:'Sign in with Microsoft'});
  const mc=await xbox.getMinecraft();
  return {mc,rt:xbox.save()};
}
ipcMain.handle('ms:login',async()=>{
  try{
    const {mc,rt}=await msToken();
    if(!mc.profile||!mc.profile.name)throw new Error('This Microsoft account does not own Minecraft Java Edition.');
    let skin=null;try{const sk=(mc.profile.skins||[]).find(x=>x.state==='ACTIVE')||(mc.profile.skins||[])[0];if(sk)skin=await icon64(sk.url)}catch(e){}
    return {ok:true,name:mc.profile.name,uuid:mc.profile.id,rt:seal(rt),skin};
  }catch(err){
    const m=String(err&&err.message||err);
    return {ok:false,error:/cancel|closed|window/i.test(m)?'Sign-in was cancelled.':m};
  }});

ipcMain.handle('bg:list',()=>{try{return fs.readdirSync(path.join(__dirname,'assets','bg'))}catch(e){return []}});
ipcMain.handle('verify:reset',()=>{try{const g=path.join(ROOT,'game');for(const f of fs.readdirSync(g))if(f.startsWith('.verified-'))fs.rmSync(path.join(g,f))}catch(e){}return true});
ipcMain.handle('steve:local',()=>'data:image/png;base64,'+fs.readFileSync(path.join(__dirname,'assets','steve.png')).toString('base64'));
ipcMain.handle('open:folder',()=>{fs.mkdirSync(ROOT,{recursive:true});return shell.openPath(ROOT)});
/* find the real skin of a Minecraft username (Mojang public API) */
ipcMain.handle('skin:lookup',async(e,name)=>{
  try{if(!/^[A-Za-z0-9_]{3,16}$/.test(String(name)))return null;
    const u=await J('https://api.mojang.com/users/profiles/minecraft/'+name);
    const p=await J('https://sessionserver.mojang.com/session/minecraft/profile/'+u.id);
    const tx=(p.properties||[]).find(x=>x.name==='textures');if(!tx)return null;
    const t=JSON.parse(Buffer.from(tx.value,'base64').toString()),su=t.textures&&t.textures.SKIN&&t.textures.SKIN.url;
    return su?await icon64(su):null;}catch(err){return null}});
/* live status of a server (players online) */
ipcMain.handle('server:status',async(e,ip)=>{
  try{if(!/^[\w.-]+(:\d{1,5})?$/.test(String(ip)))return null;
    const c=new AbortController(),t=setTimeout(()=>c.abort(),7000);
    const r=await fetch('https://api.mcsrvstat.us/3/'+ip,{headers:UA,signal:c.signal});clearTimeout(t);if(!r.ok)return null;
    const d=await r.json();return {online:!!d.online,players:d.players?d.players.online:0,max:d.players?d.players.max:0,version:d.version||''};}catch(err){return null}});
ipcMain.handle('state:get',()=>readState());
ipcMain.handle('profile:delete',(e,id)=>{try{if(/^[\w-]+$/.test(String(id)))fs.rmSync(instDir(id),{recursive:true,force:true})}catch(err){}});
ipcMain.handle('java:pick',async()=>{const r=await dialog.showOpenDialog(win,{title:'Choose java executable (java.exe / javaw.exe)',properties:['openFile']});return r.canceled||!r.filePaths[0]?null:r.filePaths[0]});
ipcMain.handle('state:set',(e,s)=>{fs.mkdirSync(ROOT,{recursive:true});fs.writeFileSync(SF,JSON.stringify(s))});
ipcMain.handle('versions',async()=>(await J('https://launchermeta.mojang.com/mc/game/version_manifest_v2.json')).versions.filter(v=>v.type==='release').slice(0,20).map(v=>v.id));
ipcMain.handle('search',async(e,{q,type,mc,sort})=>{
  const f=[[`project_type:${type}`],[`versions:${mc}`]];if(type==='mod')f.push(['categories:fabric']);
  const p=new URLSearchParams({query:q||'',facets:JSON.stringify(f),limit:'36',index:sort||(q?'relevance':'downloads')});
  const hits=(await J('https://api.modrinth.com/v2/search?'+p)).hits;
  return Promise.all(hits.map(async h=>({id:h.project_id,slug:h.slug,title:h.title,icon:await icon64(h.icon_url),color:h.color,author:h.author,downloads:h.downloads,follows:h.follows,desc:h.description,cats:(h.display_categories||h.categories||[]).slice(0,3),loaders:(h.categories||[]).filter(c=>['fabric','quilt','forge','neoforge'].includes(c)),updated:h.date_modified,type})));
});
ipcMain.handle('install',async(e,{id,type,mc,pid})=>{const files=[];await installProject(id,type,mc,instDir(pid),files,new Set());return files});
ipcMain.handle('defaults',async(e,{mc,pid})=>{
  const out=[];for(const slug of ['fabric-api','sodium','lithium','ferrite-core','entityculling','immediatelyfast','modmenu','axolotlclient']){
    try{log('Installing '+slug);const p=await J('https://api.modrinth.com/v2/project/'+slug),files=[];
      await installProject(p.id,'mod',mc,instDir(pid),files,new Set());out.push({id:p.id,title:p.title,icon:await icon64(p.icon_url),files});}
    catch(err){log('Skipped '+slug+': '+err.message)}}
  return out;});
ipcMain.handle('remove',(e,files)=>files.forEach(f=>{try{fs.unlinkSync(f)}catch(x){}}));
ipcMain.handle('launch',async(e,{mc,id,user,ram,java,server,w,h,full,jvm,hide})=>{
  const need=javaNeeded(mc),have=javaMajor(java);
  if(have===null)throw new Error('Java was not found. Install Java '+need+' (Temurin) or set the Java path in Settings.');
  if(have<need)throw new Error('Minecraft '+mc+' needs Java '+need+' but Java '+have+' was found. Install Java '+need+' or set its path in Settings.');
  let auth;const st=readState();
  if(st.acct&&st.acct.type==='ms'){
    log('Refreshing Microsoft session');
    const {mc:tk,rt}=await msToken(unseal(st.acct.rt));
    st.acct.rt=seal(rt);fs.mkdirSync(ROOT,{recursive:true});fs.writeFileSync(SF,JSON.stringify(st));
    auth=tk.mclc();
  }else auth=Authenticator.getAuth(user);
  const prof=await fabricProfile(mc);
  const game=path.join(ROOT,'game'),vd=path.join(game,'versions',prof.id);
  fs.mkdirSync(vd,{recursive:true});fs.writeFileSync(path.join(vd,prof.id+'.json'),JSON.stringify(prof));
  const gd=instDir(id);fs.mkdirSync(gd,{recursive:true});
  const l=new Client();l.on('debug',log);l.on('data',log);const lastP={};l.on('progress',p=>{const pc=p.total?Math.floor(p.task*20/p.total):0;if(lastP[p.type]!==pc){lastP[p.type]=pc;log(`Downloading ${p.type} ${p.task}/${p.total}`)}});
  const mk=path.join(game,'.verified-'+prof.id);FAST=fs.existsSync(mk);
  l.on('close',c=>{log('Game closed ('+c+')');if(hide&&win&&!win.isDestroyed())win.restore()});
  const opts={authorization:auth,root:game,version:{number:mc,type:'release',custom:prof.id},memory:{max:ram+'G',min:(ram>=4?'2G':'1G')},javaPath:java||'java',overrides:{gameDirectory:gd,maxSockets:16}};
  if(full)opts.window={fullscreen:true};else if(+w>0&&+h>0)opts.window={width:+w,height:+h};
  const ja=String(jvm||'').trim().split(/\s+/).filter(Boolean);opts.customArgs=ja.length?ja:['-XX:+UseG1GC','-XX:+ParallelRefProcEnabled','-XX:MaxGCPauseMillis=200','-XX:+DisableExplicitGC','-Xshare:auto'];
  if(server&&/^[\w.-]+(:\d{1,5})?$/.test(String(server))){const [host,port]=String(server).split(':'),mi=+mc.split('.')[1]||0,mj=+mc.split('.')[0]||1;
    opts.customLaunchArgs=(mj>=26||mi>=20)?['--quickPlayMultiplayer',String(server)]:['--server',host].concat(port?['--port',port]:[]);log('Joining '+server)}
  const r=await l.launch(opts);
  if(!r)throw new Error('Launch failed. Check that Java is installed.');
  try{fs.writeFileSync(mk,String(Date.now()))}catch(e){}
  log('Game started');if(hide&&win)win.minimize();});
app.whenReady().then(()=>{
  win=new BrowserWindow({width:1240,height:780,minWidth:980,minHeight:620,backgroundColor:'#070708',autoHideMenuBar:true,icon:path.join(__dirname,'assets/logo.png'),webPreferences:{preload:path.join(__dirname,'preload.js'),contextIsolation:true}});
  win.loadFile('index.html');});
app.on('window-all-closed',()=>app.quit());
