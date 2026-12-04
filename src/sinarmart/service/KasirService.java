package sinarmart.service;

import sinarmart.database.Koneksi;
import sinarmart.model.*;

import java.security.MessageDigest;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.Date;

/**
 * Service Layer Pusat Logika Bisnis Toko Sinar Mart
 * Memisahkan logika bisnis dari antarmuka pengguna (GUI).
 */
public class KasirService {
    private static KasirService instance;

    private final Map<String, Barang> catalogBarang = new LinkedHashMap<>();
    private final List<Shift> riwayatShift = new ArrayList<>();
    private final List<Pemasok> daftarPemasok = new ArrayList<>();
    private final List<PurchaseOrder> daftarPO = new ArrayList<>();
    private final List<PenerimaanBarang> daftarPenerimaan = new ArrayList<>();
    private final List<ReturBarang> daftarRetur = new ArrayList<>();
    private Shift shiftAktif = null;
    private int counterTransaksiHariIni = 0;
    private String tanggalCounter = "";
    private int counterShiftHariIni = 0;
    private int counterPoHariIni = 0;
    private int counterReturHariIni = 0;
    private int currentUserId = 2; // Default Rina (id=2)

    private final LayananServer server = LayananServer.getInstance();
    private final AntreanKirim antreanKirim = AntreanKirim.getInstance();

    public static synchronized KasirService getInstance() {
        if (instance == null) {
            instance = new KasirService();
        }
        return instance;
    }

    public KasirService() {
        inisialisasiKatalogAwal();
        inisialisasiDataAwalOperasional();
        muatBarangDariDatabase();
        muatPemasokDariDatabase();
        muatShiftDariDatabase();
    }

    private void inisialisasiKatalogAwal() {
        // Data default sesuai kasus Sinar Mart (kode B001-B010 sesuai database sinar_mart)
        tambahKatalog(new Barang("B001", "Beras 5 kg", "Sembako", "kantong", 62000, 68000, 38, 10, true));
        tambahKatalog(new Barang("B002", "Minyak 1 L", "Sembako", "botol", 16000, 18000, 60, 15, true));
        tambahKatalog(new Barang("B003", "Teh Botol", "Minuman", "botol", 3800, 5000, 116, 24, true));
        tambahKatalog(new Barang("B004", "Air Mineral 600 ml", "Minuman", "botol", 2000, 3000, 32, 24, true));
        tambahKatalog(new Barang("B005", "Gula 1 kg", "Sembako", "kantong", 14000, 16000, 8, 12, true)); // Stok di bawah minimum
        tambahKatalog(new Barang("B006", "Mie Instan Goreng", "Makanan Ringan", "bungkus", 2800, 3500, 80, 15, true));
        tambahKatalog(new Barang("B007", "Sabun Mandi 85g", "Perlengkapan Mandi", "buah", 4000, 5500, 15, 5, true));
        tambahKatalog(new Barang("B008", "Shampoo 170ml", "Perlengkapan Mandi", "botol", 19000, 24000, 12, 4, true));
        tambahKatalog(new Barang("B009", "Kopi Bubuk 150g", "Minuman", "bungkus", 9500, 12500, 22, 6, true));
        tambahKatalog(new Barang("B010", "Pasta Gigi 120g", "Perlengkapan Mandi", "tube", 11000, 14500, 18, 5, true));
    }

    private void tambahKatalog(Barang b) {
        catalogBarang.put(b.getKodeBarang().toUpperCase(), b);
    }

    public void muatBarangDariDatabase() {
        Connection conn = Koneksi.getKoneksi();
        if (conn == null) return;

        String sql = "SELECT kode, nama, kategori, satuan, harga_beli, harga_jual, stok, stok_minimum, aktif FROM barang";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            Map<String, Barang> dbItems = new LinkedHashMap<>();
            while (rs.next()) {
                Barang b = new Barang(
                    rs.getString("kode"),
                    rs.getString("nama"),
                    rs.getString("kategori"),
                    rs.getString("satuan"),
                    rs.getDouble("harga_beli"),
                    rs.getDouble("harga_jual"),
                    rs.getInt("stok"),
                    rs.getInt("stok_minimum"),
                    rs.getBoolean("aktif")
                );
                dbItems.put(b.getKodeBarang().toUpperCase(), b);
            }
            if (!dbItems.isEmpty()) {
                catalogBarang.clear();
                catalogBarang.putAll(dbItems);
            }
        } catch (SQLException e) {
            System.err.println("[SERVICE] Info DB barang: " + e.getMessage());
        }
    }

    // ==========================================
    // LOGIKA AUTENTIKASI PENGGUNA
    // ==========================================
    public static class UserInfo {
        public int id;
        public String username;
        public String nama;
        public String role;
        public int pemasokId;

        public UserInfo(int id, String username, String nama, String role) {
            this(id, username, nama, role, 0);
        }

        public UserInfo(int id, String username, String nama, String role, int pemasokId) {
            this.id = id;
            this.username = username;
            this.nama = nama;
            this.role = role;
            this.pemasokId = pemasokId;
        }
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return input;
        }
    }

    public UserInfo login(String username, String password) {
        // Cek database terlebih dahulu jika online (tabel pengguna di sinar_mart)
        Connection conn = Koneksi.getKoneksi();
        if (conn != null) {
            String sql = "SELECT id, nama, username, password_hash, peran, pemasok_id FROM pengguna WHERE username = ? AND aktif = 1";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String dbHash = rs.getString("password_hash");
                        String inputHash = sha256(password);
                        if (dbHash != null && (dbHash.equalsIgnoreCase(inputHash) || dbHash.equals(password))) {
                            int uid = rs.getInt("id");
                            int pid = rs.getInt("pemasok_id");
                            this.currentUserId = uid;
                            return new UserInfo(
                                uid,
                                rs.getString("username"),
                                rs.getString("nama"),
                                rs.getString("peran"),
                                pid
                            );
                        }
                    }
                }
            } catch (SQLException ex) {
                System.err.println("[LOGIN DB INFO] " + ex.getMessage());
            }
        }

        // Fallback akun default jika DB belum aktif atau kredensial default dipakai
        if ("rina".equalsIgnoreCase(username) && "kasir123".equals(password)) {
            this.currentUserId = 2;
            return new UserInfo(2, "rina", "Rina", "kasir");
        } else if (("agus".equalsIgnoreCase(username) && "admin123".equals(password)) ||
                   ("admin_gudang".equalsIgnoreCase(username) && "admin123".equals(password))) {
            this.currentUserId = 3;
            return new UserInfo(3, "admin_gudang", "Admin Gudang", "admin_gudang");
        } else if (("budi".equalsIgnoreCase(username) && "pemilik123".equals(password)) ||
                   ("pemilik".equalsIgnoreCase(username) && "pemilik123".equals(password))) {
            this.currentUserId = 1;
            return new UserInfo(1, "pemilik", "Budi Santoso", "pemilik");
        } else if ("pemasok1".equalsIgnoreCase(username) && "pemasok123".equals(password)) {
            this.currentUserId = 4;
            return new UserInfo(4, "pemasok1", "CV Tirta Makmur", "pemasok", 1);
        }

        return null;
    }

    // ==========================================
    // LOGIKA SHIFT KASIR
    // ==========================================
    public synchronized Shift bukaShift(String kasir, double modalAwal) {
        // Aturan Bisnis 9: Satu kasir hanya boleh memiliki satu shift terbuka pada satu waktu
        if (shiftAktif != null && "OPEN".equalsIgnoreCase(shiftAktif.getStatus())) {
            if (shiftAktif.getKasir().equalsIgnoreCase(kasir)) {
                throw new IllegalStateException(
                    "Kasir '" + kasir + "' sudah memiliki shift yang masih TERBUKA (" +
                    shiftAktif.getIdShift() + "). Tutup shift lama terlebih dahulu!"
                );
            } else {
                throw new IllegalStateException(
                    "Masih ada shift terbuka oleh kasir '" + shiftAktif.getKasir() +
                    "'. Harap tutup shift tersebut sebelum membuka shift baru!"
                );
            }
        }

        String idShift = generateIdShift();
        Shift baru = new Shift(idShift, kasir, modalAwal);
        this.shiftAktif = baru;
        this.riwayatShift.add(baru);

        // Simpan ke DB jika ada koneksi
        simpanShiftKeDatabase(baru);

        return baru;
    }

    public synchronized void tutupShift(double uangFisikLaci) {
        if (shiftAktif == null || !"OPEN".equalsIgnoreCase(shiftAktif.getStatus())) {
            throw new IllegalStateException("Tidak ada shift aktif yang terbuka untuk ditutup!");
        }

        shiftAktif.tutupShift(uangFisikLaci);
        updateShiftKeDatabase(shiftAktif);
    }

    public Shift getShiftAktif() {
        return shiftAktif;
    }

    public List<Shift> getRiwayatShift() {
        return riwayatShift;
    }

    private void simpanShiftKeDatabase(Shift s) {
        Connection conn = Koneksi.getKoneksi();
        if (conn == null) return;

        int kasirId = this.currentUserId;
        try (PreparedStatement psUser = conn.prepareStatement(
                "SELECT id FROM pengguna WHERE nama = ? OR username = ? LIMIT 1")) {
            psUser.setString(1, s.getKasir());
            psUser.setString(2, s.getKasir());
            try (ResultSet rs = psUser.executeQuery()) {
                if (rs.next()) {
                    kasirId = rs.getInt("id");
                }
            }
        } catch (SQLException ignore) {}

        s.setKasirId(kasirId);
        String sql = "INSERT INTO shift (kasir_id, waktu_buka, modal_awal, terkunci) VALUES (?, ?, ?, 0)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, kasirId);
            ps.setTimestamp(2, new Timestamp(s.getWaktuBuka().getTime()));
            ps.setDouble(3, s.getModalAwal());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    s.setDbShiftId(keys.getInt(1));
                }
            }
        } catch (SQLException ex) {
            System.err.println("[SHIFT DB INFO] " + ex.getMessage());
        }
    }

    private void updateShiftKeDatabase(Shift s) {
        Connection conn = Koneksi.getKoneksi();
        if (conn == null || s.getDbShiftId() <= 0) return;
        String sql = "UPDATE shift SET waktu_tutup=?, uang_fisik=?, selisih=?, terkunci=1 WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, new Timestamp(s.getWaktuTutup().getTime()));
            ps.setDouble(2, s.getUangFisikLaci());
            ps.setDouble(3, s.getSelisih());
            ps.setInt(4, s.getDbShiftId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            System.err.println("[SHIFT DB INFO] " + ex.getMessage());
        }
    }

    // ==========================================
    // LOGIKA PENOMORAN TRANSAKSI OTOMATIS
    // ==========================================
    public synchronized String generateNoTransaksi() {
        // Aturan Bisnis 5: Nomor transaksi otomatis dan berurutan: TRX-yyyymmdd-nnnn
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd");
        String today = sdf.format(new Date());
        String prefix = "TRX-" + today + "-";

        if (!today.equals(tanggalCounter)) {
            tanggalCounter = today;
            counterTransaksiHariIni = 0;
            // Sinkronkan counter dari riwayat transaksi yang ada
            if (antreanKirim != null && antreanKirim.getDaftarTransaksi() != null) {
                for (Transaksi t : antreanKirim.getDaftarTransaksi()) {
                    if (t.getNoTransaksi() != null && t.getNoTransaksi().startsWith(prefix)) {
                        try {
                            String seqStr = t.getNoTransaksi().substring(prefix.length());
                            int seq = Integer.parseInt(seqStr);
                            if (seq > counterTransaksiHariIni) {
                                counterTransaksiHariIni = seq;
                            }
                        } catch (Exception ignore) {}
                    }
                }
            }
        }

        counterTransaksiHariIni++;
        return String.format("TRX-%s-%04d", today, counterTransaksiHariIni);
    }

    public synchronized String generateIdShift() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd");
        String today = sdf.format(new Date());
        counterShiftHariIni++;
        return String.format("SFT-%s-%04d", today, counterShiftHariIni);
    }

    // ==========================================
    // LOGIKA TRANSAKSI PENJUALAN
    // ==========================================
    public Transaksi buatTransaksiBaru(String kasir) {
        if (shiftAktif == null || !"OPEN".equalsIgnoreCase(shiftAktif.getStatus())) {
            throw new IllegalStateException("Kasir belum membuka shift! Silakan buka shift terlebih dahulu.");
        }
        String noTrx = generateNoTransaksi();
        Transaksi t = new Transaksi(noTrx, kasir, shiftAktif.getIdShift());
        t.setDbShiftId(shiftAktif.getDbShiftId());
        return t;
    }

    public void selesaikanTransaksi(Transaksi t, Pembayaran p) {
        if (t == null) {
            throw new IllegalArgumentException("Transaksi tidak valid!");
        }

        // Proses pembayaran dan pengurangan stok
        t.prosesPembayaran(p);

        // Catat ke shift aktif
        if (shiftAktif != null && "OPEN".equalsIgnoreCase(shiftAktif.getStatus())) {
            shiftAktif.catatTransaksi(t);
        }

        // Simpan ke antrean lokal offline
        antreanKirim.tambahAntrean(t);

        // Upayakan pengiriman ke server
        if (server.isOnline()) {
            try {
                boolean baru = server.kirimTransaksi(t);
                t.setStatusKirim("TERKIRIM");
                System.out.println("[TRANSAKSI SELESAI] " + t.getNoTransaksi() + " langsung terkirim ke server (Baru: " + baru + ")");
            } catch (Exception ex) {
                t.setStatusKirim("PENDING");
                System.err.println("[TRANSAKSI SELESAI] Jaringan terputus, disimpan ke antrean offline: " + ex.getMessage());
            }
        } else {
            t.setStatusKirim("PENDING");
            System.out.println("[TRANSAKSI SELESAI] Server offline, " + t.getNoTransaksi() + " tersimpan di antrean offline.");
        }
    }

    // ==========================================
    // PENGELOLAAN BARANG
    // ==========================================
    public Barang getBarang(String kode) {
        return catalogBarang.get(kode.toUpperCase());
    }

    public List<Barang> getSemuaBarang() {
        return new ArrayList<>(catalogBarang.values());
    }

    public List<Barang> cariBarang(String keyword) {
        List<Barang> hasil = new ArrayList<>();
        if (keyword == null || keyword.trim().isEmpty()) {
            return getSemuaBarang();
        }
        String kw = keyword.toLowerCase().trim();
        for (Barang b : catalogBarang.values()) {
            if (b.getKodeBarang().toLowerCase().contains(kw) ||
                b.getNamaBarang().toLowerCase().contains(kw) ||
                b.getKategori().toLowerCase().contains(kw)) {
                hasil.add(b);
            }
        }
        return hasil;
    }

    public List<Barang> getBarangStokMenipis() {
        List<Barang> list = new ArrayList<>();
        for (Barang b : catalogBarang.values()) {
            if (b.isDibawahStokMin()) {
                list.add(b);
            }
        }
        return list;
    }

    public void simpanBarang(Barang b) {
        // Simpan ke memori
        catalogBarang.put(b.getKodeBarang().toUpperCase(), b);

        // Simpan ke database jika online (tabel barang di sinar_mart)
        Connection conn = Koneksi.getKoneksi();
        if (conn != null) {
            String sql = "INSERT INTO barang (kode, nama, kategori, satuan, harga_beli, harga_jual, stok, stok_minimum, aktif) " +
                         "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                         "ON DUPLICATE KEY UPDATE nama=VALUES(nama), kategori=VALUES(kategori), " +
                         "satuan=VALUES(satuan), harga_beli=VALUES(harga_beli), harga_jual=VALUES(harga_jual), " +
                         "stok=VALUES(stok), stok_minimum=VALUES(stok_minimum), aktif=VALUES(aktif)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, b.getKodeBarang());
                ps.setString(2, b.getNamaBarang());
                ps.setString(3, b.getKategori());
                ps.setString(4, b.getSatuan());
                ps.setDouble(5, b.getHargaBeli());
                ps.setDouble(6, b.getHargaJual());
                ps.setInt(7, b.getStok());
                ps.setInt(8, b.getStokMin());
                ps.setBoolean(9, b.isAktif());
                ps.executeUpdate();
            } catch (SQLException ex) {
                System.err.println("[SERVICE] Gagal menyimpan barang ke DB: " + ex.getMessage());
            }
        }
    }

    public LayananServer getServer() { return server; }
    public AntreanKirim getAntreanKirim() { return antreanKirim; }

    // ==========================================
    // P2: PEMASOK, PURCHASE ORDER & PENERIMAAN
    // ==========================================
    private void inisialisasiDataAwalOperasional() {
        String[][] pData = {
            {"1", "CV Tirta Makmur", "0812-0000-0001"},
            {"2", "PT Sumber Pangan Jaya", "0812-0000-0002"},
            {"3", "UD Sembako Sejahtera", "0812-0000-0003"},
            {"4", "PT Minuman Segar Nusantara", "0812-0000-0004"},
            {"5", "CV Snack Mandiri", "0812-0000-0005"},
            {"6", "PT Indo Grosir Distribusi", "0812-0000-0006"},
            {"7", "CV Berkah Tani", "0812-0000-0007"},
            {"8", "PT Surya Kebersihan", "0812-0000-0008"},
            {"9", "UD Cahaya Abadi", "0812-0000-0009"},
            {"10", "CV Mitra Niaga", "0812-0000-0010"},
            {"11", "PT Prima Rasa Food", "0812-0000-0011"},
            {"12", "CV Harapan Baru", "0812-0000-0012"}
        };
        for (String[] row : pData) {
            daftarPemasok.add(new Pemasok(Integer.parseInt(row[0]), row[1], row[2]));
        }

        // Contoh data Bukti Kasus 3 & 4 agar langsung terlihat saat demo
        daftarPO.add(new PurchaseOrder(
            1, "PO-20261205-0001", 1, "CV Tirta Makmur", "B004", "Air Mineral 600 ml",
            24, new Date(), "Menunggu Penerimaan", "Admin Gudang", "Order rutin air mineral"
        ));
    }

    private void muatPemasokDariDatabase() {
        Connection conn = Koneksi.getKoneksi();
        if (conn == null) return;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, nama, kontak FROM pemasok ORDER BY id")) {
            List<Pemasok> dbList = new ArrayList<>();
            while (rs.next()) {
                dbList.add(new Pemasok(rs.getInt("id"), rs.getString("nama"), rs.getString("kontak")));
            }
            if (!dbList.isEmpty()) {
                daftarPemasok.clear();
                daftarPemasok.addAll(dbList);
            }
        } catch (SQLException ignore) {}
    }

    private void muatShiftDariDatabase() {
        Connection conn = Koneksi.getKoneksi();
        if (conn == null) return;
        String sql = "SELECT s.id, s.kasir_id, COALESCE(p.nama, 'Kasir') AS nama_kasir, " +
                     "s.waktu_buka, s.waktu_tutup, s.modal_awal, s.uang_fisik, s.selisih, s.terkunci " +
                     "FROM shift s LEFT JOIN pengguna p ON p.id = s.kasir_id ORDER BY s.waktu_buka DESC";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                int sid = rs.getInt("id");
                String idStr = "SFT-DB-" + String.format("%04d", sid);
                Shift sh = new Shift(idStr, rs.getString("nama_kasir"), rs.getDouble("modal_awal"));
                sh.setDbShiftId(sid);
                sh.setKasirId(rs.getInt("kasir_id"));
                sh.setWaktuBuka(rs.getTimestamp("waktu_buka"));
                if (rs.getTimestamp("waktu_tutup") != null) {
                    sh.setWaktuTutup(rs.getTimestamp("waktu_tutup"));
                }
                if (rs.getBoolean("terkunci")) {
                    sh.setUangFisikLaci(rs.getDouble("uang_fisik"));
                    sh.setSelisih(rs.getDouble("selisih"));
                    sh.setStatus("CLOSED");
                }
                riwayatShift.add(sh);
            }
        } catch (SQLException ignore) {}
    }

    public List<Pemasok> getSemuaPemasok() {
        return new ArrayList<>(daftarPemasok);
    }

    public synchronized PurchaseOrder buatPurchaseOrder(Pemasok pemasok, Barang barang, int jumlahOrder, String dibuatOleh, String catatan) {
        if (pemasok == null || barang == null) {
            throw new IllegalArgumentException("Pemasok dan barang wajib dipilih!");
        }
        if (jumlahOrder <= 0) {
            throw new IllegalArgumentException("Jumlah order harus lebih dari 0!");
        }
        counterPoHariIni++;
        String today = new SimpleDateFormat("yyyyMMdd").format(new Date());
        String noPo = String.format("PO-%s-%04d", today, counterPoHariIni);
        int newId = daftarPO.size() + 1;
        PurchaseOrder po = new PurchaseOrder(
            newId, noPo, pemasok.getId(), pemasok.getNama(),
            barang.getKodeBarang(), barang.getNamaBarang(),
            jumlahOrder, new Date(), "Menunggu Penerimaan", dibuatOleh, catatan
        );
        daftarPO.add(po);

        Connection conn = Koneksi.getKoneksi();
        if (conn != null) {
            String sql = "INSERT INTO purchase_order (no_po, pemasok_id, kode_barang, jumlah_order, tanggal, status, dibuat_oleh, catatan) " +
                         "VALUES (?, ?, ?, ?, CURDATE(), 'menunggu_penerimaan', ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, noPo);
                ps.setInt(2, pemasok.getId());
                ps.setString(3, barang.getKodeBarang());
                ps.setInt(4, jumlahOrder);
                ps.setInt(5, this.currentUserId);
                ps.setString(6, catatan);
                ps.executeUpdate();
            } catch (SQLException ignore) {}
        }
        return po;
    }

    public List<PurchaseOrder> getSemuaPO() {
        return new ArrayList<>(daftarPO);
    }

    public List<PurchaseOrder> getPOPemasok(int pemasokId) {
        List<PurchaseOrder> list = new ArrayList<>();
        for (PurchaseOrder po : daftarPO) {
            if (pemasokId <= 0 || po.getPemasokId() == pemasokId) {
                list.add(po);
            }
        }
        return list;
    }

    public void tandaiPODikirim(String noPo) {
        for (PurchaseOrder po : daftarPO) {
            if (po.getNoPo().equals(noPo)) {
                po.setStatus("Dikirim");
                break;
            }
        }
    }

    public synchronized PenerimaanBarang catatPenerimaan(
            String noFaktur, String noPo, Pemasok pemasok, Barang barang,
            int jumlahFaktur, int jumlahBaik, int jumlahRusak, String catatan,
            String statusBayar, Date jatuhTempo, String dibuatOleh) {
        if (noFaktur == null || noFaktur.trim().isEmpty()) {
            throw new IllegalArgumentException("Nomor faktur wajib diisi!");
        }
        if (pemasok == null || barang == null) {
            throw new IllegalArgumentException("Pemasok dan barang wajib dipilih!");
        }
        if (jumlahBaik < 0 || jumlahRusak < 0 || (jumlahBaik + jumlahRusak) != jumlahFaktur) {
            throw new IllegalArgumentException("Jumlah Baik + Jumlah Cacat/Rusak harus sama dengan Jumlah Faktur (" + jumlahFaktur + ")!");
        }
        if ("utang".equalsIgnoreCase(statusBayar) && jatuhTempo == null) {
            throw new IllegalArgumentException("Tanggal jatuh tempo wajib diisi untuk pembayaran Utang Dagang!");
        }

        // Bukti Kasus 3: Stok BELUM diperbarui jika menunggu verifikasi pemilik
        int newId = daftarPenerimaan.size() + 1;
        PenerimaanBarang pb = new PenerimaanBarang(
            newId, noFaktur.trim(), noPo, pemasok.getId(), pemasok.getNama(),
            barang.getKodeBarang(), barang.getNamaBarang(), new Date(),
            jumlahFaktur, jumlahBaik, jumlahRusak, catatan,
            "menunggu", statusBayar.toLowerCase(), jatuhTempo, dibuatOleh, null
        );
        daftarPenerimaan.add(pb);

        if (noPo != null && !noPo.trim().isEmpty()) {
            for (PurchaseOrder po : daftarPO) {
                if (po.getNoPo().equals(noPo)) {
                    po.setStatus("Diterima (Menunggu Verifikasi)");
                    break;
                }
            }
        }
        return pb;
    }

    public List<PenerimaanBarang> getSemuaPenerimaan() {
        return new ArrayList<>(daftarPenerimaan);
    }

    public List<PenerimaanBarang> getPenerimaanPemasok(int pemasokId) {
        List<PenerimaanBarang> list = new ArrayList<>();
        for (PenerimaanBarang pb : daftarPenerimaan) {
            if (pemasokId <= 0 || pb.getPemasokId() == pemasokId) {
                list.add(pb);
            }
        }
        return list;
    }

    public synchronized void verifikasiPenerimaan(int penerimaanId, boolean setuju, String namaPemilik) {
        PenerimaanBarang target = null;
        for (PenerimaanBarang pb : daftarPenerimaan) {
            if (pb.getId() == penerimaanId) {
                target = pb;
                break;
            }
        }
        if (target == null) {
            throw new IllegalArgumentException("Data penerimaan tidak ditemukan!");
        }
        if (!"menunggu".equalsIgnoreCase(target.getStatusVerifikasi())) {
            throw new IllegalStateException("Penerimaan ini sudah diverifikasi sebelumnya!");
        }

        target.setDiverifikasiOleh(namaPemilik);
        if (setuju) {
            target.setStatusVerifikasi("disetujui");
            // Tambahkan hanya jumlahBaik ke stok jual; jumlahRusak tetap tercatat untuk klaim retur ke pemasok
            Barang b = getBarang(target.getKodeBarang());
            if (b != null && target.getJumlahBaik() > 0) {
                b.tambahStok(target.getJumlahBaik());
                simpanBarang(b);
            }
            if (target.getNoPo() != null) {
                for (PurchaseOrder po : daftarPO) {
                    if (po.getNoPo().equals(target.getNoPo())) {
                        po.setStatus("Selesai");
                        break;
                    }
                }
            }
        } else {
            target.setStatusVerifikasi("ditolak");
        }
    }

    // ==========================================
    // P5: RETUR BARANG PELANGGAN
    // ==========================================
    public synchronized ReturBarang ajukanRetur(
            String noTransaksi, String kodeBarang, int jumlah,
            String alasan, String tindakan, boolean layakJual) {
        if (noTransaksi == null || noTransaksi.trim().isEmpty()) {
            throw new IllegalArgumentException("Nomor transaksi / struk wajib diisi (Aturan 7)!");
        }
        Transaksi trx = null;
        for (Transaksi t : antreanKirim.getDaftarTransaksi()) {
            if (t.getNoTransaksi().equalsIgnoreCase(noTransaksi.trim())) {
                trx = t;
                break;
            }
        }
        if (trx == null) {
            throw new IllegalArgumentException("Nomor transaksi '" + noTransaksi + "' tidak ditemukan! Retur wajib menyertakan struk sah (Aturan 7).");
        }

        // Aturan Bisnis 7: Retur maksimal 2 hari setelah pembelian
        long diffMs = new Date().getTime() - trx.getTanggal().getTime();
        long diffDays = diffMs / (1000L * 60 * 60 * 24);
        if (diffDays > 2) {
            throw new IllegalArgumentException("Retur DITOLAK: Pembelian sudah lewat batas waktu maksimal 2 hari (" + diffDays + " hari yang lalu)!");
        }

        DetailTransaksi detailItem = null;
        for (DetailTransaksi d : trx.getItems()) {
            if (d.getBarang().getKodeBarang().equalsIgnoreCase(kodeBarang)) {
                detailItem = d;
                break;
            }
        }
        if (detailItem == null) {
            throw new IllegalArgumentException("Barang '" + kodeBarang + "' tidak ada pada transaksi " + noTransaksi + "!");
        }
        if (jumlah <= 0 || jumlah > detailItem.getJumlah()) {
            throw new IllegalArgumentException("Jumlah retur harus 1 s/d " + detailItem.getJumlah() + " (sesuai struk)!");
        }

        counterReturHariIni++;
        String today = new SimpleDateFormat("yyyyMMdd").format(new Date());
        String noRetur = String.format("RTR-%s-%04d", today, counterReturHariIni);
        double nilai = detailItem.getHargaSatuan() * jumlah;
        ReturBarang rb = new ReturBarang(
            daftarRetur.size() + 1, noRetur, trx.getNoTransaksi(),
            detailItem.getBarang().getKodeBarang(), detailItem.getBarang().getNamaBarang(),
            jumlah, nilai, alasan, tindakan, layakJual, "menunggu", new Date(), null
        );
        daftarRetur.add(rb);
        return rb;
    }

    public List<ReturBarang> getSemuaRetur() {
        return new ArrayList<>(daftarRetur);
    }

    public synchronized void prosesReturPemilik(int returId, boolean setuju, String namaPemilik) {
        ReturBarang target = null;
        for (ReturBarang rb : daftarRetur) {
            if (rb.getId() == returId) {
                target = rb;
                break;
            }
        }
        if (target == null) {
            throw new IllegalArgumentException("Data retur tidak ditemukan!");
        }
        if (!"menunggu".equalsIgnoreCase(target.getStatus())) {
            throw new IllegalStateException("Retur ini sudah diproses sebelumnya!");
        }
        target.setDisetujuiOleh(namaPemilik);
        if (setuju) {
            target.setStatus("disetujui");
            // Bukti Kasus 4: hanya barang layak jual yang masuk kembali ke stok jual; barang rusak dicatat sebagai kerugian
            if (target.isLayakJual()) {
                Barang b = getBarang(target.getKodeBarang());
                if (b != null) {
                    b.tambahStok(target.getJumlah());
                    simpanBarang(b);
                }
            }
        } else {
            target.setStatus("ditolak");
        }
    }

    // ==========================================
    // P6: FILTER LAPORAN & REKAP SHIFT PERIODE
    // ==========================================
    public boolean cocokPeriode(Date tanggal, String periode) {
        if (tanggal == null || periode == null || "Semua".equalsIgnoreCase(periode)) {
            return true;
        }
        Calendar now = Calendar.getInstance();
        Calendar target = Calendar.getInstance();
        target.setTime(tanggal);

        if ("Hari Ini".equalsIgnoreCase(periode) || "Harian".equalsIgnoreCase(periode)) {
            return now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
                && now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR);
        } else if ("Minggu Ini".equalsIgnoreCase(periode) || "Mingguan".equalsIgnoreCase(periode)) {
            return now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
                && now.get(Calendar.WEEK_OF_YEAR) == target.get(Calendar.WEEK_OF_YEAR);
        } else if ("Bulan Ini".equalsIgnoreCase(periode) || "Bulanan".equalsIgnoreCase(periode)) {
            return now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
                && now.get(Calendar.MONTH) == target.get(Calendar.MONTH);
        }
        return true;
    }

    public List<Transaksi> getTransaksiByPeriode(String periode) {
        List<Transaksi> hasil = new ArrayList<>();
        for (Transaksi t : antreanKirim.getDaftarTransaksi()) {
            if (cocokPeriode(t.getTanggal(), periode)) {
                hasil.add(t);
            }
        }
        return hasil;
    }

    public List<Shift> getShiftByPeriode(String periode) {
        List<Shift> hasil = new ArrayList<>();
        for (Shift s : riwayatShift) {
            if (cocokPeriode(s.getWaktuBuka(), periode)) {
                hasil.add(s);
            }
        }
        return hasil;
    }

    public synchronized void tandaiTransaksiDuplikat(String noTransaksi, String alasan) {
        if (noTransaksi == null || noTransaksi.trim().isEmpty()) {
            throw new IllegalArgumentException("Pilih transaksi terlebih dahulu!");
        }
        if (alasan == null || alasan.trim().isEmpty()) {
            throw new IllegalArgumentException("Alasan penandaan duplikat wajib diisi!");
        }

        Transaksi target = null;
        for (Transaksi t : antreanKirim.getDaftarTransaksi()) {
            if (noTransaksi.equalsIgnoreCase(t.getNoTransaksi())) {
                target = t;
                break;
            }
        }
        if (target == null) {
            throw new IllegalArgumentException("Transaksi " + noTransaksi + " tidak ditemukan.");
        }
        if ("diduga_duplikat".equalsIgnoreCase(target.getStatus())) {
            throw new IllegalStateException("Transaksi " + noTransaksi + " sudah berstatus diduga_duplikat.");
        }

        target.setStatus("diduga_duplikat");

        Connection conn = Koneksi.getKoneksi();
        if (conn != null) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE transaksi SET status = 'diduga_duplikat' WHERE no_transaksi = ?")) {
                ps.setString(1, noTransaksi);
                ps.executeUpdate();
            } catch (SQLException ex) {
                System.err.println("[DUPLIKAT DB INFO] " + ex.getMessage());
            }

            try (PreparedStatement psAudit = conn.prepareStatement(
                    "INSERT INTO jejak_perubahan (waktu, pengguna_id, tabel, aksi, nilai_lama, nilai_baru, alasan) VALUES (NOW(), ?, 'transaksi', 'TANDAI_DUPLIKAT', 'lunas', 'diduga_duplikat', ?)")) {
                psAudit.setInt(1, currentUserId > 0 ? currentUserId : 1);
                psAudit.setString(2, "Transaksi " + noTransaksi + ": " + alasan.trim());
                psAudit.executeUpdate();
            } catch (SQLException ex) {
                System.err.println("[AUDIT DB INFO] " + ex.getMessage());
            }
        }
    }
}
