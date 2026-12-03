package sinarmart.model;

import java.util.Date;

/**
 * Model Pesanan Pembelian (Purchase Order / PO) ke Pemasok
 */
public class PurchaseOrder {
    private int id;
    private String noPo;
    private int pemasokId;
    private String namaPemasok;
    private String kodeBarang;
    private String namaBarang;
    private int jumlahOrder;
    private Date tanggal;
    private String status; // "Menunggu Penerimaan", "Dikirim", "Diterima", "Selesai"
    private String dibuatOleh;
    private String catatan;

    public PurchaseOrder(int id, String noPo, int pemasokId, String namaPemasok,
                         String kodeBarang, String namaBarang, int jumlahOrder,
                         Date tanggal, String status, String dibuatOleh, String catatan) {
        this.id = id;
        this.noPo = noPo;
        this.pemasokId = pemasokId;
        this.namaPemasok = namaPemasok;
        this.kodeBarang = kodeBarang;
        this.namaBarang = namaBarang;
        this.jumlahOrder = jumlahOrder;
        this.tanggal = (tanggal != null) ? tanggal : new Date();
        this.status = status;
        this.dibuatOleh = dibuatOleh;
        this.catatan = catatan;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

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

    public int getJumlahOrder() { return jumlahOrder; }
    public void setJumlahOrder(int jumlahOrder) { this.jumlahOrder = jumlahOrder; }

    public Date getTanggal() { return tanggal; }
    public void setTanggal(Date tanggal) { this.tanggal = tanggal; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDibuatOleh() { return dibuatOleh; }
    public void setDibuatOleh(String dibuatOleh) { this.dibuatOleh = dibuatOleh; }

    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
}
