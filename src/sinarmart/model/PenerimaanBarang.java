package sinarmart.model;

import java.util.Date;

/**
 * Model Penerimaan Barang Masuk (Faktur, Kondisi Baik/Cacat, Pembayaran Tunai/Utang)
 */
public class PenerimaanBarang {
    private int id;
    private String noFaktur;
    private String noPo;
    private int pemasokId;
    private String namaPemasok;
    private String kodeBarang;
    private String namaBarang;
    private Date tanggal;
    private int jumlahFaktur;
    private int jumlahBaik;
    private int jumlahRusak;
    private String catatan;
    private String statusVerifikasi; // "menunggu", "disetujui", "ditolak"
    private String statusBayar;      // "tunai", "utang"
    private Date jatuhTempo;
    private String dibuatOleh;
    private String diverifikasiOleh;

    public PenerimaanBarang(int id, String noFaktur, String noPo, int pemasokId, String namaPemasok,
                            String kodeBarang, String namaBarang, Date tanggal,
                            int jumlahFaktur, int jumlahBaik, int jumlahRusak, String catatan,
                            String statusVerifikasi, String statusBayar, Date jatuhTempo,
                            String dibuatOleh, String diverifikasiOleh) {
        this.id = id;
        this.noFaktur = noFaktur;
        this.noPo = noPo;
        this.pemasokId = pemasokId;
        this.namaPemasok = namaPemasok;
        this.kodeBarang = kodeBarang;
        this.namaBarang = namaBarang;
        this.tanggal = (tanggal != null) ? tanggal : new Date();
        this.jumlahFaktur = jumlahFaktur;
        this.jumlahBaik = jumlahBaik;
        this.jumlahRusak = jumlahRusak;
        this.catatan = catatan;
        this.statusVerifikasi = statusVerifikasi;
        this.statusBayar = statusBayar;
        this.jatuhTempo = jatuhTempo;
        this.dibuatOleh = dibuatOleh;
        this.diverifikasiOleh = diverifikasiOleh;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNoFaktur() { return noFaktur; }
    public void setNoFaktur(String noFaktur) { this.noFaktur = noFaktur; }

    public String getNoPo() { return noPo; }
    public void setNoPo(String noPo) { this.noPo = noPo; }

    public int getPemasokId() { return pemasokId; }
    public void setPemasokId(int pemasokId) { this.pemasokId = pemasokId; }

    public String getNamaPemasok() { return namaPemasok; }
    public void setNamaPemasok(String namaPemasok) { this.namaPemasok = namaPemasok; }

    public String getKodeBarang() { return kodeBarang; }
    public void setKodeBarang(String kodeBarang) { this.kodeBarang = kodeBarang; }

    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }

    public Date getTanggal() { return tanggal; }
    public void setTanggal(Date tanggal) { this.tanggal = tanggal; }

    public int getJumlahFaktur() { return jumlahFaktur; }
    public void setJumlahFaktur(int jumlahFaktur) { this.jumlahFaktur = jumlahFaktur; }

    public int getJumlahBaik() { return jumlahBaik; }
    public void setJumlahBaik(int jumlahBaik) { this.jumlahBaik = jumlahBaik; }

    public int getJumlahRusak() { return jumlahRusak; }
    public void setJumlahRusak(int jumlahRusak) { this.jumlahRusak = jumlahRusak; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    public String getStatusVerifikasi() { return statusVerifikasi; }
    public void setStatusVerifikasi(String statusVerifikasi) { this.statusVerifikasi = statusVerifikasi; }

    public String getStatusBayar() { return statusBayar; }
    public void setStatusBayar(String statusBayar) { this.statusBayar = statusBayar; }

    public Date getJatuhTempo() { return jatuhTempo; }
    public void setJatuhTempo(Date jatuhTempo) { this.jatuhTempo = jatuhTempo; }

    public String getDibuatOleh() { return dibuatOleh; }
    public void setDibuatOleh(String dibuatOleh) { this.dibuatOleh = dibuatOleh; }

    public String getDiverifikasiOleh() { return diverifikasiOleh; }
    public void setDiverifikasiOleh(String diverifikasiOleh) { this.diverifikasiOleh = diverifikasiOleh; }
}
