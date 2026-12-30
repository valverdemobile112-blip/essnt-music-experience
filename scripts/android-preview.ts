// This page describes the native project; it does not emulate Android.
const gradle = await Bun.file("app/build.gradle.kts").text();
const version = gradle.match(/versionName\s*=\s*"([\d.]+)"/)?.[1] ?? "sin determinar";
const html = `<!doctype html>
<html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Proyecto Android · VIBEATS</title>
<style>body{margin:0;background:#080808;color:#f3f3f1;font-family:system-ui,sans-serif;min-height:100vh;display:grid;place-items:center}main{max-width:580px;margin:24px;border:1px solid #333;border-radius:24px;padding:32px;background:#141414}small,p,li{color:#b9b9b9;line-height:1.7}h1{font-size:32px;letter-spacing:-1px}strong{color:#f3f3f1}code{color:#eee}li{margin-bottom:12px}</style></head>
<body><main><small>PROYECTO NATIVO · ANDROID</small><h1>VIBEATS ${version}</h1><p>Esta página informa sobre el proyecto. <strong>No es la app ni reproduce música.</strong> La aplicación Android se prueba instalando su APK en un teléfono.</p>
<h2>Cómo generar el APK en GitHub</h2><ol><li>Abre <strong>Actions → VIBEATS Build &amp; Release</strong>.</li><li>Pulsa <strong>Run workflow</strong> y selecciona la rama que contiene esta versión.</li><li>Marca <strong>Publicar oficialmente en GitHub Releases</strong> si quieres que aparezca en Releases.</li><li>Cuando termine correctamente, descarga <code>VIBEATS-v${version}.apk</code> desde Releases o desde los archivos de la ejecución.</li></ol><p>Esta página no confirma que el APK esté generado o publicado. GitHub necesita la clave de firma original para generar una actualización instalable.</p></main></body></html>`;
if (Bun.argv.includes("--build")) {
  await Bun.write("dist/index.html", html);
  console.log("Página informativa de Android generada en dist/index.html");
} else {
  Bun.serve({
    hostname: "0.0.0.0",
    port: Number(process.env["PORT"] ?? 8080),
    fetch: () => new Response(html, { headers: { "Content-Type": "text/html; charset=utf-8" } }),
  });
  console.log("Página informativa de Android disponible en el puerto 8080");
}