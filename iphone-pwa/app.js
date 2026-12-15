const schedule={
  1:[["Русский язык","каб. 41"],["Классный час",""],["История","каб. 79"],["Литература","каб. 41"],["ИЗО","каб. 75"],["Физкультура","каб. 18"],["Биология","каб. 50"]],
  2:[["Русский язык","каб. 41"],["История","каб. 79"],["Русский язык","каб. 41"],["Английский язык","каб. 63, 28"],["Информатика","каб. 74"],["Математика","каб. 49"]],
  3:[["Математика","каб. 49"],["География","каб. 51"],["Труд (технология)","каб. 56, 27"],["Труд (технология)","каб. 56, 27"],["История","каб. 79"],["Литература","каб. 41"]],
  4:[["Литература","каб. 41"],["Английский язык","каб. 63, 28"],["Русский язык","каб. 41"],["Музыка","каб. 22"],["Математика","каб. 49"]],
  5:[["Наг. геометрия","каб. 75"],["Английский язык","каб. 63, 28"],["Математика","каб. 49"],["Математика","каб. 49"],["Русский язык","каб. 41"],["Физкультура","каб. 18"]],
  6:[],7:[]
};
const slots=[["08:00","08:40"],["09:00","09:40"],["10:00","10:40"],["11:00","11:40"],["12:00","12:40"],["12:50","13:30"],["13:40","14:20"]];
const dayNames=["","Понедельник","Вторник","Среда","Четверг","Пятница","Суббота","Воскресенье"],dayShort=["","Пн","Вт","Ср","Чт","Пт","Сб","Вс"];
const $=id=>document.getElementById(id);let selectedDay=defaultDay(),homework=load("s5v_hw",[]),settings=load("s5v_settings",{theme:"violet",motion:true,compact:false});
function load(k,f){try{return JSON.parse(localStorage.getItem(k))??f}catch{return f}}function save(){localStorage.setItem("s5v_hw",JSON.stringify(homework));localStorage.setItem("s5v_settings",JSON.stringify(settings))}
function dayNum(d=new Date()){return d.getDay()===0?7:d.getDay()}function dateKey(d){return [d.getFullYear(),String(d.getMonth()+1).padStart(2,"0"),String(d.getDate()).padStart(2,"0")].join("-")}
function dateFor(day,offset=0){const d=new Date();d.setHours(0,0,0,0);d.setDate(d.getDate()-((dayNum(d)+6)%7)+(day-1)+(offset*7));return d}
function defaultDay(){const d=new Date(),n=dayNum(d);if(n>5)return 1;if(d.getHours()>=15)return n===5?1:n+1;return n}
function timeToMin(s){const [h,m]=s.split(":").map(Number);return h*60+m}
function currentState(day){const now=new Date(),m=now.getHours()*60+now.getMinutes();if(day!==dayNum())return{status:day>5?"Выходной — можно отдохнуть":"Расписание выбранного дня",progress:0,current:-1};for(let i=0;i<(schedule[day]||[]).length;i++){const [a,b]=slots[i].map(timeToMin);if(m>=a&&m<=b)return{status:`Сейчас идёт урок №${i+1} · осталось ${b-m} мин.`,progress:(m-a)/(b-a)*100,current:i};if(m<a)return{status:`До урока №${i+1} осталось ${a-m} мин.`,progress:i/Math.max(1,schedule[day].length)*100,current:-1}}return{status:schedule[day]?.length?"Уроки на сегодня закончились 🎉":"Сегодня уроков нет",progress:100,current:-1}}
function render(){
 const d=dateFor(selectedDay),lessons=schedule[selectedDay]||[],state=currentState(selectedDay),q=$("searchInput").value.trim().toLocaleLowerCase("ru");
 $("dayTitle").textContent=dayNames[selectedDay];$("dateLabel").textContent=d.toLocaleDateString("ru-RU",{day:"numeric",month:"short"});
 $("todayLabel").textContent=selectedDay===dayNum()?"ТВОЙ ПЛАН НА СЕГОДНЯ":"ТВОЙ ПЛАН НА ДЕНЬ";
 $("dayPicker").innerHTML=dayShort.slice(1).map((name,i)=>{const n=i+1;return `<button class="day-btn ${n===selectedDay?"active":""}" data-day="${n}"><b>${name}</b>${dateFor(n).getDate()}</button>`}).join("");
 $("statusText").textContent=state.status;$("dayProgress").style.width=state.progress+"%";$("lessonCount").textContent=lessons.length+" уроков";
 $("progressLabel").textContent=state.current>=0?"Идёт урок №"+(state.current+1):state.progress===100?"День завершён":"Прогресс дня";
 const filtered=lessons.map((lesson,index)=>({...{subject:lesson[0],room:lesson[1]},index})).filter(x=>(x.subject+" "+x.room).toLocaleLowerCase("ru").includes(q));
 $("lessonList").innerHTML=filtered.length?filtered.map(({subject,room,index})=>{const [a,b]=slots[index],now=new Date(),past=selectedDay===dayNum()&&timeToMin(b)<now.getHours()*60+now.getMinutes()&&state.current!==index;return `<article class="lesson ${state.current===index?"current":past?"past":""}"><div class="lesson-number">${index+1}</div><div><div class="lesson-name">${escapeHtml(subject)}</div><div class="lesson-meta">${escapeHtml(room||"Кабинет не указан")}</div><div class="lesson-state">${state.current===index?"● Сейчас идёт":past?"✓ Завершён":""}</div></div><div class="lesson-time">${a}<br>– ${b}</div></article>`}).join(""):`<div class="empty">${q?"Ничего не найдено":"На этот день уроков нет"}</div>`;
 renderHomework();document.querySelectorAll("[data-day]").forEach(b=>b.addEventListener("click",()=>{selectedDay=Number(b.dataset.day);render()}));
}
function renderHomework(){const day=dateKey(dateFor(selectedDay)),items=homework.filter(x=>x.date===day);const pending=items.filter(x=>!x.done).length;$("homeworkCounter").textContent=pending;$("homeworkHint").textContent=items.length?pending+" осталось · "+(items.length-pending)+" выполнено":"Здесь появятся задания на выбранный день."; $("homeworkList").innerHTML=items.length?items.map(x=>`<div class="hw-item ${x.done?"done":""}"><input type="checkbox" data-done="${x.id}" ${x.done?"checked":""} aria-label="Отметить выполненным"><div class="hw-content"><strong>${escapeHtml(x.subject)}</strong><p>${escapeHtml(x.text)}</p><small>${new Date(x.date+"T12:00:00").toLocaleDateString("ru-RU",{day:"numeric",month:"long"})}</small></div><button class="hw-delete" data-delete="${x.id}" aria-label="Удалить задание">×</button></div>`).join(""):`<div class="empty">Пока нет домашних заданий. Можно выдохнуть ✨</div>`;document.querySelectorAll("[data-done]").forEach(el=>el.addEventListener("change",()=>{const x=homework.find(v=>v.id===el.dataset.done);if(x)x.done=el.checked;save();renderHomework()}));document.querySelectorAll("[data-delete]").forEach(el=>el.addEventListener("click",()=>{homework=homework.filter(v=>v.id!==el.dataset.delete);save();renderHomework()}))}
function escapeHtml(s){return String(s).replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]))}
function openHomework(){const subjects=[...new Set(Object.values(schedule).flat().map(x=>x[0]))].sort((a,b)=>a.localeCompare(b,"ru"));$("hwSubject").innerHTML=subjects.map(s=>`<option>${escapeHtml(s)}</option>`).join("");$("hwDate").value=dateKey(dateFor(selectedDay));$("homeworkDialog").showModal()}
$("addHomeworkBtn").addEventListener("click",openHomework);$("homeworkForm").addEventListener("submit",e=>{if(e.submitter?.id!=="saveHomeworkBtn")return;e.preventDefault();const text=$("hwText").value.trim();if(!text)return;homework.push({id:crypto.randomUUID?crypto.randomUUID():String(Date.now()),subject:$("hwSubject").value,text,date:$("hwDate").value,done:false});save();$("homeworkDialog").close();$("hwText").value="";renderHomework()});$("settingsBtn").addEventListener("click",()=>{$("themeSelect").value=settings.theme;$("motionToggle").checked=settings.motion;$("compactToggle").checked=settings.compact;$("settingsDialog").showModal()});$("themeSelect").addEventListener("change",()=>{settings.theme=$("themeSelect").value;applySettings()});$("motionToggle").addEventListener("change",()=>{settings.motion=$("motionToggle").checked;applySettings()});$("compactToggle").addEventListener("change",()=>{settings.compact=$("compactToggle").checked;applySettings()});function applySettings(){document.body.dataset.theme=settings.theme;document.body.classList.toggle("no-motion",!settings.motion);document.body.classList.toggle("compact",!!settings.compact);save()}$("searchInput").addEventListener("input",render);applySettings();render();setInterval(()=>{if(selectedDay===dayNum())render()},30000);if("serviceWorker"in navigator)window.addEventListener("load",()=>navigator.serviceWorker.register("./sw.js").catch(()=>{}));

/* GDZ section */
const gdzSubjects=[...new Set(Object.values(schedule).flat().map(x=>x[0]))].sort((a,b)=>a.localeCompare(b,"ru"));
$("gdzSubject").innerHTML=gdzSubjects.map(s=>`<option value="${escapeHtml(s)}">${escapeHtml(s)}</option>`).join("");
document.querySelectorAll("[data-tab]").forEach(btn=>btn.addEventListener("click",()=>{
  const isGdz=btn.dataset.tab==="gdz";
  $("scheduleView").hidden=isGdz;
  $("gdzView").hidden=!isGdz;
  document.querySelectorAll("[data-tab]").forEach(x=>x.classList.toggle("active",x===btn));
  if(isGdz)$("gdzTask").focus({preventScroll:true});
}));
function runGdzSearch(){
  const subject=$("gdzSubject").value.trim(),book=$("gdzBook").value.trim(),task=$("gdzTask").value.trim();
  if(!task){$("gdzTask").focus();$("gdzResults").innerHTML='<div class="empty">Сначала введи номер задания или страницу.</div>';return}
  const query=[ "ГДЗ 5 класс",subject,book,task].filter(Boolean).join(" ");
  const sources=[
    {name:"Поиск ГДЗ на GDZ.ru",q:query+" site:gdz.ru"},
    {name:"Поиск решений на Reshak.ru",q:query+" site:reshak.ru"},
    {name:"Найти другие варианты",q:query+" ответы"}
  ];
  $("gdzResults").innerHTML='<div class="gdz-result-title">Варианты поиска</div>'+sources.map((x,i)=>'<a class="gdz-result" href="https://yandex.ru/search/?text='+encodeURIComponent(x.q)+'" target="_blank" rel="noopener"><span class="gdz-result-icon">'+(i===2?'⌕':'↗')+'</span><span><strong>'+escapeHtml(x.name)+'</strong><small>'+escapeHtml(subject+' · '+task)+'</small></span><span class="gdz-arrow">›</span></a>').join("");
}
$("gdzSearchBtn").addEventListener("click",runGdzSearch);
$("gdzTask").addEventListener("keydown",e=>{if(e.key==="Enter")runGdzSearch()});
