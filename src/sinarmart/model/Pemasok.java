package sinarmart.model;

/**
 * Model Data Pemasok (Supplier Tetap Toko Sinar Mart)
 */
public class Pemasok {
    private int id;
    private String nama;
    private String kontak;

    public Pemasok(int id, String nama, String kontak) {
        this.id = id;
        this.nama = nama;
        this.kontak = kontak;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }

    public String getKontak() { return kontak; }
    public void setKontak(String kontak) { this.kontak = kontak; }

    @Override
    public String toString() {
        return id + " - " + nama;
    }
}
