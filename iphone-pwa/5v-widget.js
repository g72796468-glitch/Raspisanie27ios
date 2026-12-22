// 5В — iPhone Home Screen Widget for Scriptable
// Install: Scriptable → + → paste this file → name it "5В"
// Add a Scriptable widget to the Home Screen and select this script.
const DATA_URL = "https://g72796468-glitch.github.io/Raspisanie27ios/widget-data.json";
const APP_URL = "https://g72796468-glitch.github.io/Raspisanie27ios/";
const PURPLE = new Color("#A78BFA");
const BG = new Color("#171426");
const MUTED = new Color("#AAA4BD");
const WHITE = Color.white();

function dayIndex(date) {
  const d = date.getDay();
  return d === 0 ? 7 : d;
}
function parseTime(value, date) {
  const [h, m] = value.split(":").map(Number);
  const x = new Date(date);
  x.setHours(h, m, 0, 0);
  return x;
}
function addText(parent, value, size, color, bold = false) {
  const t = parent.addText(value);
  t.font = bold ? Font.boldSystemFont(size) : Font.systemFont(size);
  t.textColor = color;
  return t;
}
function addProgress(parent, value) {
  const row = parent.addStack();
  row.size = new Size(0, 5);
  row.backgroundColor = new Color("#39334D");
  row.cornerRadius = 3;
  const fill = row.addStack();
  fill.size = new Size(Math.max(2, Math.min(1, value) * 120), 5);
  fill.backgroundColor = PURPLE;
  fill.cornerRadius = 3;
}
async function main() {
  const req = new Request(DATA_URL);
  req.timeoutInterval = 15;
  const data = await req.loadJSON();
  const now = new Date();
  const day = dayIndex(now);
  const dayNames = ["", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"];
  const lessons = data.lessons[String(day)] || [];
  const times = data.times || [];
  let current = -1, next = -1;
  for (let i = 0; i < lessons.length; i++) {
    if (!times[i]) continue;
    const start = parseTime(times[i][0], now);
    const end = parseTime(times[i][1], now);
    if (now >= start && now < end) current = i;
    else if (now < start && next === -1) next = i;
  }
  const w = new ListWidget();
  w.backgroundColor = BG;
  w.url = APP_URL;
  w.setPadding(14, 15, 13, 15);
  const head = w.addStack();
  head.centerAlignContent();
  addText(head, "5В", 15, WHITE, true);
  head.addSpacer(6);
  addText(head, "· " + dayNames[day], 11, MUTED);
  head.addSpacer();
  addText(head, now.toLocaleTimeString("ru-RU", {hour:"2-digit", minute:"2-digit"}), 11, PURPLE, true);
  w.addSpacer(10);
  if (lessons.length === 0) {
    addText(w, "Сегодня уроков нет", 16, WHITE, true);
    w.addSpacer(4);
    addText(w, "Можно немного отдохнуть", 10, MUTED);
  } else if (current >= 0) {
    addText(w, "СЕЙЧАС ИДЁТ", 9, PURPLE, true);
    w.addSpacer(4);
    addText(w, lessons[current][0], 18, WHITE, true);
    w.addSpacer(3);
    addText(w, times[current][0] + "–" + times[current][1] + (lessons[current][1] ? "  ·  " + lessons[current][1] : ""), 10, MUTED);
    const start = parseTime(times[current][0], now).getTime();
    const end = parseTime(times[current][1], now).getTime();
    w.addSpacer(8);
    addProgress(w, (now.getTime() - start) / (end - start));
    w.addSpacer(5);
    addText(w, next >= 0 ? "Далее: " + lessons[next][0] + " · " + times[next][0] : "Это последний урок на сегодня", 10, MUTED);
  } else if (next >= 0) {
    addText(w, "СЛЕДУЮЩИЙ УРОК", 9, PURPLE, true);
    w.addSpacer(4);
    addText(w, lessons[next][0], 18, WHITE, true);
    w.addSpacer(3);
    addText(w, times[next][0] + "–" + times[next][1] + (lessons[next][1] ? "  ·  " + lessons[next][1] : ""), 10, MUTED);
    const mins = Math.max(0, Math.ceil((parseTime(times[next][0], now) - now) / 60000));
    w.addSpacer(8);
    addText(w, mins < 60 ? "Начало через " + mins + " мин" : "Начало в " + times[next][0], 11, WHITE, true);
  } else {
    addText(w, "Уроки закончились", 16, WHITE, true);
    w.addSpacer(4);
    addText(w, lessons.length + " уроков сегодня · до завтра!", 10, MUTED);
  }
  w.addSpacer();
  const foot = w.addStack();
  foot.addSpacer();
  addText(foot, "ОТКРЫТЬ РАСПИСАНИЕ  ↗", 8, PURPLE, true);
  w.refreshAfterDate = new Date(Date.now() + 15 * 60 * 1000);
  return w;
}
try {
  const widget = await main();
  if (config.runsInWidget) Script.setWidget(widget);
  else await widget.presentMedium();
} catch (error) {
  const w = new ListWidget();
  w.backgroundColor = BG;
  addText(w, "5В · Виджет", 15, WHITE, true);
  w.addSpacer(8);
  addText(w, "Не удалось загрузить расписание", 11, MUTED);
  addText(w, "Проверь интернет и обнови виджет.", 10, MUTED);
  w.url = APP_URL;
  if (config.runsInWidget) Script.setWidget(w);
  else await w.presentMedium();
}
Script.complete();
