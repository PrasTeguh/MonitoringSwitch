export function parseCSV(text) {
  const rows = []; let row = [], cell = "", quoted = false;
  for (let i = 0; i < text.length; i++) {
    const c = text[i], next = text[i + 1];
    if (c === '"' && quoted && next === '"') { cell += '"'; i++; }
    else if (c === '"') quoted = !quoted;
    else if (c === ',' && !quoted) { row.push(cell.trim()); cell = ""; }
    else if ((c === '\n' || c === '\r') && !quoted) {
      if (c === '\r' && next === '\n') i++;
      row.push(cell.trim()); if (row.some(v => v !== "")) rows.push(row);
      row = []; cell = "";
    } else cell += c;
  }
  row.push(cell.trim()); if (row.some(v => v !== "")) rows.push(row);
  if (rows.length < 2) throw new Error("CSV kosong atau hanya berisi header.");
  const headers = rows.shift().map(h => h.toLowerCase().replace(/^\uFEFF/, ""));
  const required = ["name", "host"];
  for (const key of required) if (!headers.includes(key)) throw new Error(`Kolom wajib tidak ditemukan: ${key}`);
  return rows.map((values, index) => {
    const item = Object.fromEntries(headers.map((h, i) => [h, values[i] ?? ""]));
    if (!item.name || !item.host) throw new Error(`Baris ${index + 2}: nama dan host wajib diisi.`);
    return { name:item.name, host:item.host, location:item.location || "", version:item.snmp_version || "v2c", port:Number(item.snmp_port || 161), vendor:item.vendor || "", status:"unknown", ports:0 };
  });
}
export function exportCSV(switches) {
  const headers = ["name","host","location","snmp_version","snmp_port","vendor","enabled"];
  const quote = value => '"' + String(value ?? "").replaceAll('"','""') + '"';
  const lines = [headers.join(","), ...switches.map(s => [s.name,s.host,s.location,s.version,s.port,s.vendor,"true"].map(quote).join(","))];
  return "\uFEFF" + lines.join("\r\n");
}
