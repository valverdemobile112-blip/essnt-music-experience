// Vista previa visual de VIBEATS.
// Muestra las pantallas reales de la app en un marco de teléfono.
// No emula Android, no reproduce música y no afirma que un APK esté publicado.

const gradle = await Bun.file("app/build.gradle.kts").text();
const version = gradle.match(/versionName\s*=\s*"([\d.]+)"/)?.[1] ?? "sin determinar";

const logo = `<svg viewBox="0 0 64 64" aria-hidden="true">
<g fill="none" stroke="currentColor" stroke-width="4.5" stroke-linecap="round">
<path d="M9 41c7-9 13 5 20-3s13 4 20-5"/>
<path d="M9 31c7-9 13 5 20-3s13 4 20-5"/>
<path d="M9 21c7-9 13 5 20-3s13 4 20-5"/>
</g></svg>`;

const html = `<!doctype html>
<html lang="es">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>VIBEATS ${version} · Vista previa</title>
<style>
:root{
  --bg:#000; --surface:#121214; --elev:#1C1C1F; --border:#2B2B2F;
  --fg:#F4F2EE; --muted:#9A9AA0; --glass:rgba(22,22,24,.72);
  --glass-border:rgba(255,255,255,.16); --glass-hi:rgba(255,255,255,.09);
  --r:22px;
}
*{box-sizing:border-box;margin:0;padding:0}
body{background:#08080a;color:var(--fg);font-family:ui-sans-serif,system-ui,-apple-system,"Segoe UI",sans-serif;min-height:100vh;display:flex;align-items:center;justify-content:center;gap:38px;padding:28px;flex-wrap:wrap}
.side{max-width:330px}
.side .mark{width:46px;height:46px;color:var(--fg)}
.side h1{font-size:27px;letter-spacing:-.8px;font-weight:700;margin:14px 0 6px}
.side p{color:var(--muted);font-size:13.5px;line-height:1.75}
.side .note{margin-top:16px;border:1px solid var(--border);border-radius:16px;padding:13px 15px;background:var(--surface);font-size:12.5px;color:var(--muted);line-height:1.7}
.side .note b{color:var(--fg)}
.phone{width:360px;height:740px;background:var(--bg);border:1px solid #26262a;border-radius:44px;overflow:hidden;position:relative;box-shadow:0 40px 90px rgba(0,0,0,.75);display:flex;flex-direction:column}
.status{display:flex;justify-content:space-between;align-items:center;padding:14px 22px 6px;font-size:12px;color:var(--muted);flex:none}
.screens{flex:1;overflow:hidden;position:relative}
.screen{position:absolute;inset:0;overflow-y:auto;padding:6px 18px 18px;display:none;scrollbar-width:none}
.screen::-webkit-scrollbar{display:none}
.screen.active{display:block}
.hdr{display:flex;align-items:center;justify-content:space-between;padding:10px 2px 16px}
.hdr .mark{width:30px;height:30px}
.hdr .name{font-size:15px;font-weight:700;letter-spacing:.4px}
.hdr .dot{width:30px;height:30px;border-radius:50%;border:1px solid var(--border);display:grid;place-items:center;color:var(--muted);font-size:15px}
.card{background:var(--surface);border:1px solid var(--border);border-radius:var(--r);padding:16px;margin-bottom:14px}
.glass{background:var(--glass);border:1px solid var(--glass-border);border-radius:var(--r);padding:16px;margin-bottom:14px;backdrop-filter:blur(18px)}
.glass h3,.card h3{font-size:15px;font-weight:650;letter-spacing:-.2px}
.glass p,.card p{color:var(--muted);font-size:12.5px;line-height:1.65;margin-top:6px}
.btn{display:inline-flex;align-items:center;gap:7px;background:var(--fg);color:#000;border:0;border-radius:999px;padding:9px 17px;font-size:12.5px;font-weight:650;cursor:pointer}
.btn.ghost{background:transparent;color:var(--fg);border:1px solid var(--border)}
.row{display:flex;gap:10px;flex-wrap:wrap;margin-top:12px}
.chip{border:1px solid var(--border);border-radius:999px;padding:7px 13px;font-size:12px;color:var(--fg);background:var(--elev);cursor:pointer;white-space:nowrap}
.sec{font-size:12px;letter-spacing:1.2px;text-transform:uppercase;color:var(--muted);margin:20px 2px 10px}
.grid{display:grid;grid-template-columns:1fr 1fr;gap:11px}
.tile{border-radius:18px;padding:14px;height:86px;display:flex;align-items:flex-end;font-size:13px;font-weight:650;border:1px solid rgba(255,255,255,.08)}
.list{display:flex;flex-direction:column;gap:9px}
.item{display:flex;align-items:center;gap:12px;background:var(--surface);border:1px solid var(--border);border-radius:16px;padding:11px 13px}
.item .ic{width:36px;height:36px;border-radius:11px;background:var(--elev);display:grid;place-items:center;color:var(--muted);flex:none}
.item .t{font-size:13px;font-weight:600}
.item .s{font-size:11.5px;color:var(--muted);margin-top:2px}
.item .go{margin-left:auto;color:var(--muted)}
.empty{border:1px dashed var(--border);border-radius:18px;padding:22px 16px;text-align:center;color:var(--muted);font-size:12.5px;line-height:1.7}
.mini{flex:none;margin:0 12px 10px;background:var(--glass);border:1px solid var(--glass-border);border-radius:18px;padding:10px 12px;display:flex;align-items:center;gap:11px;backdrop-filter:blur(20px)}
.mini .cov{width:38px;height:38px;border-radius:11px;background:linear-gradient(140deg,#2a2a2f,#141416);border:1px solid var(--glass-border);flex:none}
.mini .t{font-size:12.5px;font-weight:600}
.mini .s{font-size:11px;color:var(--muted)}
.mini .pp{margin-left:auto;width:32px;height:32px;border-radius:50%;background:var(--fg);color:#000;display:grid;place-items:center;font-size:13px;flex:none}
.tabs{flex:none;display:flex;justify-content:space-between;padding:10px 20px 22px;border-top:1px solid var(--border);background:rgba(10,10,12,.9)}
.tab{display:flex;flex-direction:column;align-items:center;gap:5px;font-size:10px;color:var(--muted);background:none;border:0;cursor:pointer;flex:1}
.tab svg{width:20px;height:20px}
.tab.on{color:var(--fg)}
.phone.playing .mini,.phone.playing .tabs{display:none}
.phone.playing .screen{padding-bottom:6px}
.cover{height:330px;border-radius:26px;background:radial-gradient(120% 90% at 30% 20%,#3a3a42,#141416 60%,#0a0a0b);border:1px solid var(--glass-border);display:grid;place-items:center;margin-bottom:18px}
.cover .mark{width:74px;height:74px;color:rgba(244,242,238,.5)}
.pill{display:inline-flex;gap:8px;align-items:center;border:1px solid var(--glass-border);border-radius:999px;padding:6px 12px;font-size:11px;color:var(--muted);margin-bottom:12px}
.ptitle{font-size:22px;font-weight:700;letter-spacing:-.5px}
.part{font-size:13px;color:var(--muted);margin-top:4px}
.bar{height:4px;border-radius:99px;background:var(--border);margin:20px 0 8px;overflow:hidden}
.bar i{display:block;height:100%;width:34%;background:var(--fg);border-radius:99px}
.times{display:flex;justify-content:space-between;font-size:11px;color:var(--muted)}
.ctrl{display:flex;align-items:center;justify-content:center;gap:26px;margin:24px 0}
.ctrl .c{width:44px;height:44px;border-radius:50%;display:grid;place-items:center;color:var(--fg);background:var(--elev);border:1px solid var(--border)}
.ctrl .main{width:64px;height:64px;background:var(--fg);color:#000;border:0;font-size:22px}
.vol{display:flex;align-items:center;gap:12px;color:var(--muted);font-size:12px;margin-top:6px}
.vol .bar{flex:1;margin:0}
.aih{display:flex;align-items:center;justify-content:space-between;padding:12px 2px 14px}
.aih .mark{width:34px;height:34px}
.bub{max-width:78%;border-radius:20px;padding:11px 14px;font-size:13px;line-height:1.6;margin-bottom:11px}
.bub.me{margin-left:auto;background:var(--fg);color:#000;border-bottom-right-radius:7px}
.bub.ai{background:var(--surface);border:1px solid var(--border);border-bottom-left-radius:7px}
.warn{border:1px solid rgba(255,90,80,.45);background:rgba(200,30,40,.10);border-radius:16px;padding:12px 14px;font-size:12.5px;line-height:1.6;margin-bottom:12px}
.warn b{color:#ff8a80}
.inbar{flex:none;display:flex;align-items:center;gap:9px;padding:10px 14px 20px;border-top:1px solid var(--border)}
.inbar .f{flex:1;background:var(--surface);border:1px solid var(--border);border-radius:999px;padding:11px 15px;font-size:12.5px;color:var(--muted)}
.inbar .send{width:36px;height:36px;border-radius:50%;background:var(--fg);color:#000;display:grid;place-items:center;flex:none}
.hidden{display:none}
</style>
</head>
<body>
<aside class="side">
  <div class="mark">${logo}</div>
  <h1>VIBEATS ${version}</h1>
  <p>Vista previa visual de la aplicación Android. Recorre sus pantallas tal y como están construidas.</p>
  <div class="note"><b>No es la app en ejecución.</b> Aquí no suena música ni se conectan cuentas: es la interfaz. La app real se instala desde su APK en un teléfono Android.</div>
</aside>

<div class="phone" id="phone">
  <div class="status"><span>9:41</span><span>5G · 100%</span></div>

  <div class="screens">
    <section class="screen active" data-screen="inicio">
      <div class="hdr"><div class="mark">${logo}</div><span class="name">VIBEATS</span><span class="dot">···</span></div>
      <div class="glass">
        <h3>Conecta tu cuenta de YouTube</h3>
        <p>Importa tus playlists y favoritos con Google OAuth.</p>
        <div class="row"><button class="btn">Conectar</button></div>
      </div>
      <div class="sec">Géneros</div>
      <div class="row" id="genreChips"></div>
      <div class="sec">Escuchado recientemente</div>
      <div class="empty">Todavía no hay historial. Aparecerá aquí cuando reproduzcas canciones reales.</div>
      <div class="sec">Tus playlists</div>
      <div class="empty">Crea o importa una playlist desde Biblioteca.</div>
    </section>

    <section class="screen" data-screen="explorar">
      <div class="hdr"><div class="mark">${logo}</div><span class="name">Explorar</span><span class="dot">···</span></div>
      <div class="sec">Géneros</div>
      <div class="grid" id="genreGrid"></div>
    </section>

    <section class="screen" data-screen="radio">
      <div class="hdr"><div class="mark">${logo}</div><span class="name">Radio</span><span class="dot">···</span></div>
      <div class="glass">
        <h3>Radio continua</h3>
        <p>La radio se alimenta de tu cuenta de YouTube conectada y de tu historial real.</p>
        <div class="row"><button class="btn">Conectar YouTube</button><button class="btn ghost">Abrir biblioteca</button></div>
      </div>
      <div class="sec">Emisoras por género</div>
      <div class="list" id="radioList"></div>
    </section>

    <section class="screen" data-screen="biblioteca">
      <div class="hdr"><div class="mark">${logo}</div><span class="name">Biblioteca</span><span class="dot">···</span></div>
      <div class="list">
        <div class="item"><span class="ic">≡</span><div><div class="t">Playlists</div><div class="s">Crea o importa</div></div><span class="go">›</span></div>
        <div class="item"><span class="ic">♥</span><div><div class="t">Favoritas de YouTube</div><div class="s">0 pistas</div></div><span class="go">›</span></div>
        <div class="item"><span class="ic">♪</span><div><div class="t">Favoritas locales</div><div class="s">0 pistas</div></div><span class="go">›</span></div>
        <div class="item"><span class="ic">↺</span><div><div class="t">Historial</div><div class="s">Lo que escuchaste</div></div><span class="go">›</span></div>
        <div class="item"><span class="ic">↓</span><div><div class="t">Descargas</div><div class="s">Música sin conexión</div></div><span class="go">›</span></div>
        <div class="item"><span class="ic">⌸</span><div><div class="t">Música local</div><div class="s">Importa archivos del teléfono</div></div><span class="go">›</span></div>
        <div class="item"><span class="ic">◈</span><div><div class="t">VibeMint</div><div class="s">Tu resumen anual</div></div><span class="go">›</span></div>
      </div>
    </section>

    <section class="screen" data-screen="buscar">
      <div class="hdr"><div class="mark">${logo}</div><span class="name">Buscar</span><span class="dot">···</span></div>
      <div class="inbar" style="padding:0;border:0;margin-bottom:16px"><div class="f">Buscar discografía, canciones y álbumes reales</div></div>
      <div class="sec">Sugerencias</div>
      <div class="row" id="searchChips"></div>
      <div class="empty">Escribe un artista o una canción para buscar en YouTube oficial.</div>
    </section>

    <section class="screen" data-screen="player">
      <div class="hdr"><div class="mark">${logo}</div><span class="name">Reproductor</span><span class="dot">···</span></div>
      <div class="cover"><div class="mark">${logo}</div></div>
      <span class="pill">Nada en reproducción</span>
      <div class="ptitle">Conecta YouTube o importa música local</div>
      <div class="part">La portada, la letra y la cola se llenan con canciones reales.</div>
      <div class="bar"><i></i></div>
      <div class="times"><span>0:00</span><span>0:00</span></div>
      <div class="ctrl">
        <span class="c">⤨</span><span class="c">◀◀</span>
        <span class="c main">▶</span>
        <span class="c">▶▶</span><span class="c">↻</span>
      </div>
      <div class="vol"><span>·</span><div class="bar"><i></i></div><span>·</span></div>
      <div class="row" style="justify-content:space-between;margin-top:22px">
        <button class="btn ghost">Letra</button><button class="btn ghost">Cola</button>
        <button class="btn ghost">Apagado</button><button class="btn ghost">Dispositivos</button>
      </div>
    </section>

    <section class="screen" data-screen="vibeai">
      <div class="aih"><div class="mark">${logo}</div><span class="name">VIBE AI</span><span class="dot">···</span></div>
      <div class="bub me">hola</div>
      <div class="warn"><b>Validación de seguridad fallida</b><br>Error returned from API. code: 403 body: App attestation failed.</div>
      <div class="bub ai">Firebase App Check rechazó el intercambio de seguridad. Verifica que el proyecto Firebase tenga habilitado reCAPTCHA Enterprise y Firebase App Check API para este paquete/firma.</div>
      <div class="row"><button class="btn">Reintentar</button><button class="btn ghost">Copiar token debug</button><button class="btn ghost">Abrir Firebase App Check</button></div>
      <div class="sec">Prueba con</div>
      <div class="row" id="moodChips"></div>
    </section>
  </div>

  <div class="mini" id="mini">
    <div class="cov"></div>
    <div><div class="t">Nada en reproducción</div><div class="s">Conecta YouTube o importa música local</div></div>
    <div class="pp">▶</div>
  </div>

  <nav class="tabs" id="tabs"></nav>
  <div class="inbar hidden" id="aiBar"><div class="f">Escribe un mensaje…</div><div class="send">↑</div></div>
</div>

<script>
var GENRES=[["Reggaetón","#8C2B32"],["Trap","#5B1E49"],["Música latina","#9E4614"],["Pop","#1B4650"],["Hip-hop","#1C3F80"],["Electrónica","#3F2870"],["R&B","#6A1D14"],["Urbano","#7A1C4D"],["Rock","#2F4A3A"],["Alternativa","#3A4048"],["Indie","#4B4B50"],["Folk","#7A3A12"],["Instrumental","#2D3B3E"]];
var TABS=[["inicio","Inicio","⌂"],["explorar","Explorar","⊞"],["radio","Radio","◉"],["biblioteca","Biblioteca","≡"],["buscar","Buscar","⌕"]];
var phone=document.getElementById('phone');
var tabs=document.getElementById('tabs');
var mini=document.getElementById('mini');
var aiBar=document.getElementById('aiBar');

function show(name){
  var ss=document.querySelectorAll('.screen');
  for(var i=0;i<ss.length;i++){ss[i].classList.toggle('active',ss[i].dataset.screen===name);}
  var ts=tabs.querySelectorAll('.tab');
  for(var j=0;j<ts.length;j++){ts[j].classList.toggle('on',ts[j].dataset.tab===name);}
  phone.classList.toggle('playing',name==='player');
  aiBar.classList.toggle('hidden',name!=='vibeai');
  mini.classList.toggle('hidden',name==='vibeai'||name==='player');
}

TABS.forEach(function(t){
  var b=document.createElement('button');
  b.className='tab'+(t[0]==='inicio'?' on':'');
  b.dataset.tab=t[0];
  b.innerHTML='<span style="font-size:19px">'+t[2]+'</span><span>'+t[1]+'</span>';
  b.onclick=function(){show(t[0]);};
  tabs.appendChild(b);
});

var gc=document.getElementById('genreChips');
GENRES.slice(0,7).forEach(function(g){
  var c=document.createElement('span');c.className='chip';c.textContent=g[0];gc.appendChild(c);
});
var gg=document.getElementById('genreGrid');
GENRES.forEach(function(g){
  var d=document.createElement('div');d.className='tile';
  d.style.background='linear-gradient(150deg,'+g[1]+',#0d0d0f)';
  d.textContent=g[0];gg.appendChild(d);
});
var rl=document.getElementById('radioList');
GENRES.slice(0,5).forEach(function(g){
  var d=document.createElement('div');d.className='item';
  d.innerHTML='<span class="ic">◉</span><div><div class="t">Radio '+g[0]+'</div><div class="s">Necesita tu cuenta de YouTube</div></div><span class="go">›</span>';
  rl.appendChild(d);
});
var sc=document.getElementById('searchChips');
["Reggaetón","Trap","Pop","Indie","Instrumental"].forEach(function(t){
  var c=document.createElement('span');c.className='chip';c.textContent=t;sc.appendChild(c);
});
var mc=document.getElementById('moodChips');
["Energético","Tranquilo","Romántico","Nocturno","Concentración","Entrenamiento"].forEach(function(t){
  var c=document.createElement('span');c.className='chip';c.textContent=t;mc.appendChild(c);
});

document.getElementById('mini').onclick=function(){show('player');};
show('inicio');
</script>
</body>
</html>`;

if (Bun.argv.includes("--build")) {
  await Bun.write("dist/index.html", html);
  console.log("Vista previa visual de VIBEATS generada en dist/index.html");
} else {
  Bun.serve({
    hostname: "0.0.0.0",
    port: Number(process.env["PORT"] ?? 8080),
    fetch: () => new Response(html, { headers: { "Content-Type": "text/html; charset=utf-8" } }),
  });
  console.log("Vista previa visual de VIBEATS disponible en el puerto 8080");
}
