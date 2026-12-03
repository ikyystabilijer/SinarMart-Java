package sinarmart.model;

import java.util.Date;

/**
 * Model Retur Barang Pelanggan (Aturan 6 & 7: Maksimal 2 Hari, Otorisasi Pemilik)
 */
public class ReturBarang {
    private int id;
    private String noRetur;
    private String noTransaksi;
    private String kodeBarang;
    private String namaBarang;
    private int jumlah;
    private double nilaiKerugian;
    private String alasan;
    private String tindakan; // "uang_kembali", "tukar_barang"
    private boolean layakJual;
    private String status; // "menunggu", "disetujui", "ditolak"
    private Date tanggalRetur;
    private String disetujuiOleh;

    public ReturBarang(int id, String noRetur, String noTransaksi, String kodeBarang, String namaBarang,
                       int jumlah, double nilaiKerugian, String alasan, String tindakan,
                       boolean layakJual, String status, Date tanggalRetur, String disetujuiOleh) {
        this.id = id;
        this.noRetur = noRetur;
        this.noTransaksi = noTransaksi;
        this.kodeBarang = kodeBarang;
        this.namaBarang = namaBarang;
        this.jumlah = jumlah;
        this.nilaiKerugian = nilaiKerugian;
        this.alasan = alasan;
        this.tindakan = tindakan;
        this.layakJual = layakJual;
        this.status = status;
        this.tanggalRetur = (tanggalRetur != null) ? tanggalRetur : new Date();
        this.disetujuiOleh = disetujuiOleh;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNoRetur() { return noRetur; }
    public void setNoRetur(String noRetur) { this.noRetur = noRetur; }

    public String getNoTransaksi() { return noTransaksi; }
    public void setNoTransaksi(String noTransaksi) { this.noTransaksi = noTransaksi; }

    public String getKodeBarang() { return kodeBarang; }
    public void setKodeBarang(String kodeBarang) { this.kodeBarang = kodeBarang; }

    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }

    public int getJumlah() { return jumlah; }
    public void setJumlah(int jumlah) { this.jumlah = jumlah; }

    public double getNilaiKerugian() { return nilaiKerugian; }
    public void setNilaiKerugian(double nilaiKerugian) { this.nilaiKerugian = nilaiKerugian; }

    public String getAlasan() { return alasan; }
    public void setAlasan(String alasan) { this.alasan = alasan; }

    public String getTindakan() { return tindakan; }
    public void setTindakan(String tindakan) { this.tindakan = tindakan; }

    public boolean isLayakJual() { return layakJual; }
    public void setLayakJual(boolean layakJual) { this.layakJual = layakJual; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Date getTanggalRetur() { return tanggalRetur; }
    public void setTanggalRetur(Date tanggalRetur) { this.tanggalRetur = tanggalRetur; }

    public String getDisetujuiOleh() { return disetujuiOleh; }
    public void setDisetujuiOleh(String disetujuiOleh) { this.disetujuiOleh = disetujuiOleh; }
}
