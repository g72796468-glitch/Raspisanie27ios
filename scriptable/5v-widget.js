// 5В — Premium Scriptable Widget (Medium)
// Обновлённый стеклянный виджет: текущий урок, следующий урок и прогресс дня.
const DATA_URL="https://g72796468-glitch.github.io/Raspisanie27ios/widget-data.json";
const APP_URL="https://g72796468-glitch.github.io/Raspisanie27ios/";
const HOMEWORK=[];
const C={bg:"#080B18",panel:"#171B30",panel2:"#252744",accent:"#BDA8FF",accent2:"#79DCC6",text:"#F8F6FF",muted:"#A6A9C3",line:"#FFFFFF"};
const w=new ListWidget();w.url=APP_URL;w.setPadding(13,15,12,15);
const grad=new LinearGradient();grad.colors=[new Color("#252044"),new Color("#11182B"),new Color(C.bg)];grad.locations=[0,0.52,1];w.backgroundGradient=grad;
function addText(parent,value,size,color,bold=false){const t=parent.addText(String(value));t.font=bold?Font.boldSystemFont(size):Font.mediumSystemFont(size);t.textColor=new Color(color);t.lineLimit=1;return t}
function mins(s){const p=s.split(":").map(Number);return p[0]*60+p[1]}
function dayNum(d){return d.getDay()||7}
function fmt(d){return d.toLocaleDateString("ru-RU",{weekday:"short",day:"numeric",month:"short"})}
let data;
try{const req=new Request(DATA_URL);req.timeoutInterval=10;data=await req.loadJSON()}catch(e){data=null}
const fallback={lessons:{"1":[["Русский язык","каб. 41"],["Классный час",""],["История","каб. 79"],["Литература","каб. 41"],["ИЗО","каб. 75"],["Физкультура","каб. 18"],["Биология","каб. 50"]],"2":[["Русский язык","каб. 41"],["История","каб. 79"],["Русский язык","каб. 41"],["Английский язык","каб. 63, 28"],["Информатика","каб. 74"],["Математика","каб. 49"]],"3":[["Математика","каб. 49"],["География","каб. 51"],["Труд (технология)","каб. 56, 27"],["Труд (технология)","каб. 56, 27"],["История","каб. 79"],["Литература","каб. 41"]],"4":[["Литература","каб. 41"],["Английский язык","каб. 63, 28"],["Русский язык","каб. 41"],["Музыка","каб. 22"],["Математика","каб. 49"]],"5":[["Наг. геометрия","каб. 75"],["Английский язык","каб. 63, 28"],["Математика","каб. 49"],["Математика","каб. 49"],["Русский язык","каб. 41"],["Физкультура","каб. 18"]],"6":[],"7":[]},times:[["08:00","08:40"],["09:00","09:40"],["10:00","10:40"],["11:00","11:40"],["12:00","12:40"],["12:50","13:30"],["13:40","14:20"]]};
data=data||fallback;const now=new Date(),day=dayNum(now),lessons=data.lessons[String(day)]||[],times=data.times||fallback.times,nowM=now.getHours()*60+now.getMinutes();
let current=-1,next=-1,done=0;
for(let i=0;i<lessons.length;i++){const slot=times[i];if(!slot)continue;const a=mins(slot[0]),b=mins(slot[1]);if(nowM>=a&&nowM<=b)current=i;if(nowM<a&&next<0)next=i;if(nowM>b)done++}
if(current>=0)next=current;
let progress=lessons.length?Math.min(1,done/lessons.length):1;if(current>=0){const slot=times[current];progress=(current+Math.max(0,Math.min(1,(nowM-mins(slot[0]))/(mins(slot[1])-mins(slot[0])))))/lessons.length;}
const header=w.addStack();header.centerAlignContent();
const logo=header.addStack();logo.size=new Size(30,30);logo.cornerRadius=10;logo.backgroundColor=new Color("#8065D5");logo.centerAlignContent();const star=logo.addText("✦");star.font=Font.boldSystemFont(17);star.textColor=new Color("#FFFFFF");
header.addSpacer(8);const heading=header.addStack();heading.layoutVertically();addText(heading,"РАСПИСАНИЕ 5В",9,C.muted,true);heading.addSpacer(2);addText(heading,fmt(now),12,C.text,true);header.addSpacer();
const badge=header.addStack();badge.backgroundColor=new Color(C.panel2);badge.cornerRadius=9;badge.setPadding(5,8,5,8);addText(badge,lessons.length+" уроков",9,C.accent,true);
w.addSpacer(11);
const card=w.addStack();card.layoutVertically();card.backgroundColor=new Color(C.panel,0.88);card.cornerRadius=17;card.setPadding(11,12,10,12);
const label=card.addStack();label.centerAlignContent();const dot=label.addText("●");dot.font=Font.systemFont(7);dot.textColor=new Color(current>=0?C.accent2:C.accent);label.addSpacer(5);addText(label,current>=0?"СЕЙЧАС":"БЛИЖАЙШИЙ УРОК",8,current>=0?C.accent2:C.accent,true);
card.addSpacer(5);
if(current>=0){addText(card,lessons[current][0],17,C.text,true);card.addSpacer(3);addText(card,(lessons[current][1]||"Кабинет не указан")+"  ·  до "+times[current][1]+" · "+Math.max(0,mins(times[current][1])-nowM)+" мин.",9,C.muted)}
else if(next>=0){addText(card,lessons[next][0],17,C.text,true);card.addSpacer(3);addText(card,(lessons[next][1]||"Кабинет не указан")+"  ·  начало "+times[next][0],9,C.muted)}
else{addText(card,day>5?"Сегодня выходной ✨":"Все уроки закончились ✨",15,C.text,true);card.addSpacer(3);addText(card,"Можно немного отдохнуть",9,C.muted)}
card.addSpacer(9);const progressRow=card.addStack();progressRow.centerAlignContent();const track=progressRow.addStack();track.size=new Size(118,5);track.cornerRadius=3;track.backgroundColor=new Color(C.line,0.13);track.layoutHorizontally();const fill=track.addStack();fill.size=new Size(Math.max(2,118*progress),5);fill.cornerRadius=3;fill.backgroundColor=new Color(C.accent);progressRow.addSpacer(7);addText(progressRow,Math.round(progress*100)+"% дня",8,C.muted);
w.addSpacer(9);
const nextTitle=w.addStack();addText(nextTitle,"ДАЛЬШЕ ПО РАСПИСАНИЮ",8,C.muted,true);nextTitle.addSpacer();addText(nextTitle,"ОТКРЫТЬ ↗",8,C.accent,true);
w.addSpacer(5);
const first=current>=0?current+1:next;let shown=0;
for(let i=0;i<lessons.length&&shown<2;i++){if(i<first)continue;const row=w.addStack();row.centerAlignContent();row.backgroundColor=new Color(C.panel,0.62);row.cornerRadius=11;row.setPadding(7,9,7,9);const time=row.addText(times[i][0]);time.font=Font.semiboldSystemFont(9);time.textColor=new Color(C.accent);row.addSpacer(9);const name=row.addText(lessons[i][0]);name.font=Font.mediumSystemFont(10);name.textColor=new Color(C.text);name.lineLimit=1;row.addSpacer();const room=row.addText(lessons[i][1]||"");room.font=Font.systemFont(8);room.textColor=new Color(C.muted);w.addSpacer(4);shown++}
if(!shown){const doneRow=w.addStack();doneRow.centerAlignContent();addText(doneRow,"Больше уроков нет — ты молодец!",9,C.accent2,true)}
if(HOMEWORK.length){w.addSpacer(4);const hw=w.addStack();hw.centerAlignContent();addText(hw,"ДЗ",8,C.accent2,true);hw.addSpacer(6);addText(hw,HOMEWORK[0].subject+": "+HOMEWORK[0].text,9,C.text)}
w.refreshAfterDate=new Date(Date.now()+15*60*1000);Script.setWidget(w);Script.complete();