# PRD — NetSwitch: Aplikasi Monitoring Switch SNMP

- **Status:** Draft v1.0
- **Tanggal:** 21 Desember 2026
- **Target repository:** `PrasTeguh/MonitoringSwitch`
- **Platform:** Android PWA (Progressive Web App)
- **Bahasa antarmuka:** Indonesia (struktur disiapkan agar mudah dilokalkan)
- **Pendekatan frontend:** HTML5, CSS3, JavaScript ES Modules murni — tanpa Node.js, React, Vue, Angular, atau bundler.

## 1. Ringkasan Produk

NetSwitch adalah aplikasi monitoring perangkat jaringan yang berfokus pada status switch dan perubahan status port Ethernet. Pengguna dapat mendaftarkan switch secara manual atau mengimpor daftar melalui CSV, memilih switch/port yang ingin dipantau, melihat ringkasan kondisi jaringan pada dashboard, serta menerima notifikasi ketika status port berubah dari UP ke DOWN atau DOWN ke UP.

Aplikasi disajikan sebagai PWA yang dapat dipasang dari browser Android ke home screen dan memiliki tampilan menyerupai aplikasi Android.

## 2. Latar Belakang dan Masalah

Administrator jaringan membutuhkan cara praktis untuk:
- Memantau banyak switch dari satu dashboard.
- Mengetahui perubahan status port tanpa memeriksa perangkat satu per satu.
- Mengelola daftar perangkat secara cepat melalui CSV.
- Melihat riwayat perubahan untuk membantu troubleshooting.

## 3. Tujuan dan Indikator Keberhasilan

### Tujuan
1. Menyediakan inventaris switch yang mudah dikelola.
2. Menampilkan status perangkat dan port secara jelas.
3. Mengirim notifikasi perubahan status untuk perangkat/port yang dipilih.
4. Berjalan sebagai PWA Android tanpa framework frontend dan tanpa runtime Node.js.

### Indikator keberhasilan MVP
- Pengguna dapat menambah, mengubah, menghapus, mengimpor, dan mengekspor data switch.
- Dashboard menampilkan ringkasan perangkat dan port berdasarkan data monitoring.
- Port yang dipilih menghasilkan event perubahan UP/DOWN yang tercatat.
- Notifikasi foreground tampil ketika aplikasi aktif; push notification didukung jika layanan push telah dikonfigurasi.
- Aplikasi dapat di-install dan dibuka kembali sebagai PWA pada browser Android yang mendukung.

## 4. Target Pengguna

- Network Administrator
- IT Support / Helpdesk
- Network Operations Center (NOC)
- Teknisi infrastruktur jaringan

## 5. Ruang Lingkup

### 5.1 Termasuk dalam MVP
- Inventaris switch: tambah, edit, hapus, lihat detail.
- Import dan export daftar switch dalam format CSV.
- Konfigurasi alamat IP/hostname, port SNMP, versi SNMP, community atau kredensial SNMPv3.
- Polling status perangkat dan status port melalui SNMP.
- Pemilihan switch dan port yang dipantau.
- Deteksi transisi status port UP/DOWN.
- Dashboard ringkasan dan daftar event.
- Riwayat perubahan status.
- PWA: manifest, service worker, installability, responsive layout.
- Pengaturan interval polling dan preferensi notifikasi.

### 5.2 Tidak termasuk MVP
- Konfigurasi VLAN atau perubahan konfigurasi switch.
- Backup/restore konfigurasi perangkat.
- Network discovery otomatis berbasis subnet.
- Topologi jaringan interaktif.
- Multi-tenant SaaS dan role/permission kompleks.
- Pengelolaan perangkat selain switch (router, firewall, server), kecuali kelak ditambahkan.

## 6. Arsitektur dan Batasan Teknis

### 6.1 Prinsip arsitektur

**Browser PWA tidak dapat mengirim paket SNMP melalui UDP secara langsung.** Karena itu, PWA membutuhkan backend/API dan SNMP Agent/Gateway yang berada pada jaringan yang dapat menjangkau switch.

Komponen:
1. **PWA Frontend:** HTML, CSS, JavaScript murni; berjalan di Android browser.
2. **Monitoring API:** menyediakan endpoint HTTPS untuk inventaris, status, event, dan preferensi.
3. **SNMP Collector/Agent:** melakukan SNMP GET/WALK ke switch, membaca interface status, lalu mengirim hasil ke API/storage.
4. **Database:** menyimpan inventaris, konfigurasi terenkripsi, status terakhir, dan event.
5. **Notification service:** mengirim Web Push untuk perangkat yang telah memberi izin; event juga ditampilkan di dalam aplikasi.

### 6.2 Pilihan implementasi backend

Backend bukan bagian dari frontend PWA. Untuk mempertahankan larangan Node.js:
- Rekomendasi: **Go** untuk collector/API sebagai binary/service ringan; atau
- Alternatif: **Python** untuk service API dan SNMP collector.

Implementasi backend dan pemilihan database perlu ditetapkan sebelum tahap integrasi SNMP. Jangan menanam kredensial SNMP di JavaScript frontend.

### 6.3 Alur data

1. Pengguna mendaftarkan switch melalui PWA atau mengimpor CSV.
2. PWA mengirim konfigurasi ke Monitoring API melalui HTTPS.
3. Collector melakukan polling SNMP sesuai interval.
4. Collector membaca status interface dan membandingkannya dengan status sebelumnya.
5. Jika terjadi transisi UP↔DOWN, sistem menyimpan event.
6. Sistem mengirim event ke dashboard dan, jika tersedia/diizinkan, Web Push.
7. PWA memperbarui dashboard dan menampilkan notifikasi.

### 6.4 SNMP

- MVP mendukung SNMP v2c dan v3.
- SNMP v2c community wajib disimpan di sisi server, bukan di browser.
- SNMPv3 menyimpan username, security level, authentication/privacy protocol dan secret secara aman.
- Gunakan read-only access untuk monitoring.
- Default UDP port: 161; nilai dapat dikonfigurasi.
- OID standar interface yang menjadi acuan:
  - `ifDescr` — `1.3.6.1.2.1.2.2.1.2`
  - `ifAdminStatus` — `1.3.6.1.2.1.2.2.1.7`
  - `ifOperStatus` — `1.3.6.1.2.1.2.2.1.8`
  - `ifName` — `1.3.6.1.2.1.31.1.1.1.1`
- Status operasional port menjadi indikator utama UP/DOWN. Status admin dapat ditampilkan sebagai informasi tambahan.
- Status selain UP harus ditampilkan sebagai kategori non-UP/UNKNOWN sesuai pemetaan implementasi; jangan menganggap semua status non-UP sebagai kabel putus.

## 7. Kebutuhan Fungsional

### FR-01 — Manajemen Switch
Pengguna dapat:
- Menambah switch dengan nama, alamat IP/hostname, lokasi, vendor/model (opsional), SNMP version, port SNMP, dan kredensial.
- Mengedit dan menghapus switch.
- Melakukan uji koneksi SNMP.
- Melihat status koneksi terakhir dan waktu polling terakhir.

### FR-02 — Import CSV
- Pengguna memilih file CSV dari perangkat Android.
- Sistem memvalidasi header, tipe data, alamat host, versi SNMP, dan kolom wajib.
- Tampilkan preview sebelum data disimpan.
- Tampilkan jumlah berhasil dan gagal beserta alasan per baris.
- Duplikasi berdasarkan kombinasi identitas yang ditentukan (misalnya hostname/IP) harus ditangani dengan pilihan skip atau update.
- Import tidak boleh menimpa data tanpa konfirmasi.

Format CSV minimum yang disarankan:

```csv
name,host,location,snmp_version,snmp_port,community,enabled
SW-Core,192.168.1.1,Server Room,v2c,161,REDACTED,true
SW-Access-01,192.168.1.2,Lantai 1,v2c,161,REDACTED,true
```

Catatan keamanan: contoh `REDACTED` hanya placeholder. File CSV yang berisi community/secret merupakan data sensitif. Berikan peringatan sebelum export dan jangan pernah menyertakan kredensial secara default. Opsi export kredensial, jika kelak disediakan, harus eksplisit dan dilindungi.

### FR-03 — Export CSV
- Export daftar switch ke CSV UTF-8.
- Default export tidak menyertakan community, password, atau secret SNMPv3.
- Pengguna dapat memilih apakah ingin mengekspor seluruh daftar atau hasil filter.
- File menggunakan header yang konsisten dengan format import.

### FR-04 — Pemantauan Port
- Menampilkan daftar interface per switch.
- Menampilkan nama/nomor port, ifDescr/ifName, admin status, operational status, dan waktu pembaruan.
- Pengguna dapat memilih port tertentu untuk dipantau.
- Pengguna dapat memilih seluruh port pada sebuah switch.
- Port yang tidak dipilih tidak menghasilkan notifikasi perubahan, kecuali event sistem yang bersifat kritis.

### FR-05 — Deteksi Perubahan Status
- Bandingkan status operasional saat ini dengan status valid terakhir.
- Buat event hanya ketika terjadi perubahan status.
- Hindari notifikasi berulang untuk status yang tidak berubah.
- Sediakan mekanisme debounce/konfirmasi polling untuk mengurangi false positive.
- Catat waktu, switch, port, status sebelumnya, status baru, dan sumber event.
- Bedakan status DOWN dari UNKNOWN, timeout, dan perangkat tidak dapat dijangkau.

### FR-06 — Notifikasi
- Pengguna dapat mengaktifkan notifikasi per switch dan/atau per port.
- Tampilkan notifikasi di dalam aplikasi saat aplikasi aktif.
- Web Push digunakan jika browser mendukung, izin diberikan, dan VAPID/push service telah dikonfigurasi.
- Notifikasi menyebut nama switch, port, perubahan status, dan waktu.
- Pengguna dapat membuka detail port dari daftar event/notifikasi.
- Jika izin notifikasi ditolak, event tetap tersimpan dan terlihat di dashboard.

### FR-07 — Dashboard
Dashboard menampilkan:
- Total switch terdaftar.
- Switch UP, DOWN, dan UNKNOWN.
- Total port terpantau.
- Port UP dan DOWN.
- Perubahan status terbaru.
- Switch yang mengalami gangguan.
- Waktu pembaruan data terakhir.

### FR-08 — Riwayat Event
- Daftar event dapat difilter berdasarkan switch, port, jenis perubahan, dan rentang tanggal.
- Event dapat dibuka untuk melihat detail.
- Data event disimpan sesuai retensi yang dapat dikonfigurasi.

### FR-09 — Pengaturan
- Interval polling dapat dikonfigurasi oleh administrator.
- Pengaturan zona waktu dan preferensi notifikasi.
- Konfigurasi API endpoint.
- Indikator koneksi aplikasi ke server monitoring.

## 8. Kebutuhan Non-Fungsional

- **UI/UX:** clean, profesional, mobile-first, konsisten dengan pola Android.
- **Responsif:** nyaman digunakan pada layar ponsel dan tablet.
- **Performa:** dashboard ringkasan ditampilkan cepat untuk inventaris skala MVP.
- **Keamanan:** HTTPS, autentikasi API, validasi input, proteksi kredensial, dan prinsip least privilege.
- **Penyimpanan lokal:** hanya untuk preferensi/cache non-rahasia; jangan simpan secret SNMP di localStorage.
- **Offline:** shell aplikasi dapat dibuka; data monitoring terakhir diberi label stale/offline dan tidak boleh ditampilkan sebagai data live.
- **Kompatibilitas:** Android Chrome/Chromium modern; fitur push bergantung dukungan browser/OS.
- **Aksesibilitas:** kontras memadai, ukuran target sentuh nyaman, label jelas, status tidak dibedakan hanya dengan warna.

## 9. Panduan UI

### Navigasi utama
- Dashboard
- Switch
- Events
- Settings

### Halaman
1. **Dashboard:** kartu ringkasan, status switch, port bermasalah, event terbaru.
2. **Switch List:** pencarian, filter status, tombol tambah, import, export.
3. **Switch Detail:** informasi perangkat, status SNMP, daftar port, toggle monitoring.
4. **Add/Edit Switch:** form sederhana dengan validasi dan tombol Test SNMP.
5. **Events:** timeline perubahan dengan filter.
6. **Settings:** polling, notifikasi, API, dan informasi aplikasi.

### Visual
- Tampilan terang sebagai default, dark mode sebagai opsi.
- Card sederhana, radius moderat, whitespace cukup.
- Status menggunakan label dan ikon selain warna:
  - UP: hijau + label UP
  - DOWN: merah + label DOWN
  - UNKNOWN: abu-abu/amber + label UNKNOWN
- Gunakan bottom navigation pada layar ponsel.

## 10. Model Data Konseptual

### Switch
- id
- name
- host
- location
- vendor
- model
- snmp_version
- snmp_port
- credential_reference
- enabled
- created_at
- updated_at

### Port
- id
- switch_id
- if_index
- if_name
- if_descr
- admin_status
- oper_status
- monitoring_enabled
- last_polled_at

### PortEvent
- id
- switch_id
- port_id
- previous_status
- current_status
- detected_at
- acknowledged_at (nullable)

### UserPreference
- notification_enabled
- polling_interval
- timezone
- theme

Secret SNMP harus dikelola di backend/secret store dan direferensikan melalui `credential_reference`; jangan disimpan dalam model yang dikirim ke frontend.

## 11. API Konseptual

Endpoint berikut adalah rancangan awal, bukan kontrak final:

| Method | Endpoint | Kegunaan |
|---|---|---|
| GET | `/api/v1/switches` | Daftar switch |
| POST | `/api/v1/switches` | Tambah switch |
| GET | `/api/v1/switches/{id}` | Detail switch |
| PATCH | `/api/v1/switches/{id}` | Ubah switch |
| DELETE | `/api/v1/switches/{id}` | Hapus switch |
| POST | `/api/v1/switches/import` | Import CSV |
| GET | `/api/v1/switches/export` | Export CSV |
| POST | `/api/v1/switches/{id}/test` | Test SNMP |
| GET | `/api/v1/switches/{id}/ports` | Daftar port |
| PATCH | `/api/v1/ports/{id}/monitoring` | Aktif/nonaktif monitoring port |
| GET | `/api/v1/dashboard` | Ringkasan dashboard |
| GET | `/api/v1/events` | Riwayat event |
| POST | `/api/v1/push/subscribe` | Registrasi subscription Web Push |

Semua endpoint memerlukan autentikasi kecuali endpoint publik yang secara eksplisit dibutuhkan untuk bootstrap PWA.

## 12. Acceptance Criteria

MVP dinyatakan memenuhi PRD jika:

1. PWA dapat dibuka dan di-install pada Android browser yang kompatibel.
2. Frontend hanya menggunakan HTML, CSS, dan JavaScript standar tanpa React/Node.js/bundler.
3. Pengguna dapat menambah, mengubah, dan menghapus switch.
4. CSV valid dapat di-preview, diimpor, dan diekspor tanpa kredensial secara default.
5. Collector berhasil membaca daftar interface dan status port dari switch SNMP yang kompatibel.
6. Pengguna dapat memilih switch/port yang ingin dipantau.
7. Perubahan UP ke DOWN dan DOWN ke UP menghasilkan event satu kali per transisi yang terkonfirmasi.
8. Dashboard membedakan UP, DOWN, UNKNOWN, dan data stale.
9. Event tetap dapat dilihat ketika izin push ditolak atau push tidak tersedia.
10. Secret SNMP tidak dikirim ke browser atau disimpan di localStorage.
11. Kegagalan koneksi/polling ditampilkan sebagai masalah komunikasi, bukan otomatis dianggap port DOWN.

## 13. Tahapan Pengembangan

### Phase 1 — PWA UI & Inventaris
- Struktur HTML/CSS/JS.
- Manifest dan service worker.
- Dashboard dengan data contoh.
- CRUD switch.
- Import/export CSV.

### Phase 2 — Monitoring Backend
- API dan autentikasi.
- SNMP collector.
- Discovery interface dan polling.
- Penyimpanan status terakhir.

### Phase 3 — Event & Notifikasi
- Deteksi perubahan status.
- Riwayat event.
- Pemilihan switch/port.
- Web Push dan fallback in-app.

### Phase 4 — Stabilitas & Rilis
- Pengujian perangkat/vendor.
- Pengujian keamanan.
- Uji performa dan penggunaan Android.
- Dokumentasi instalasi dan deployment.

## 14. Risiko dan Mitigasi

| Risiko | Mitigasi |
|---|---|
| PWA tidak dapat melakukan SNMP/UDP langsung | Gunakan SNMP Collector di jaringan perangkat |
| Android membatasi background execution | Polling berjalan di server; jangan bergantung pada tab PWA yang aktif |
| Push tidak tersedia/izin ditolak | Simpan event di server dan tampilkan saat aplikasi dibuka |
| SNMP timeout dianggap port DOWN | Pisahkan status perangkat unreachable, timeout, UNKNOWN, dan oper status |
| Kredensial bocor melalui CSV/browser | Secret disimpan di server; export tanpa secret secara default |
| Vendor memiliki implementasi MIB berbeda | Mulai dari IF-MIB standar dan sediakan pemetaan vendor di fase lanjutan |

## 15. Struktur Repository yang Disarankan

```text
MonitoringSwitch/
├── README.md
├── PRD.md
├── docs/
│   ├── ARCHITECTURE.md
│   ├── API.md
│   └── CSV-FORMAT.md
├── frontend/
│   ├── index.html
│   ├── manifest.webmanifest
│   ├── service-worker.js
│   ├── css/
│   │   └── app.css
│   ├── js/
│   │   ├── app.js
│   │   ├── api.js
│   │   ├── switches.js
│   │   ├── dashboard.js
│   │   └── csv.js
│   └── assets/
├── backend/
│   └── README.md
└── .github/
    └── ISSUE_TEMPLATE/
```

Folder backend adalah service terpisah dan tidak mengharuskan Node.js. Teknologi backend final diputuskan pada tahap desain teknis.

## 16. Definition of Done

- Fitur sesuai acceptance criteria.
- Tidak ada secret SNMP di source frontend, repository, atau browser storage.
- Error dan empty states ditangani.
- Dokumentasi konfigurasi dan deployment tersedia.
- Pengujian manual Android selesai.
- Perubahan dikirim melalui commit/PR dengan deskripsi dan langkah pengujian.

---

**Catatan keputusan:** PRD ini menetapkan frontend PWA tanpa Node.js/React. SNMP membutuhkan collector/API di sisi jaringan. Pilihan bahasa backend, database, autentikasi, dan push provider perlu dikunci sebelum implementasi Phase 2.
