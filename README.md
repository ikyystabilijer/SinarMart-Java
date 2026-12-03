# APLIKASI POINT OF SALE (POS) TOKO SINAR MART
**SMK Bina Informatika - Sumatif Akhir Semester (SAS)**  
**Mata Pelajaran:** Pemrograman Berbasis Teks dan Grafis (PTG)  
**Tingkat / Keahlian:** XI / Rekayasa Perangkat Lunak (RPL)

---

## 1. DESKRIPSI PROYEK
Aplikasi Kasir POS Desktop berbasis Graphical User Interface (Java Swing JFrame Form) untuk memodernisasi Toko Sinar Mart dengan implementasi interaksi antar objek (OOP), validasi ketat 10 aturan bisnis, pencetakan struk transaksi, dan mekanisme sinkronisasi offline-to-online yang aman dari pencatatan ganda (*Idempotency Deduplication*).

---

## 2. STRUKTUR DAN DESAIN KELAS (OOP)

Aplikasi dirancang dengan arsitektur bersih (*Separation of Concerns*), memisahkan Model Data, Logika Bisnis (*Service*), dan Antarmuka Pengguna (*GUI JFrame Form*):

- **`sinarmart.model.Barang`**: Menyimpan atribut barang, validasi harga jual $\ge$ harga beli (Aturan 1), metode pengecekan dan pengurangan stok (Aturan 2), serta batas minimum stok (Aturan 8).
- **`sinarmart.model.DetailTransaksi`**: Menyimpan barang, jumlah beli, harga satuan saat transaksi, dan kalkulasi subtotal.
- **`sinarmart.model.Transaksi`**: Inti transaksi yang menghasilkan nomor otomatis berurutan `TRX-yyyyMMdd-NNNN` (Aturan 5), membuat kunci unik *idempotency* (UUID), menghitung diskon 5% hanya jika belanja $> \text{Rp}100.000$ (Aturan 3), serta mengunci transaksi agar tidak dapat diubah setelah lunas (Aturan 6).
- **`sinarmart.model.Pembayaran` (Abstrak)**:
  - **`PembayaranTunai`**: Memvalidasi nominal tunai diterima, menolak pembayaran kurang (Aturan 4), dan menghitung kembalian.
  - **`PembayaranNonTunai`**: Memvalidasi referensi pembayaran QRIS / Transfer Bank.
- **`sinarmart.model.Shift`**: Mengelola modal awal, rekapitulasi penjualan tunai & non-tunai, perhitungan uang seharusnya di laci, dan pencatatan selisih kas fisik. Menolak kasir membuka shift baru jika masih ada shift aktif (Aturan 9).
- **`sinarmart.model.Struk`**: Memformat bukti pembayaran teks persis sesuai stimulus soal, menyediakan pratinjau di layar dan penyimpanan berkas fisik `.txt`.
- **`sinarmart.model.AntreanKirim`**: Menyimpan transaksi lokal saat jaringan offline dan mengalirkan data ke server saat jaringan pulih.
- **`sinarmart.model.LayananServer`**: Simulasi layanan backend server dengan tombol pemutus jaringan dan verifikasi kunci unik (*Idempotency Deduplication*) untuk menyelesaikan masalah pencatatan ganda pada Bukti 1 & 2.
- **`sinarmart.model.Pemasok`**: Menyimpan data 12 pemasok tetap Toko Sinar Mart.
- **`sinarmart.model.PurchaseOrder`**: Mengelola pesanan pembelian (PO) ke pemasok dengan penomoran otomatis `PO-yyyyMMdd-NNNN` dan status pengiriman.
- **`sinarmart.model.PenerimaanBarang`**: Mencatat penerimaan barang masuk berdasarkan faktur & PO, pemisahan jumlah kondisi baik vs cacat/rusak, catatan kondisi barang, serta metode pembayaran **Tunai** atau **Utang Dagang** beserta tanggal jatuh tempo.
- **`sinarmart.model.ReturBarang`**: Mengelola pengajuan retur pelanggan (wajib nomor transaksi/struk, maksimal 2 hari sesuai Aturan 7), serta pemisahan barang layak jual vs barang rusak/kerugian setelah otorisasi pemilik.
- **`sinarmart.service.KasirService`**: Pusat pengendali alur bisnis yang menghubungkan objek model dengan GUI.
- **`sinarmart.database.Koneksi`**: Manajemen koneksi MySQL dengan fallback offline yang aman.

---

## 3. SELURUH FORM MENGGUNAKAN JFRAME FORM (NETBEANS BUILDER COMPATIBLE)

Setiap halaman antarmuka dibuat menggunakan **JFrame Form** resmi NetBeans (`.java` berpasangan dengan `.form` XML):
1. **`FormLogin`** (`FormLogin.java` & `FormLogin.form`): Halaman masuk multi-role (`kasir`, `admin_gudang`, `pemilik`, dan `pemasok`).
2. **`FormBukaShift`** (`FormBukaShift.java` & `FormBukaShift.form`): Input modal awal kas dan validasi shift tunggal.
3. **`FormTransaksiKasir`** (`FormTransaksiKasir.java` & `FormTransaksiKasir.form`): Dashboard utama kasir, pencarian barang, keranjang tabel, kalkulasi diskon otomatis, indikator & tombol simulasi putus/hubung jaringan online-offline, tombol **Buka Shift Baru** (uji shift ganda), dan akses **Retur Barang**.
4. **`FormPembayaran`** (`FormPembayaran.java` & `FormPembayaran.form`): Pemilihan Tunai/QRIS/Bank, kalkulasi kembalian, dan validasi uang kurang.
5. **`FormTutupShift`** (`FormTutupShift.java` & `FormTutupShift.form`): Rekapitulasi penjualan shift, input uang fisik, perhitungan selisih, dan penguncian shift.
6. **`FormRiwayatAntrean`** (`FormRiwayatAntrean.java` & `FormRiwayatAntrean.form`): Pemantauan status kirim antrean lokal, tombol sinkronisasi manual ke server, serta tombol **Ubah / Hapus Transaksi** (uji *immutability* transaksi lunas).
7. **`FormKelolaBarang`** (`FormKelolaBarang.java` & `FormKelolaBarang.form`): Manajemen produk untuk admin gudang / pemilik dengan validasi pencegahan duplikasi barcode unik, penonaktifan barang (*soft delete*), tombol kembali ke beranda pemilik, dan akses ke **Pengadaan PO & Terima**.
8. **`FormPengadaanBarang`** (`FormPengadaanBarang.java`): Monitoring barang di bawah stok minimum, penerbitan **Purchase Order (PO)** ke 12 pemasok tetap, pencatatan barang masuk (baik vs cacat/rusak, catatan kondisi, pembayaran **Tunai / Utang Dagang** + jatuh tempo), serta **Verifikasi Pemilik** sebelum stok bertambah.
9. **`FormPemasok`** (`FormPemasok.java`): Portal khusus role **`pemasok`** untuk melihat daftar PO masuk, menandai pengiriman barang, memantau catatan barang cacat/rusak, dan melihat status pembayaran (Tunai / Utang + jatuh tempo).
10. **`FormReturBarang`** (`FormReturBarang.java`): Pengajuan retur pelanggan oleh kasir (validasi struk & batas maksimal 2 hari) dan otorisasi oleh pemilik (barang layak jual masuk kembali ke stok, barang rusak dicatat sebagai kerugian).
11. **`FormLaporanPemilik`** (`FormLaporanPemilik.java`): Dashboard pemilik dengan filter periode (**Semua / Hari Ini / Minggu Ini / Bulan Ini**), komposisi metode bayar, **Laporan Laba Kotor per Produk**, **Catatan Shift Kasir** per periode, peringatan stok menipis, serta akses verifikasi pengadaan & otorisasi retur.

---

## 4. DATABASE (`database.sql`)
Struktur database lengkap tersedia di berkas [`database.sql`](database.sql) untuk diimpor ke MySQL / MariaDB (nama database: `sinar_mart`):
- **`pengguna`**: Akun login multi-role (`pemilik`, `kasir`, `admin_gudang`, `pemasok`) beserta `pemasok_id`.
- **`barang`**: Data produk dengan kode/barcode unik, harga beli, harga jual, stok, stok minimum, status aktif, dan trigger audit perubahan harga (`tg_barang_au`).
- **`pemasok`**: 12 data pemasok tetap Toko Sinar Mart.
- **`purchase_order`**: Data pesanan pembelian (PO) ke pemasok.
- **`penerimaan` & `detail_penerimaan`**: Pencatatan faktur barang masuk, jumlah baik/rusak, catatan kondisi, pembayaran `tunai`/`utang` + jatuh tempo, serta verifikasi pemilik.
- **`shift`**: Data shift kasir (modal awal, uang fisik, selisih, status terkunci).
- **`transaksi` & `detail_transaksi`**: Transaksi penjualan dengan `kunci_idempoten`, trigger cek/kurangi stok (`trg_t1_cek_stok`, `trg_t2_kurangi_stok`), dan trigger larangan ubah/hapus transaksi lunas (`tg_transaksi_bd`, `tg_transaksi_bu`).
- **`retur`**: Data retur pelanggan dengan batas waktu, kondisi layak jual, nilai kerugian, dan persetujuan pemilik.
- **`jejak_perubahan`**: Log audit perubahan harga, verifikasi penerimaan, dan penandaan duplikat.

---

## 5. AKUN PENGGUNA DEFAULT
| Username | Password | Nama Lengkap | Peran (*Role*) | Hak Akses |
|---|---|---|---|---|
| `rina` | `kasir123` | Rina | `kasir` | Buka Shift, Transaksi POS, Cetak Struk, Antrean Offline, Retur Pelanggan, Tutup Shift |
| `admin_gudang` / `agus` | `admin123` | Admin Gudang | `admin_gudang` | Kelola Data Barang (validasi barcode unik), Stok Masuk, Buat PO, Catat Penerimaan Barang |
| `pemilik` / `budi` | `pemilik123` | Budi Santoso | `pemilik` | Semua Menu, Laporan Penjualan & Laba per Produk, Catatan Shift Mingguan/Bulanan, Verifikasi Penerimaan & Retur |
| `pemasok1` | `pemasok123` | CV Tirta Makmur | `pemasok` | Portal Pemasok: Lihat PO Masuk, Tandai Pengiriman, Lihat Catatan Barang Cacat & Status Pembayaran |

---

## 6. HASIL PENGUJIAN OTOMATIS (UNIT TEST)
Pengujian dijalankan dengan JUnit 4 mencakup 9 skenario pengujian komprehensif:

| No | Nama Unit Test | Kriteria Pengujian | Hasil |
|---|---|---|:---:|
| 1 | `testDiskon5PersenBelanjaDiatas100Ribu` | Total belanja > Rp100.000 otomatis mendapatkan diskon 5% (Subtotal Rp119.000 $\rightarrow$ Diskon Rp5.950 $\rightarrow$ Total Rp113.050) | **LULUS** |
| 2 | `testTanpaDiskonJikaTepatAtauKurang100Ribu` | Total belanja tepat Rp100.000 atau kurang TIDAK mendapatkan diskon (Diskon = 0%) | **LULUS** |
| 3 | `testValidasiStokKurangDitolak` | Transaksi ditolak dengan melempar `IllegalArgumentException` jika kuantitas diminta > stok tersedia | **LULUS** |
| 4 | `testValidasiPembayaranTunaiKurangDitolak` | Pembayaran tunai ditolak jika nominal uang diterima kurang dari total tagihan | **LULUS** |
| 5 | `testImmutabilityTransaksiLunas` | Transaksi lunas dikunci (`isLunas = true`), penambahan atau penghapusan item ditolak | **LULUS** |
| 6 | `testIdempotencyKirimUlangAmanTanpaDuplikasi` | Kirim ulang transaksi yang sama saat jaringan pulih diabaikan oleh server via kunci unik (Bukti 1-2 terpecahkan) | **LULUS** |
| 7 | `testPembukaanShiftKeduaDitolak` | Kasir ditolak membuka shift baru jika masih memiliki shift berstatus OPEN | **LULUS** |
| 8 | `testFormatStrukSesuaiStimulus` | Format fisik teks struk dan seluruh angka identik dengan stimulus lembar soal | **LULUS** |
| 9 | `testPersistensiAntreanOfflineTotalTidakNolSetelahRestart` | Data antrean lokal di `offline_queue.txt` tetap terbaca utuh setelah restart aplikasi | **LULUS** |

---

## 7. CARA MENJALANKAN APLIKASI
### Melalui NetBeans IDE:
1. Buka aplikasi NetBeans IDE.
2. Pilih menu **File -> Open Project**, lalu arahkan ke folder `/home/ikyys/NetBeansProjects/SinarMart`.
3. Buka form di `sinarmart.gui` (misal `FormTransaksiKasir.java`), klik tab **Design** untuk melihat tampilan grafis visual Matisse.
4. Klik kanan project **SinarMart** -> **Run** (atau tekan **F6**).

### Melalui Terminal:
```bash
cd /home/ikyys/NetBeansProjects/SinarMart
java -jar dist/SinarMart.jar
```
