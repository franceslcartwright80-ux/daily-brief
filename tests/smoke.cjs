const vm = require('node:vm'), fs = require('node:fs'), assert = require('node:assert/strict');
const docs = new URL('../docs/', 'file://' + __filename);
const read = name => fs.readFileSync(new URL(name, docs), 'utf8');
const script = read('index.html').match(/<script>([\s\S]*?)<\/script>/)[1];
const prices = JSON.parse(read('prices.json'));
const manifest = JSON.parse(read('manifest.webmanifest'));
for (const icon of manifest.icons) assert(fs.existsSync(new URL(icon.src, docs)));
assert(prices.rates.food === 3.4 && prices.rates.util === 5.2);
const nodes = {}; let storage, reminder;
function get(id) { return nodes[id] ??= {value:'0',hidden:true,textContent:'',innerHTML:'',querySelector:()=>null,appendChild(){},scrollIntoView(){},addEventListener(n,cb){this[n]=cb},click(){},remove(){}}; }
const env={window:{},document:{getElementById:get,createElement:()=>get('temporary'),body:get('body')},localStorage:{getItem:()=>null,setItem:(k,s)=>storage=JSON.parse(s)},navigator:{},fetch:()=>Promise.reject(),URL:{createObjectURL:b=>(reminder=b,'blob:test')},Blob};
vm.createContext(env); vm.runInContext(script,env);
const values=o=>Object.entries(o).forEach(([k,v])=>get(k).value=v);
values({s_food:'100',s_housing:'300',r_food:'2',r_housing:'4',zip:'48201',rt:'08:00'});
get('go').click();
assert.equal(get('rate').textContent,'3.5% a year');
assert.equal((get('tips').innerHTML.match(/class="tip"/g)||[]).length,7);
assert.match(get('tips').innerHTML,/Michigan help/);
assert.equal(storage.spend.housing,300);
assert.doesNotMatch(get('sms').textContent,/Reply HELP/);
values({s_food:'-100',s_housing:'0'});get('go').click();assert.equal(get('out').hidden,true);
get('rem').click();
reminder.text().then(s=>{assert.match(s,/RRULE:FREQ=DAILY/);assert.match(s,/DTSTART:\d{8}T080000/); console.log('PASS calculation, edge cases, tips, local storage, reminder, JSON and icons');}).catch(e=>{console.error(e);process.exitCode=1});
let enabled=false, chosen='';
env.URLSearchParams=URLSearchParams;
env.location={search:'?daily=1'};
env.window.DailyBriefAndroid={
  getReminder:()=>JSON.stringify({enabled,allowed:true,time:chosen||'08:00'}),
  setReminder:t=>{enabled=true;chosen=t;},
  disableReminder:()=>{enabled=false;}
};
vm.runInContext(script,env);
assert.equal(get('appReminder').hidden,false);
assert.equal(get('calendarReminder').hidden,true);
assert.equal(get('calcResult').hidden,true);
assert.equal((get('tips').innerHTML.match(/class="tip"/g)||[]).length,6);
get('nt').value='17:20';get('notifyOn').click();
assert.equal(chosen,'17:20');
env.window.refreshDailyReminder();
assert.equal(get('appReminderStatus').textContent,'Daily notifications on.');
get('notifyOff').click();
env.window.refreshDailyReminder();
assert.equal(get('appReminderStatus').textContent,'Daily notifications off.');
console.log('PASS Android notification UI bridge, opening six tips without budget, and off toggle');
