// 5В — redesigned Scriptable widget
// Save 5v-widget-data.json into «On My iPhone/Scriptable» to use local schedule + homework.
// If no local file exists, fall back to the public baseline schedule.
const DATA_URL = "https://g72796468-glitch.github.io/Raspisanie27ios/widget-data.json";
const APP_URL = "https://g72796468-glitch.github.io/Raspisanie27ios/";
const PURPLE = new Color("#B9A2FF");
const MINT = new Color("#86E2C8");
const BG = new Color("#171426");
const PANEL = new Color("#27223B");
const MUTED = new Color("#AAA4BD");
const WHITE = Color.white();

function dayIndex(date){const d=date.getDay();return d===0?7:d;}
function dateKey(date){return date.getFullYear()+"-"+String(date.getMonth()+1).padStart(2,"0")+"-"+String(date.getDate()).padStart(2,"0");}
function parseTime(value,date){const [h,m]=value.split(":").map(Number);const x=new Date(date);x.setHours(h,m,0,0);return x;}
function addText(parent,value,size,color,bold=false){const t=parent.addText(String(value));t.font=bold?Font.boldSystemFont(size):Font.systemFont(size);t.textColor=color;t.lineLimit=2;return t;}
function addPill(parent,value,color){const t=parent.addText(value);t.font=Font.boldSystemFont(8);t.textColor=color;t.backgroundColor=new Color("#FFFFFF",0.09);t.cornerRadius=7;t.textContainerInset=new Insets(4,7,4,7);return t;}
async function loadData(){
 const fm=FileManager.local(),path=fm.joinPath(fm.documentsDirectory(),"5v-widget-data.json");
 if(fm.fileExists(path)){try{return JSON.parse(fm.readString(path));}catch(e){console.log("Invalid local widget file: "+e);}}
 const req=new Request(DATA_URL);req.timeoutInterval=15;return await req.loadJSON();
}
async function main(){
 const data=await loadData(),now=new Date(),day=dayIndex(now);
 const lessons=(data.schedule||data.lessons||{})[String(day)]||[];
 const times=data.times||[["08:00","08:40"],["09:00","09:40"],["10:00","10:40"],["11:00","11:40"],["12:00","12:40"],["12:50","13:30"],["13:40","14:20"]];
 const names=["","Понедельник","Вторник","Среда","Четверг","Пятница","Суббота","Воскресенье"];
 let current=-1,next=-1;
 for(let i=0;i<lessons.length;i++){if(!times[i])continue;const a=parseTime(times[i][0],now),b=parseTime(times[i][1],now);if(now>=a&&now<b)current=i;else if(now<a&&next<0)next=i;}
 const todaysHw=(data.homework||[]).filter(x=>x.date===dateKey(now)&&!x.done);
 const w=new ListWidget();w.backgroundColor=BG;w.url=APP_URL;w.setPadding(13,14,12,14);
 const head=w.addStack();head.centerAlignContent();addText(head,"5В",15,WHITE,true);head.addSpacer(7);addText(head,"· "+names[day],10,MUTED);head.addSpacer();addPill(head,now.toLocaleTimeString("ru-RU",{hour:"2-digit",minute:"2-digit"}),PURPLE);
 w.addSpacer(10);
 const card=w.addStack();card.layoutVertically();card.backgroundColor=PANEL;card.cornerRadius=15;card.setPadding(11,11,10,11);
 if(!lessons.length){addText(card,"Сегодня уроков нет",15,WHITE,true);addText(card,"Можно немного отдохнуть",9,MUTED);}
 else if(current>=0){
  addPill(card,"СЕЙЧАС ИДЁТ",MINT);card.addSpacer(5);addText(card,lessons[current][0],17,WHITE,true);card.addSpacer(3);addText(card,times[current][0]+"–"+times[current][1]+(lessons[current][1]?" · "+lessons[current][1]:""),9,MUTED);
  const a=parseTime(times[current][0],now).getTime(),b=parseTime(times[current][1],now).getTime();card.addSpacer(7);
  const track=card.addStack();track.size=new Size(0,5);track.backgroundColor=new Color("#49415F");track.cornerRadius=3;const fill=track.addStack();fill.size=new Size(Math.max(2,Math.min(1,(now.getTime()-a)/(b-a))*130),5);fill.backgroundColor=MINT;fill.cornerRadius=3;
  card.addSpacer(5);addText(card,next>=0?"Далее: "+lessons[next][0]+" · "+times[next][0]:"Последний урок на сегодня",9,MUTED);
 }else if(next>=0){
  addPill(card,"СЛЕДУЮЩИЙ УРОК",PURPLE);card.addSpacer(5);addText(card,lessons[next][0],17,WHITE,true);card.addSpacer(3);addText(card,times[next][0]+"–"+times[next][1]+(lessons[next][1]?" · "+lessons[next][1]:""),9,MUTED);
  const mins=Math.max(0,Math.ceil((parseTime(times[next][0],now)-now)/60000));card.addSpacer(6);addText(card,mins<60?"Начало через "+mins+" мин":"Начало в "+times[next][0],10,WHITE,true);
 }else{addText(card,"Уроки закончились",15,WHITE,true);addText(card,lessons.length+" уроков сегодня · до завтра!",9,MUTED);}
 if(todaysHw.length){w.addSpacer(8);const hw=w.addStack();hw.layoutVertically();hw.backgroundColor=new Color("#302940");hw.cornerRadius=12;hw.setPadding(8,10,8,10);const row=hw.addStack();row.centerAlignContent();addText(row,"ДОМАШНЕЕ ЗАДАНИЕ",8,PURPLE,true);row.addSpacer();addPill(row,String(todaysHw.length),MINT);hw.addSpacer(4);addText(hw,todaysHw[0].subject+": "+todaysHw[0].text,9,WHITE);if(todaysHw.length>1)addText(hw,"И ещё "+(todaysHw.length-1)+" заданий",8,MUTED);}
 w.addSpacer();
 const foot=w.addStack();foot.centerAlignContent();addText(foot,"РАСПИСАНИЕ  ·  5В",8,MUTED,true);foot.addSpacer();addText(foot,"ОТКРЫТЬ  ↗",8,PURPLE,true);
 w.refreshAfterDate=new Date(Date.now()+15*60*1000);return w;
}
try{const widget=await main();if(config.runsInWidget)Script.setWidget(widget);else await widget.presentMedium();}
catch(error){const w=new ListWidget();w.backgroundColor=BG;addText(w,"5В · Виджет",15,WHITE,true);w.addSpacer(8);addText(w,"Не удалось загрузить данные",11,MUTED);addText(w,"Проверь файл в Scriptable и интернет.",9,MUTED);w.url=APP_URL;if(config.runsInWidget)Script.setWidget(w);else await w.presentMedium();}
Script.complete();
