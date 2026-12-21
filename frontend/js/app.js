import { parseCSV, exportCSV } from "./csv.js";

const seed = [
 {id:"sw-01",name:"SW-Core-01",host:"192.168.1.1",location:"Server Room",version:"v2c",port:161,vendor:"Cisco Catalyst",status:"up",ports:48,upPorts:46,downPorts:2},
 {id:"sw-02",name:"SW-Access-01",host:"192.168.1.11",location:"Lantai 1",version:"v2c",port:161,vendor:"MikroTik",status:"up",ports:24,upPorts:24,downPorts:0},
 {id:"sw-03",name:"SW-Access-02",host:"192.168.1.12",location:"Lantai 2",version:"v3",port:161,vendor:"Huawei",status:"down",ports:24,upPorts:18,downPorts:6},
 {id:"sw-04",name:"SW-Distribution",host:"192.168.1.2",location:"Server Room",version:"v2c",port:161,vendor:"TP-Link",status:"up",ports:48,upPorts:45,downPorts:3}
];
const seedEvents = [
 {id:1,type:"down",title:"Port GigabitEthernet1/0/8 berubah DOWN",device:"SW-Core-01 · 192.168.1.1",time:"2 menit lalu",status:"DOWN"},
 {id:2,type:"up",title:"Port ether5 kembali UP",device:"SW-Access-01 · 192.168.1.11",time:"18 menit lalu",status:"UP"},
 {id:3,type:"info",title:"Monitoring perangkat dimulai",device:"SW-Distribution · 192.168.1.2",time:"1 jam lalu",status:"INFO"}
];
const $ = id => document.getElementById(id);
const clone = value => JSON.parse(JSON.stringify(value));
let switches = load("netswitch-switches", seed);
let events = load("netswitch-events", seedEvents);
function load(key, fallback){try{const value=localStorage.getItem(key);return value?JSON.parse(value):clone(fallback)}catch{return clone(fallback)}}
function save(){localStorage.setItem("netswitch-switches",JSON.stringify(switches));localStorage.setItem("netswitch-events",JSON.stringify(events))}
function escapeHTML(value){return String(value??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]))}
function statusLabel(status){return status==="up"?"UP":status==="down"?"DOWN":"UNKNOWN"}
function toast(message){const el=$("toast");el.textContent=message;el.classList.add("show");clearTimeout(toast.timer);toast.timer=setTimeout(()=>el.classList.remove("show"),2600)}
function go(view){document.querySelectorAll(".view").forEach(v=>v.classList.toggle("active",v.id===`view-${view}`));document.querySelectorAll("[data-view]").forEach(b=>b.classList.toggle("active",b.dataset.view===view));$("page-crumb").textContent=view[0].toUpperCase()+view.slice(1);window.scrollTo({top:0,behavior:"smooth"});if(view==="switches")renderSwitches();if(view==="events")renderEvents()}
document.querySelectorAll("[data-view]").forEach(b=>b.addEventListener("click",()=>go(b.dataset.view)));
document.querySelectorAll("[data-go]").forEach(b=>b.addEventListener("click",()=>go(b.dataset.go)));
function render(){
 const total=switches.length,online=switches.filter(s=>s.status==="up").length,offline=switches.filter(s=>s.status==="down").length;
 const ports=switches.reduce((n,s)=>n+(Number(s.ports)||0),0),up=switches.reduce((n,s)=>n+(Number(s.upPorts)||0),0),down=switches.reduce((n,s)=>n+(Number(s.downPorts)||0),0),unknown=Math.max(0,ports-up-down);
 $("stat-total").textContent=total;$("stat-online").textContent=online;$("stat-offline").textContent=offline;$("stat-ports").textContent=ports;$("nav-switch-count").textContent=total;
 $("port-up").textContent=up;$("port-down").textContent=down;$("port-unknown").textContent=unknown;
 const percent=ports?Math.round(up/ports*100):0;$("port-up-percent").textContent=percent+"%";
 $("port-donut").style.background=`conic-gradient(#20b77a 0 ${ports?up/ports*100:0}%,#e45b67 ${ports?up/ports*100:0}% ${ports?(up+down)/ports*100:0}%,#d9dee7 ${ports?(up+down)/ports*100:0}% 100%)`;
 $("dashboard-switch-list").innerHTML=switches.slice(0,5).map(s=>`<div class="switch-row"><div class="device-info"><span class="device-icon">▤</span><div><div class="device-name">${escapeHTML(s.name)}</div><div class="device-ip">${escapeHTML(s.host)}</div></div></div><span class="device-location">${escapeHTML(s.location||"—")}</span><span class="status-pill ${s.status}">${statusLabel(s.status)}</span></div>`).join("")||'<div class="empty-state">Belum ada perangkat terdaftar.</div>';
 $("dashboard-events").innerHTML=events.slice(0,4).map(eventRow).join("")||'<tr><td colspan="4">Belum ada event.</td></tr>';
 $("last-updated").textContent="Diperbarui "+new Date().toLocaleTimeString("id-ID",{hour:"2-digit",minute:"2-digit"});
 renderSwitches();
}
function eventRow(e){return `<tr><td><span class="event-name"><i class="event-symbol ${e.type}">${e.type==="down"?"↓":e.type==="up"?"↑":"i"}</i>${escapeHTML(e.title)}</span></td><td>${escapeHTML(e.device)}</td><td>${escapeHTML(e.time)}</td><td><span class="status-pill ${e.type==="info"?"unknown":e.type}">${escapeHTML(e.status)}</span></td></tr>`}
function renderSwitches(){
 const query=($("switch-search")?.value||"").toLowerCase();
 const list=switches.filter(s=>(s.name+" "+s.host+" "+s.location).toLowerCase().includes(query));
 $("inventory-count").textContent=list.length+" perangkat";
 $("switch-empty").hidden=list.length!==0;
 $("switch-table").innerHTML=list.map(s=>`<tr><td><div class="table-device"><span class="device-icon">▤</span><div><strong>${escapeHTML(s.name)}</strong><small>${escapeHTML(s.vendor||"Network switch")}</small></div></div></td><td>${escapeHTML(s.host)}</td><td>${escapeHTML(s.location||"—")}</td><td><span class="status-pill ${s.status}">${statusLabel(s.status)}</span></td><td>${Number(s.ports)||0}</td><td><div class="row-actions"><button class="small-action" data-edit="${s.id}">Edit</button><button class="small-action" data-delete="${s.id}">Hapus</button></div></td></tr>`).join("");
 document.querySelectorAll("[data-edit]").forEach(b=>b.addEventListener("click",()=>openDialog(b.dataset.edit)));
 document.querySelectorAll("[data-delete]").forEach(b=>b.addEventListener("click",()=>removeSwitch(b.dataset.delete)));
}
function renderEvents(){$("events-list").innerHTML=events.map(e=>`<div class="event-item"><span class="event-symbol ${e.type}">${e.type==="down"?"↓":e.type==="up"?"↑":"i"}</span><div class="event-copy"><strong>${escapeHTML(e.title)}</strong><p>${escapeHTML(e.device)}</p><time>${escapeHTML(e.time)}</time></div><span class="status-pill ${e.type==="info"?"unknown":e.type}">${escapeHTML(e.status)}</span></div>`).join("")||'<div class="empty-state">Belum ada event.</div>'}
function openDialog(id){
 const s=switches.find(x=>x.id===id);$("switch-form").reset();$("switch-id").value=s?.id||"";$("dialog-title").textContent=s?"Edit Switch":"Tambah Switch";
 $("switch-name").value=s?.name||"";$("switch-host").value=s?.host||"";$("switch-location").value=s?.location||"";$("switch-version").value=s?.version||"v2c";$("switch-port").value=s?.port||161;$("switch-vendor").value=s?.vendor||"";$("switch-dialog").showModal();
}
$("add-switch-btn").addEventListener("click",()=>openDialog());$("close-dialog").addEventListener("click",()=>$("switch-dialog").close());$("cancel-dialog").addEventListener("click",()=>$("switch-dialog").close());
$("switch-form").addEventListener("submit",e=>{
 e.preventDefault();const id=$("switch-id").value,host=$("switch-host").value.trim();
 const item={id:id||"sw-"+Date.now(),name:$("switch-name").value.trim(),host,location:$("switch-location").value.trim(),version:$("switch-version").value,port:Number($("switch-port").value),vendor:$("switch-vendor").value.trim(),status:"unknown",ports:0,upPorts:0,downPorts:0};
 if(!/^[a-z0-9.-]+$/i.test(host)){toast("Host hanya boleh berisi huruf, angka, titik, dan tanda hubung.");return}
 if(id){const old=switches.findIndex(s=>s.id===id);item.status=switches[old].status;item.ports=switches[old].ports;item.upPorts=switches[old].upPorts;item.downPorts=switches[old].downPorts;switches[old]=item}else switches.unshift(item);
 save();$("switch-dialog").close();render();toast(id?"Data switch diperbarui.":"Switch berhasil ditambahkan.");
});
function removeSwitch(id){const s=switches.find(x=>x.id===id);if(!s||!confirm(`Hapus ${s.name} dari daftar?`))return;switches=switches.filter(x=>x.id!==id);save();render();toast("Switch dihapus.")}
$("switch-search").addEventListener("input",renderSwitches);
$("import-btn").addEventListener("click",()=>$("csv-file").click());
$("csv-file").addEventListener("change",async e=>{
 const file=e.target.files[0];if(!file)return;
 try{const imported=parseCSV(await file.text());const accepted=imported.filter(item=>!switches.some(s=>s.host.toLowerCase()===item.host.toLowerCase()));if(!accepted.length){toast("Tidak ada perangkat baru untuk diimpor.");return}if(!confirm(`Impor ${accepted.length} switch baru? Duplikat IP akan dilewati.`))return;switches.push(...accepted.map(s=>({...s,id:"sw-"+Date.now()+"-"+Math.random().toString(36).slice(2)})));save();render();toast(`${accepted.length} switch berhasil diimpor.`)}catch(err){alert("Import gagal: "+err.message)}finally{e.target.value=""}
});
$("export-btn").addEventListener("click",()=>{const blob=new Blob([exportCSV(switches)],{type:"text/csv;charset=utf-8"});const url=URL.createObjectURL(blob);const a=document.createElement("a");a.href=url;a.download="netswitch-inventory.csv";a.click();URL.revokeObjectURL(url);toast("CSV berhasil diekspor tanpa kredensial SNMP.")});
$("enable-notifications").addEventListener("click",async()=>{if(!("Notification"in window)){toast("Browser ini belum mendukung notifikasi.");return}const permission=await Notification.requestPermission();toast(permission==="granted"?"Izin notifikasi diberikan. Push server belum dikonfigurasi.":"Izin notifikasi tidak diberikan.")});
$("reset-demo").addEventListener("click",()=>{if(!confirm("Reset daftar switch dan event ke data demo awal?"))return;switches=clone(seed);events=clone(seedEvents);save();render();renderEvents();toast("Data demo berhasil direset.")});
$("notification-btn").addEventListener("click",()=>{go("events");toast("Menampilkan riwayat event.")});
document.querySelector(".notice-close").addEventListener("click",e=>e.currentTarget.closest(".notice").remove());
if("serviceWorker"in navigator && location.protocol!=="file:"){window.addEventListener("load",()=>navigator.serviceWorker.register("./service-worker.js").catch(err=>console.warn("Service worker:",err)))}
render();
