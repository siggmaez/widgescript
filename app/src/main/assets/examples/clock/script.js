function tick() {
  const d = new Date(ws.now());
  const pad = n => String(n).padStart(2, '0');
  document.getElementById('time').textContent =
    pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds());
  document.getElementById('date').textContent =
    d.toLocaleDateString('ru-RU', { weekday: 'long', day: 'numeric', month: 'long' });
}
tick();
setInterval(tick, 1000);
