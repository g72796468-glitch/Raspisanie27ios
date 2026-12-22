const defaultSchedule={
1:[["Русский язык","каб. 41"],["Классный час",""],["История","каб. 79"],["Литература","каб. 41"],["ИЗО","каб. 75"],["Физкультура","каб. 18"],["Биология","каб. 50"]],
2:[["Русский язык","каб. 41"],["История","каб. 79"],["Русский язык","каб. 41"],["Английский язык","каб. 63, 28"],["Информатика","каб. 74"],["Математика","каб. 49"]],
3:[["Математика","каб. 49"],["География","каб. 51"],["Труд (технология)","каб. 56, 27"],["Труд (технология)","каб. 56, 27"],["История","каб. 79"],["Литература","каб. 41"]],
4:[["Литература","каб. 41"],["Английский язык","каб. 63, 28"],["Русский язык","каб. 41"],["Музыка","каб. 22"],["Математика","каб. 49"]],
5:[["Наг. геометрия","каб. 75"],["Английский язык","каб. 63, 28"],["Математика","каб. 49"],["Математика","каб. 49"],["Русский язык","каб. 41"],["Физкультура","каб. 18"]],6:[],7:[]};
const slots=[["08:00","08:40"],["09:00","09:40"],["10:00","10:40"],["11:00","11:40"],["12:00","12:40"],["12:50","13:30"],["13:40","14:20"]];
const names=["","Понедельник","Вторник","Среда","Четверг","Пятница","Суббота","Воскресенье"],short=["","Пн","Вт","Ср","Чт","Пт","Сб","Вс"],$=id=>document.getElementById(id);
function load(k,f){try{return JSON.parse(localStorage.getItem(k))??f}catch{return f}}function put(k,v){localStorage.setItem(k,JSON.stringify(v))}
let schedule=load("s5v_schedule",defaultSchedule),homework=load("s5v_hw",[]),settings=load("s5v_settings",{theme:"violet",motion:true,compact:false}),selectedDay=defaultDay(),weekOffset=0,editBuffer=[],homeworkFilter="all",pendingLessonNumber=null;
function dayNum(d=new Date()){return d.getDay()||7}function defaultDay(){let d=new Date(),n=dayNum(d);return n>5?1:d.getHours()>=15?(n===5?1:n+1):n}
function dateFor(day,offset=weekOffset){let d=new Date();d.setHours(0,0,0,0);d.setDate(d.getDate()-((dayNum(d)+6)%7)+(day-1)+offset*7);return d}
function key(d){return [d.getFullYear(),String(d.getMonth()+1).padStart(2,"0"),String(d.getDate()).padStart(2,"0")].join("-")}
function mins(s){let [h,m]=s.split(":").map(Number);return h*60+m}
function esc(s){return String(s??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]))}
function saveAll(){put("s5v_schedule",schedule);put("s5v_hw",homework);put("s5v_settings",settings)}
function currentState(day){let n=new Date(),m=n.getHours()*60+n.getMinutes();if(weekOffset!==0||day!==dayNum())return{status:"Расписание выбранного дня",progress:0,current:-1};for(let i=0;i<(schedule[day]||[]).length;i++){let [a,b]=slots[i].map(mins);if(m>=a&&m<=b)return{status:`Сейчас идёт урок №${i+1} · осталось ${b-m} мин.`,progress:(m-a)/(b-a)*100,current:i};if(m<a)return{status:`До урока №${i+1} осталось ${a-m} мин.`,progress:i/Math.max(1,schedule[day].length)*100,current:-1}}return{status:(schedule[day]||[]).length?"Уроки на сегодня закончились 🎉":"Сегодня уроков нет",progress:100,current:-1}}
function render(){
 let d=dateFor(selectedDay),lessons=schedule[selectedDay]||[],st=currentState(selectedDay),q=$("searchInput").value.trim().toLocaleLowerCase("ru");
 $("dayTitle").textContent=names[selectedDay];$("dateLabel").textContent=d.toLocaleDateString("ru-RU",{day:"numeric",month:"short"});
 $("todayLabel").textContent=weekOffset===0&&selectedDay===dayNum()?"ТВОЙ ПЛАН НА СЕГОДНЯ":"ТВОЙ ПЛАН НА ДЕНЬ";
 $("weekLabel").textContent=weekOffset===0?"Эта неделя":weekOffset>0?"Через "+weekOffset+" нед.":Math.abs(weekOffset)+" нед. назад";
 $("dayPicker").innerHTML=short.slice(1).map((v,i)=>`<button class="day-btn ${i+1===selectedDay?"active":""}" data-day="${i+1}"><b>${v}</b>${dateFor(i+1,weekOffset).getDate()}</button>`).join("");
 $("statusText").textContent=st.status;$("dayProgress").style.width=st.progress+"%";$("lessonCount").textContent=lessons.length+" уроков";
 $("progressLabel").textContent=st.current>=0?"Идёт урок №"+(st.current+1):st.progress===100?"День завершён":"Прогресс дня";
 let filtered=lessons.map((v,i)=>({subject:v[0],room:v[1],i})).filter(x=>(x.subject+" "+x.room).toLocaleLowerCase("ru").includes(q));
 $("lessonList").innerHTML=filtered.length?filtered.map(x=>{
  let [a,b]=slots[x.i]||["—","—"],now=new Date(),past=weekOffset===0&&selectedDay===dayNum()&&mins(b)<now.getHours()*60+now.getMinutes()&&st.current!==x.i;
  let attached=homework.filter(hw=>hw.date===key(d)&&hw.lessonNumber===x.i+1);
  return `<article class="lesson ${st.current===x.i?"current":past?"past":""}">
   <div class="lesson-number">${x.i+1}</div><div class="lesson-main">
    <div class="lesson-name">${esc(x.subject)}</div><div class="lesson-meta">${esc(x.room||"Кабинет не указан")}</div>
    <div class="lesson-state">${st.current===x.i?"● Сейчас идёт":past?"✓ Завершён":""}</div>
    ${attached.length?`<div class="lesson-homework">${attached.map(hw=>`<div class="lesson-hw-line ${hw.done?"is-done":""}"><span>ДЗ</span><span>${esc(hw.text)}</span></div>`).join("")}</div>`:""}
    <button class="lesson-hw-add" type="button" data-add-lesson-hw="${x.i}">＋ ${attached.length?"Добавить ещё ДЗ":"Добавить ДЗ к уроку"}</button>
   </div><div class="lesson-time">${a}<br>– ${b}</div></article>`;
 }).join(""):'<div class="empty">'+(q?"Ничего не найдено":"На этот день уроков нет")+"</div>";
 renderHomework();
 document.querySelectorAll("[data-day]").forEach(b=>b.onclick=()=>{selectedDay=+b.dataset.day;render()});
 document.querySelectorAll("[data-add-lesson-hw]").forEach(b=>b.onclick=()=>openHomework(lessons[+b.dataset.addLessonHw]?.[0]||"",key(d),+b.dataset.addLessonHw+1));
}
function renderHomework(){let allItems=homework.filter(x=>x.date===key(dateFor(selectedDay))),pending=allItems.filter(x=>!x.done).length,done=allItems.length-pending;let pct=allItems.length?Math.round(done/allItems.length*100):0;let fill=$("hwProgressFill"),pctText=$("hwProgressText");if(fill)fill.style.width=pct+"%";if(pctText)pctText.textContent=pct+"%";document.querySelectorAll("[data-hw-filter]").forEach(b=>b.classList.toggle("active",b.dataset.hwFilter===homeworkFilter));let items=allItems.filter(x=>homeworkFilter==="all"||(homeworkFilter==="pending"&&!x.done)||(homeworkFilter==="done"&&x.done));$("homeworkCounter").textContent=pending;$("homeworkHint").textContent=allItems.length?pending+" осталось · "+done+" выполнено":"Здесь появятся задания на выбранный день.";$("homeworkList").innerHTML=items.length?items.map(x=>`<div class="hw-item ${x.done?"done":""}"><input type="checkbox" data-done="${x.id}" ${x.done?"checked":""} aria-label="Отметить выполненным"><div class="hw-content"><strong>${esc(x.subject)}</strong><p>${esc(x.text)}</p><small>${new Date(x.date+"T12:00:00").toLocaleDateString("ru-RU",{day:"numeric",month:"long"})}</small></div><button class="hw-delete" data-delete="${x.id}" aria-label="Удалить задание">×</button></div>`).join(""):'<div class="empty">' +(allItems.length?(homeworkFilter==="pending"?"Все задания выполнены 🎉":"Нет заданий в этом фильтре."):"Пока нет домашних заданий. Можно выдохнуть ✨")+'</div>';document.querySelectorAll("[data-done]").forEach(e=>e.onchange=()=>{let x=homework.find(v=>v.id===e.dataset.done);if(x)x.done=e.checked;saveAll();render()});document.querySelectorAll("[data-delete]").forEach(e=>e.onclick=()=>{homework=homework.filter(v=>v.id!==e.dataset.delete);saveAll();render()})}
function subjects(){return [...new Set(Object.values(schedule).flat().map(x=>x[0]))].sort((a,b)=>a.localeCompare(b,"ru"))}
function openHomework(subject="",date=key(dateFor(selectedDay)),lessonNumber=null){$("hwSubject").innerHTML=subjects().map(s=>`<option>${esc(s)}</option>`).join("");if(subject&&subjects().includes(subject))$("hwSubject").value=subject;$("hwDate").value=date;pendingLessonNumber=lessonNumber;$("homeworkDialog").showModal()}
document.querySelectorAll("[data-hw-filter]").forEach(b=>b.onclick=()=>{homeworkFilter=b.dataset.hwFilter;renderHomework()});
$("addHomeworkBtn").onclick=openHomework;$("homeworkForm").onsubmit=e=>{if(e.submitter?.id!=="saveHomeworkBtn")return;e.preventDefault();let t=$("hwText").value.trim();if(!t)return;homework.push({id:crypto.randomUUID?.()||String(Date.now()),subject:$("hwSubject").value,text:t,date:$("hwDate").value,lessonNumber:pendingLessonNumber,done:false});saveAll();$("homeworkDialog").close();$("hwText").value="";pendingLessonNumber=null;render()};
function applySettings(){document.body.dataset.theme=settings.theme;document.body.classList.toggle("no-motion",!settings.motion);document.body.classList.toggle("compact",!!settings.compact);saveAll()}
$("settingsBtn").onclick=()=>{$("themeSelect").value=settings.theme;$("motionToggle").checked=settings.motion;$("compactToggle").checked=settings.compact;$("settingsDialog").showModal()};$("themeSelect").onchange=()=>{settings.theme=$("themeSelect").value;applySettings()};$("motionToggle").onchange=()=>{settings.motion=$("motionToggle").checked;applySettings()};$("compactToggle").onchange=()=>{settings.compact=$("compactToggle").checked;applySettings()};$("searchInput").oninput=render;
$("prevWeek").onclick=()=>{weekOffset--;render()};$("nextWeek").onclick=()=>{weekOffset++;render()};
function openEditor(){editBuffer=(schedule[selectedDay]||[]).map(x=>[...x]);$("editTitle").textContent="Уроки · "+names[selectedDay];renderEditor();$("editDialog").showModal()}
function renderEditor(){$("editLessons").innerHTML=editBuffer.map((x,i)=>`<div class="edit-row"><span class="edit-index">${i+1}</span><input data-subject="${i}" aria-label="Название урока" maxlength="60" value="${esc(x[0])}" placeholder="Предмет"><input data-room="${i}" aria-label="Кабинет" maxlength="40" value="${esc(x[1])}" placeholder="Кабинет"><button type="button" class="hw-delete" data-remove="${i}" aria-label="Удалить урок">×</button></div>`).join("")||'<div class="empty">Добавь уроки для этого дня.</div>';document.querySelectorAll("[data-subject]").forEach(e=>e.oninput=()=>editBuffer[+e.dataset.subject][0]=e.value);document.querySelectorAll("[data-room]").forEach(e=>e.oninput=()=>editBuffer[+e.dataset.room][1]=e.value);document.querySelectorAll("[data-remove]").forEach(e=>e.onclick=()=>{editBuffer.splice(+e.dataset.remove,1);renderEditor()})}
$("editDayBtn").onclick=openEditor;$("addLessonBtn").onclick=()=>{if(editBuffer.length>=7)return alert("В день можно добавить максимум 7 уроков.");editBuffer.push(["",""]);renderEditor()};$("saveScheduleBtn").onclick=e=>{e.preventDefault();let clean=editBuffer.map(x=>[x[0].trim(),x[1].trim()]).filter(x=>x[0]);if(clean.length>7)return; schedule[selectedDay]=clean;saveAll();$("editDialog").close();render()};
document.querySelectorAll("[data-tab]").forEach(b=>b.onclick=()=>{let g=b.dataset.tab==="gdz";$("scheduleView").hidden=g;$("gdzView").hidden=!g;document.querySelectorAll("[data-tab]").forEach(x=>x.classList.toggle("active",x===b))});
$("gdzSubject").innerHTML=subjects().map(s=>`<option>${esc(s)}</option>`).join("");let lastGdzUrl="";
const gdzBookPresets={"english-vaulina":{subject:"Английский язык",book:"Ваулина Ю. Е. и др., Английский язык, 5 класс"},"history-medinsky":{subject:"История",book:"Мединский В. Р., Чубарьян А. О., История Древнего мира, 5 класс"}};
$("gdzBookPreset").onchange=()=>{const preset=gdzBookPresets[$("gdzBookPreset").value];if(!preset)return;$("gdzBook").value=preset.book;const option=[...$("gdzSubject").options].find(o=>o.textContent.toLocaleLowerCase("ru").includes(preset.subject.toLocaleLowerCase("ru")));if(option)$("gdzSubject").value=option.value;};
function searchGdz(){
 const subject=$("gdzSubject").value.trim();
 const book=$("gdzBook").value.trim();
 const task=$("gdzTask").value.trim();
 const results=$("gdzResults");
 if(!task){
   results.innerHTML='<div class="empty">Сначала введи номер упражнения или страницы.</div>';
   $("gdzTask").focus();
   return;
 }
 const query=["ГДЗ 5 класс",subject,book,task,"решение"].filter(Boolean).join(" ");
 const enc=encodeURIComponent(query);
 const sources=[
  {name:"ГДЗ.ру",hint:"Поиск только по gdz.ru",url:"https://yandex.ru/search/?text="+encodeURIComponent("site:gdz.ru "+query),icon:"✦"},
  {name:"Решак",hint:"Поиск ответов на Reshak.ru",url:"https://yandex.ru/search/?text="+encodeURIComponent("site:reshak.ru "+query),icon:"✓"},
  {name:"Яндекс",hint:"Общий поиск решений",url:"https://yandex.ru/search/?text="+enc,icon:"Я"},
  {name:"Google",hint:"Дополнительные результаты",url:"https://www.google.com/search?q="+enc,icon:"G"},
  {name:"Bing",hint:"Ещё один поисковик",url:"https://www.bing.com/search?q="+enc,icon:"B"}
 ];
 results.innerHTML='<div class="gdz-result-title">Выбери источник для поиска</div>'+sources.map(p=>'<a class="gdz-result" href="'+p.url+'" target="_blank" rel="noopener noreferrer"><span class="gdz-result-icon">'+p.icon+'</span><span><strong>'+p.name+'</strong><small>'+p.hint+'</small></span><span class="gdz-arrow">›</span></a>').join("")+'<p class="muted small">Запрос: '+esc(query)+'. Если ответ не найден, попробуй другой источник или уточни автора учебника.</p>';
}

$("gdzSearchBtn").onclick=searchGdz;$("gdzTask").onkeydown=e=>{if(e.key==="Enter"){e.preventDefault();searchGdz()}};

function downloadBackup(){const payload={app:"5V",version:1,exportedAt:new Date().toISOString(),schedule,homework,settings};const blob=new Blob([JSON.stringify(payload,null,2)],{type:"application/json"});const url=URL.createObjectURL(blob);const a=document.createElement("a");a.href=url;a.download="5v-backup-"+key(new Date())+".json";document.body.appendChild(a);a.click();a.remove();URL.revokeObjectURL(url);$("backupStatus").textContent="Резервная копия подготовлена."}
function importBackup(file){if(!file)return;const reader=new FileReader();reader.onload=()=>{try{const data=JSON.parse(String(reader.result||""));if(!data||data.app!=="5V"||!data.schedule||!Array.isArray(data.homework)||!data.settings)throw new Error("Файл не похож на резервную копию 5В.");for(let d=1;d<=7;d++){if(!Array.isArray(data.schedule[d])||data.schedule[d].length>7||data.schedule[d].some(x=>!Array.isArray(x)||typeof x[0]!=="string"||typeof x[1]!=="string"))throw new Error("Некорректное расписание.")}if(!confirm("Заменить текущие расписание, ДЗ и настройки данными из файла?"))return;schedule=data.schedule;homework=data.homework.filter(x=>x&&typeof x.id==="string"&&typeof x.text==="string"&&typeof x.date==="string").slice(0,1000);settings={theme:["violet","oled","ocean","mint","rose","sand"].includes(data.settings.theme)?data.settings.theme:"violet",motion:data.settings.motion!==false,compact:!!data.settings.compact};saveAll();applySettings();render();$("backupStatus").textContent="Данные успешно восстановлены.";$("settingsDialog").close()}catch(e){alert(e.message||"Не удалось прочитать файл.")}};reader.readAsText(file)}
$("exportDataBtn").onclick=downloadBackup;$("importDataBtn").onclick=()=>$("backupFileInput").click();$("backupFileInput").onchange=e=>{importBackup(e.target.files?.[0]);e.target.value=""};

let notified=load("s5v_notified",{});async function enableNotifications(){if(!("Notification"in window)){alert("Этот браузер не поддерживает уведомления.");return}let p=await Notification.requestPermission();$("notificationStatus").textContent=p==="granted"?"Разрешены · напоминания при открытом приложении":"Разрешение не получено";if(p==="granted")checkReminders()}
$("enableNotifications").onclick=enableNotifications;
async function notify(title,body){try{if("serviceWorker"in navigator){let reg=await navigator.serviceWorker.ready;await reg.showNotification(title,{body,icon:"./icon.svg",badge:"./icon.svg",tag:"5v-reminder"})}else new Notification(title,{body})}catch(e){console.warn("Notification error",e)}}
function checkReminders(){if(!("Notification"in window)||Notification.permission!=="granted")return;let n=new Date(),day=dayNum(n),m=n.getHours()*60+n.getMinutes();(schedule[day]||[]).forEach((lesson,i)=>{let start=mins((slots[i]||["00:00"])[0]),id=key(n)+"-"+i;if(start-m===5&&!notified[id]){notified[id]=true;put("s5v_notified",notified);notify("Через 5 минут урок",lesson[0])}})}
applySettings();render();if("serviceWorker"in navigator)window.addEventListener("load",()=>navigator.serviceWorker.register("./sw.js",{updateViaCache:"none"}).catch(()=>{}));setInterval(()=>{if(weekOffset===0&&selectedDay===dayNum())render();checkReminders()},30000);checkReminders();
