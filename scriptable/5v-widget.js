// 5В — Scriptable Widget (Medium / 4×2)
// Установи Scriptable, создай новый Script и вставь весь этот код.
// Расписание автоматически загружается с GitHub Pages; ДЗ можно вписать ниже.

const DATA_URL = "https://g72796468-glitch.github.io/Raspisanie27ios/widget-data.json";
const APP_URL = "https://g72796468-glitch.github.io/Raspisanie27ios/";
const HOMEWORK = [
  // Пример: { subject: "Математика", text: "№ 125, 126" }
];

const COLORS = {
  top: new Color("#20253B"),
  bottom: new Color("#10131F"),
  accent: new Color("#A99BFF"),
  text: new Color("#F7F5FF"),
  muted: new Color("#A9ADC3"),
  green: new Color("#83E1B1"),
  line: new Color("#FFFFFF", 0.13)
};

const widget = new ListWidget();
widget.url = APP_URL;
widget.setPadding(13, 15, 12, 15);
const gradient = new LinearGradient();
gradient.colors = [COLORS.top, COLORS.bottom];
gradient.locations = [0, 1];
widget.backgroundGradient = gradient;
widget.backgroundColor = COLORS.bottom;

function text(parent, value, size, color, bold=false) {
  const t = parent.addText(String(value));
  t.font = bold ? Font.boldSystemFont(size) : Font.systemFont(size);
  t.textColor = color;
  t.lineLimit = 1;
  return t;
}
function mins(s) { const p=s.split(":").map(Number); return p[0]*60+p[1]; }
function dayNum(d) { return d.getDay()===0 ? 7 : d.getDay(); }
function fmtDate(d) { return d.toLocaleDateString("ru-RU",{weekday:"long",day:"numeric",month:"long"}); }

let data;
try {
  const req = new Request(DATA_URL);
  req.timeoutInterval = 8;
  data = await req.loadJSON();
} catch (e) {
  data = {
    lessons: {
      "1":[["Русский язык","каб. 41"],["Классный час",""],["История","каб. 79"],["Литература","каб. 41"],["ИЗО","каб. 75"],["Физкультура","каб. 18"],["Биология","каб. 50"]],
      "2":[["Русский язык","каб. 41"],["История","каб. 79"],["Русский язык","каб. 41"],["Английский язык","каб. 63, 28"],["Информатика","каб. 74"],["Математика","каб. 49"]],
      "3":[["Математика","каб. 49"],["География","каб. 51"],["Труд (технология)","каб. 56, 27"],["Труд (технология)","каб. 56, 27"],["История","каб. 79"],["Литература","каб. 41"]],
      "4":[["Литература","каб. 41"],["Английский язык","каб. 63, 28"],["Русский язык","каб. 41"],["Музыка","каб. 22"],["Математика","каб. 49"]],
      "5":[["Наг. геометрия","каб. 75"],["Английский язык","каб. 63, 28"],["Математика","каб. 49"],["Математика","каб. 49"],["Русский язык","каб. 41"],["Физкультура","каб. 18"]],
      "6":[],"7":[]
    },
    times:[["08:00","08:40"],["09:00","09:40"],["10:00","10:40"],["11:00","11:40"],["12:00","12:40"],["12:50","13:30"],["13:40","14:20"]]
  };
}

const now = new Date();
const day = dayNum(now);
const lessons = data.lessons[String(day)] || [];
const todayMin = now.getHours()*60 + now.getMinutes();
let current = -1, next = -1, done = 0;
for (let i=0; i<lessons.length; i++) {
  const slot = data.times[i];
  if (!slot) continue;
  const start=mins(slot[0]), end=mins(slot[1]);
  if (todayMin >= start && todayMin <= end) current=i;
  if (todayMin < start && next===-1) next=i;
  if (todayMin > end) done++;
}
if (current>=0) next=current;
const progress = lessons.length ? Math.min(1, done/lessons.length) : 1;

const header = widget.addStack();
header.centerAlignContent();
const title = header.addText("5В");
title.font = Font.boldSystemFont(16);
title.textColor = COLORS.text;
header.addSpacer(7);
const date = header.addText(fmtDate(now));
date.font = Font.mediumSystemFont(10);
date.textColor = COLORS.muted;
header.addSpacer();
const tag = header.addText(lessons.length+" уроков");
tag.font = Font.mediumSystemFont(9);
tag.textColor = COLORS.accent;
widget.addSpacer(8);

const content = widget.addStack();
content.layoutHorizontally();
const left = content.addStack();
left.layoutVertically();
left.size = new Size(0, 0);
left.addSpacer(1);
if (current>=0) {
  text(left, "СЕЙЧАС", 8, COLORS.green, true);
  left.addSpacer(3);
  text(left, lessons[current][0], 13, COLORS.text, true);
  text(left, data.times[current][1]+" · каб. "+(lessons[current][1]||"—").replace("каб. ",""), 9, COLORS.muted);
} else if (next>=0) {
  text(left, "СЛЕДУЮЩИЙ УРОК", 8, COLORS.accent, true);
  left.addSpacer(3);
  text(left, lessons[next][0], 13, COLORS.text, true);
  text(left, "Начало в "+data.times[next][0], 9, COLORS.muted);
} else {
  text(left, day>5 ? "ВЫХОДНОЙ" : "УРОКИ ЗАКОНЧИЛИСЬ", 9, COLORS.green, true);
  left.addSpacer(3);
  text(left, "Можно отдыхать ✨", 12, COLORS.text, true);
}
left.addSpacer(7);
const progressRow = left.addStack();
progressRow.centerAlignContent();
const bar = progressRow.addStack();
bar.size = new Size(92, 4);
bar.cornerRadius = 3;
bar.backgroundColor = COLORS.line;
const fill = bar.addStack();
fill.size = new Size(Math.max(3,92*progress),4);
fill.backgroundColor = COLORS.accent;
fill.cornerRadius = 3;
progressRow.addSpacer(5);
text(progressRow, Math.round(progress*100)+"%", 8, COLORS.muted);
content.addSpacer(12);
const divider = content.addStack();
divider.size = new Size(1, 76);
divider.backgroundColor = COLORS.line;
content.addSpacer(10);

const right = content.addStack();
right.layoutVertically();
text(right, "ДАЛЬШЕ", 8, COLORS.muted, true);
right.addSpacer(4);
const first = current>=0 ? current+1 : next;
for (let i=0, shown=0; i<lessons.length && shown<3; i++) {
  if (i<first) continue;
  const row=right.addStack();
  row.centerAlignContent();
  const tm=row.addText(data.times[i][0]);
  tm.font=Font.mediumSystemFont(9); tm.textColor=COLORS.accent;
  row.addSpacer(5);
  const name=row.addText(lessons[i][0]);
  name.font=Font.mediumSystemFont(9); name.textColor=COLORS.text; name.lineLimit=1;
  right.addSpacer(4);
  shown++;
}
if (HOMEWORK.length) {
  widget.addSpacer(5);
  const hw=widget.addStack();
  hw.centerAlignContent();
  text(hw,"ДЗ",8,COLORS.green,true);
  hw.addSpacer(6);
  text(hw,HOMEWORK[0].subject+": "+HOMEWORK[0].text,9,COLORS.text);
}
widget.refreshAfterDate = new Date(Date.now()+15*60*1000);
Script.setWidget(widget);
Script.complete();
