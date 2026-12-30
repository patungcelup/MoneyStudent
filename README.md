Markdown
# MoneyStudent (UangGue) — v2.0

Aplikasi desktop pengelolaan keuangan mahasiswa berbasis **Java Swing** dengan penyimpanan offline **CSV**. Project ini merupakan pengembangan lanjutan dari tugas **PBL Pemrograman Berbasis Objek (PBO) Kelompok 2** di **Politeknik Negeri Jakarta**.

Versi **v2.0** memisahkan pencatatan saldo menjadi dua dompet yang saling terintegrasi—**E-MONEY** (m-banking / e-wallet) dan **CASH** (uang tunai)—lengkap dengan fitur transfer antar-dompet agar perpindahan saldo tidak mengacaukan total pemasukan maupun pengeluaran.

## Fitur Utama

* **Dual Wallet (E-Money & Cash):** Memantau total saldo gabungan sekaligus rincian pemasukan, pengeluaran, dan transfer masing-masing dompet di Dashboard.
* **Transfer Saldo (Tarik Tunai / Top Up):** Memindahkan saldo dari `E-MONEY -> CASH` atau `CASH -> E-MONEY` tanpa menambah total pemasukan/pengeluaran.
* **CRUD Transaksi & Kategori:** Tambah, edit, dan hapus transaksi maupun kategori, lengkap dengan validasi input dan peringatan konfirmasi apabila saldo akan menjadi minus.
* **Urutan Terbaru Otomatis:** Riwayat transaksi diurutkan dari tanggal terbaru (dan ID terakhir dibuat jika berada di tanggal yang sama).
* **Pencarian & Filter Terintegrasi:** Filter transaksi berdasarkan kata kunci, tipe keuangan (`Semua Tipe`, `E-MONEY`, `CASH`), dan bulan.
* **Laporan & Ekspor CSV:** Ringkasan laporan menyesuaikan filter aktif dan dapat diekspor menjadi `laporan.csv`, `laporan_emoney.csv`, atau `laporan_cash.csv`.
* **Kompatibilitas Mundur:** Tetap dapat membaca file `data/transaksi.csv` format lama (6 kolom) dan otomatis mengonversinya ke format v2.0 (8 kolom) saat data diperbarui.

## Cara Menjalankan

Pastikan **JDK (Java Development Kit)** sudah terpasang di komputer.

1. Masuk ke folder project melalui terminal:
   ```bash
   cd MoneyStudent

2. Compile file Java:
Bash
javac MoneyStudent.java

3. Jalankan aplikasi:
Bash
java MoneyStudent

Data transaksi akan dibuat dan disimpan otomatis di dalam folder data/ (kategori.csv dan transaksi.csv). Folder ini diabaikan oleh Git melalui .gitignore agar data keuangan pribadi tidak ikut ter-upload.

Konsep PBO yang Diterapkan
Encapsulation: Penggunaan access modifier private dan getter/setter pada class model (Kategori, Transaksi).

Inheritance & Abstract Class: Pemasukan, Pengeluaran, dan Transfer mewarisi abstract class Transaksi, serta LaporanPanel mewarisi TransaksiPanel.

Polymorphism & Overloading: Override hitungDampakSaldo() dan hitungDampakSaldo(String targetTipe) serta method overloading pada TransaksiService.

Interface: Kontrak ekspor laporan pada interface Exportable yang diimplementasikan oleh CsvStorage.

Exception Handling & File I/O: Custom exception InvalidInputException, validasi input melalui InputValidator, serta baca/tulis CSV menggunakan Scanner dan FileWriter.

Kredit & Riwayat Pengembangan
Versi Awal (v1.0 — PBL PBO Kelompok 2)
Adrian Panji Ramadhani — Kategori & KategoriPanel (CRUD kategori)

Adrian Yudha Prasetya — MainFrame & DashboardPanel (sidebar & kartu ringkasan)

Attar Nashwan Asrum — TransaksiService & TransaksiPanel (CRUD, hitung, cari, filter)

Muhammad Rizki Fatih — Exportable, CsvStorage, & LaporanPanel (File I/O & laporan CSV)

Nazwa Aulia Salsabillah — InvalidInputException, InputValidator, & FormatHelper

Radit Restu Juniarko — main, abstract Transaksi, inheritance & polymorphism

Pengembangan Lanjutan (v2.0 — Personal)
Dikembangkan oleh Muhammad Rizki Fatih:

Pemisahan tipe keuangan E-MONEY dan CASH yang terintegrasi di seluruh menu.

Penambahan class Transfer untuk tarik tunai dan top up antar-dompet.

Pengurutan riwayat transaksi dari tanggal terbaru ke terlama.

Penyempurnaan tampilan tabel riwayat, perataan kolom, warna status transaksi, dan kartu saldo.

[cite: 1]

### Tips Singkat Sebelum `git push`
* Pastikan lu **belum** mem-push folder `data/` sebelumnya. Kalau nanti pas mau nambahin screenshot tampilan di `README.md`, pakai data contoh (*dummy data*) dulu biar catatan pribadi nggak ikut kelihatan.
* File **`MoneyStudent.bat`** ikut di-ignore (`*.bat`) supaya path lokal laptop lu (`D:\Semangat Politeknik\...`) nggak kebawa ke repo publik.