package sinarmart.gui;

import sinarmart.model.*;
import sinarmart.service.KasirService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JFrame Form Laporan Penjualan, Laba per Produk, Rekap Shift & Otorisasi Pemilik
 */
public class FormLaporanPemilik extends JFrame {

    private final String namaPemilik;
    private final KasirService service = KasirService.getInstance();

    private DefaultTableModel modelTrx;
    private JTable tblTrx;
    private DefaultTableModel modelLabaProduk;
    private DefaultTableModel modelShift;
    private DefaultTableModel modelStok;

    private JComboBox<String> cbPeriode;
    private JLabel lblOmzetVal, lblLabaVal, lblTrxCountVal, lblStokPeringatanVal, lblMetodeSummary;

    public FormLaporanPemilik(String namaPemilik) {
        this.namaPemilik = (namaPemilik != null && !namaPemilik.isEmpty()) ? namaPemilik : "Budi Santoso";
        initUI();
        muatLaporan();
        setLocationRelativeTo(null);
    }

    public FormLaporanPemilik() {
        this("Budi Santoso");
    }

    private void initUI() {
        setTitle("Toko Sinar Mart - Beranda & Laporan Pemilik");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1040, 680);
        setLayout(new BorderLayout(10, 10));

        // Header
        JPanel panelHeader = new JPanel(new BorderLayout(10, 10));
        panelHeader.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createEmptyBorder(12, 18, 0, 18),
            BorderFactory.createEtchedBorder()
        ));

        JPanel headerInner = new JPanel(new BorderLayout());
        headerInner.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel lblJudul = new JLabel("DASHBOARD LAPORAN PEMILIK TOKO SINAR MART");
        lblJudul.setFont(new Font("Segoe UI", Font.BOLD, 18));
        headerInner.add(lblJudul, BorderLayout.WEST);

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        headerRight.add(new JLabel("Periode:"));
        cbPeriode = new JComboBox<>(new String[]{"Semua", "Hari Ini", "Minggu Ini", "Bulan Ini"});
        cbPeriode.addActionListener(e -> muatLaporan());
        headerRight.add(cbPeriode);

        JLabel lblUser = new JLabel("Pemilik: " + namaPemilik);
        lblUser.setFont(new Font("Segoe UI", Font.BOLD, 12));
        headerRight.add(lblUser);
        headerInner.add(headerRight, BorderLayout.EAST);
        panelHeader.add(headerInner, BorderLayout.CENTER);
        add(panelHeader, BorderLayout.NORTH);

        // Center: Metrics + Tabs
        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));

        JPanel panelMetrics = new JPanel(new GridLayout(1, 4, 12, 10));
        lblOmzetVal = createMetricCard(panelMetrics, "Total Omzet Penjualan", new Color(0, 102, 153));
        lblLabaVal = createMetricCard(panelMetrics, "Estimasi Laba Kotor", new Color(0, 128, 64));
        lblTrxCountVal = createMetricCard(panelMetrics, "Jumlah Transaksi", new Color(80, 80, 120));
        lblStokPeringatanVal = createMetricCard(panelMetrics, "Peringatan Stok Menipis", new Color(204, 51, 0));

        JPanel metricsWrap = new JPanel(new BorderLayout(5, 5));
        metricsWrap.add(panelMetrics, BorderLayout.CENTER);
        lblMetodeSummary = new JLabel("Komposisi Bayar: Tunai Rp 0 | QRIS Rp 0 | Transfer Rp 0");
        lblMetodeSummary.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        metricsWrap.add(lblMetodeSummary, BorderLayout.SOUTH);
        centerPanel.add(metricsWrap, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();

        // Tab 1: Transaksi
        JPanel tabTrx = new JPanel(new BorderLayout(8, 8));
        modelTrx = new DefaultTableModel(new String[]{"No Transaksi", "Tanggal", "Kasir", "Metode", "Subtotal", "Diskon", "Total", "Status"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tblTrx = new JTable(modelTrx);
        tabTrx.add(new JScrollPane(tblTrx), BorderLayout.CENTER);

        JButton btnTandaiDuplikat = new JButton("Tandai Diduga Duplikat");
        btnTandaiDuplikat.setBackground(new Color(185, 28, 28));
        btnTandaiDuplikat.setForeground(Color.WHITE);
        btnTandaiDuplikat.addActionListener(e -> {
            int row = tblTrx.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Pilih transaksi pada tabel terlebih dahulu!", "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String noTrx = (String) modelTrx.getValueAt(row, 0);
            String alasan = JOptionPane.showInputDialog(this, "Masukkan alasan penandaan duplikat untuk " + noTrx + ":", "Tandai Diduga Duplikat", JOptionPane.QUESTION_MESSAGE);
            if (alasan == null) {
                return;
            }
            try {
                service.tandaiTransaksiDuplikat(noTrx, alasan);
                JOptionPane.showMessageDialog(this, "Transaksi " + noTrx + " berhasil ditandai diduga_duplikat dan dicatat di jejak perubahan.", "Sukses", JOptionPane.INFORMATION_MESSAGE);
                muatLaporan();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Gagal: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        JPanel pBtnTrx = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pBtnTrx.add(btnTandaiDuplikat);
        tabTrx.add(pBtnTrx, BorderLayout.SOUTH);
        tabs.addTab("Riwayat Penjualan", tabTrx);

        // Tab 2: Laba Kotor per Produk
        modelLabaProduk = new DefaultTableModel(
            new String[]{"Kode", "Nama Produk", "Qty Terjual", "Harga Beli", "Harga Jual", "Omzet (Rp)", "Modal (Rp)", "Laba Kotor (Rp)"}, 0
        ) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tabs.addTab("Laba Kotor per Produk", new JScrollPane(new JTable(modelLabaProduk)));

        // Tab 3: Catatan Shift Kasir (Harian/Mingguan/Bulanan)
        modelShift = new DefaultTableModel(
            new String[]{"ID Shift", "Kasir", "Waktu Buka", "Waktu Tutup", "Modal Awal", "Tunai", "Non-Tunai", "Uang Fisik", "Selisih", "Status"}, 0
        ) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tabs.addTab("Catatan Shift Kasir", new JScrollPane(new JTable(modelShift)));

        // Tab 4: Peringatan Stok Menipis
        modelStok = new DefaultTableModel(new String[]{"Kode", "Nama Barang", "Kategori", "Stok Saat Ini", "Batas Minimum"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tabs.addTab("Peringatan Stok Menipis", new JScrollPane(new JTable(modelStok)));

        centerPanel.add(tabs, BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);

        // Bottom Navigation (Pemilik mengakses semua menu)
        JPanel bottom = new JPanel(new GridLayout(2, 4, 10, 8));
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));

        JButton btnRefresh = new JButton("Perbarui Data");
        btnRefresh.addActionListener(e -> muatLaporan());

        JButton btnBukaKasir = new JButton("Buka Kasir POS");
        btnBukaKasir.addActionListener(e -> bukaKasir());

        JButton btnKelolaBarang = new JButton("Kelola Data Barang");
        btnKelolaBarang.addActionListener(e -> {
            new FormKelolaBarang(namaPemilik, true).setVisible(true);
            dispose();
        });

        JButton btnPengadaan = new JButton("Pengadaan & Verifikasi");
        btnPengadaan.addActionListener(e -> {
            new FormPengadaanBarang(namaPemilik, true).setVisible(true);
            dispose();
        });

        JButton btnRetur = new JButton("Otorisasi Retur");
        btnRetur.addActionListener(e -> new FormReturBarang(namaPemilik, true).setVisible(true));

        JButton btnRiwayat = new JButton("Riwayat & Antrean Kirim");
        btnRiwayat.addActionListener(e -> new FormRiwayatAntrean().setVisible(true));

        JButton btnPortalPemasok = new JButton("Portal Pemasok (Semua)");
        btnPortalPemasok.addActionListener(e -> {
            new FormPemasok(namaPemilik, 0, true).setVisible(true);
            dispose();
        });

        JButton btnLogout = new JButton("Logout");
        btnLogout.addActionListener(e -> {
            new FormLogin().setVisible(true);
            dispose();
        });

        bottom.add(btnRefresh);
        bottom.add(btnBukaKasir);
        bottom.add(btnKelolaBarang);
        bottom.add(btnPengadaan);
        bottom.add(btnRetur);
        bottom.add(btnRiwayat);
        bottom.add(btnPortalPemasok);
        bottom.add(btnLogout);
        add(bottom, BorderLayout.SOUTH);
    }

    private JLabel createMetricCard(JPanel parent, String title, Color color) {
        JPanel card = new JPanel(new GridLayout(2, 1, 2, 4));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createEtchedBorder(),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JLabel lblVal = new JLabel("0");
        lblVal.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblVal.setForeground(color);
        card.add(lblTitle);
        card.add(lblVal);
        parent.add(card);
        return lblVal;
    }

    public void muatLaporan() {
        String periode = (cbPeriode != null) ? (String) cbPeriode.getSelectedItem() : "Semua";
        modelTrx.setRowCount(0);
        modelLabaProduk.setRowCount(0);
        modelShift.setRowCount(0);
        modelStok.setRowCount(0);

        List<Transaksi> listTrx = service.getTransaksiByPeriode(periode);
        double totalOmzet = 0.0;
        double totalModal = 0.0;
        double sumTunai = 0.0, sumQris = 0.0, sumTransfer = 0.0;
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");

        // Agregasi Laba Kotor per Produk: [qty, omzet, modal]
        Map<String, double[]> rekapProduk = new LinkedHashMap<>();
        Map<String, Barang> mapBarang = new LinkedHashMap<>();

        int jumlahLunas = 0;
        for (Transaksi t : listTrx) {
            String metode = (t.getPembayaran() != null) ? t.getPembayaran().getMetode() : "Tunai";
            boolean isDuplikat = "diduga_duplikat".equalsIgnoreCase(t.getStatus());

            if (!isDuplikat) {
                jumlahLunas++;
                totalOmzet += t.getTotalAkhir();
                if (metode.toLowerCase().contains("qris")) sumQris += t.getTotalAkhir();
                else if (metode.toLowerCase().contains("transfer")) sumTransfer += t.getTotalAkhir();
                else sumTunai += t.getTotalAkhir();

                double rasioNeto = (t.getSubtotal() > 0) ? (t.getTotalAkhir() / t.getSubtotal()) : 1.0;
                for (DetailTransaksi d : t.getItems()) {
                    Barang b = d.getBarang();
                    Barang katalog = service.getBarang(b.getKodeBarang());
                    double hargaBeli = (b.getHargaBeli() < d.getHargaSatuan())
                        ? b.getHargaBeli()
                        : (katalog != null ? katalog.getHargaBeli() : b.getHargaBeli());
                    double subOmzet = d.getSubtotal() * rasioNeto;
                    double subModal = hargaBeli * d.getJumlah();
                    totalModal += subModal;

                    String kode = b.getKodeBarang();
                    if (!mapBarang.containsKey(kode)) {
                        mapBarang.put(kode, (katalog != null) ? katalog : b);
                    }
                    double[] agg = rekapProduk.getOrDefault(kode, new double[]{0, 0, 0});
                    agg[0] += d.getJumlah();
                    agg[1] += subOmzet;
                    agg[2] += subModal;
                    rekapProduk.put(kode, agg);
                }
            }

            modelTrx.addRow(new Object[]{
                t.getNoTransaksi(),
                sdf.format(t.getTanggal()),
                t.getKasir(),
                metode,
                String.format("%,.0f", t.getSubtotal()),
                String.format("%,.0f", t.getNominalDiskon()),
                String.format("%,.0f", t.getTotalAkhir()),
                t.getStatus()
            });
        }

        for (Map.Entry<String, double[]> entry : rekapProduk.entrySet()) {
            Barang b = mapBarang.get(entry.getKey());
            double[] agg = entry.getValue();
            double laba = agg[1] - agg[2];
            modelLabaProduk.addRow(new Object[]{
                b.getKodeBarang(),
                b.getNamaBarang(),
                (int) agg[0],
                String.format("%,.0f", b.getHargaBeli()),
                String.format("%,.0f", b.getHargaJual()),
                String.format("%,.0f", agg[1]),
                String.format("%,.0f", agg[2]),
                String.format("%,.0f", laba)
            });
        }

        double estimasiLabaKotor = totalOmzet - totalModal;
        lblOmzetVal.setText("Rp " + String.format("%,.0f", totalOmzet));
        lblLabaVal.setText("Rp " + String.format("%,.0f", estimasiLabaKotor));
        lblTrxCountVal.setText(jumlahLunas + " Transaksi");
        lblMetodeSummary.setText(String.format(
            "Komposisi Bayar (%s): Tunai Rp %,.0f  |  QRIS Rp %,.0f  |  Transfer Bank Rp %,.0f",
            periode, sumTunai, sumQris, sumTransfer
        ));

        // Catatan Shift Kasir sesuai periode
        for (Shift s : service.getShiftByPeriode(periode)) {
            modelShift.addRow(new Object[]{
                s.getIdShift(),
                s.getKasir(),
                sdf.format(s.getWaktuBuka()),
                (s.getWaktuTutup() != null) ? sdf.format(s.getWaktuTutup()) : "-",
                String.format("%,.0f", s.getModalAwal()),
                String.format("%,.0f", s.getTotalTunai()),
                String.format("%,.0f", s.getTotalNonTunai()),
                String.format("%,.0f", s.getUangFisikLaci()),
                String.format("%,.0f", s.getSelisih()),
                s.getStatus()
            });
        }

        // Muat barang stok menipis
        List<Barang> listMenipis = service.getBarangStokMenipis();
        lblStokPeringatanVal.setText(listMenipis.size() + " Produk");
        for (Barang b : listMenipis) {
            modelStok.addRow(new Object[]{
                b.getKodeBarang(), b.getNamaBarang(), b.getKategori(), b.getStok(), b.getStokMin()
            });
        }
    }

    private void bukaKasir() {
        if (service.getShiftAktif() != null && "OPEN".equalsIgnoreCase(service.getShiftAktif().getStatus())) {
            new FormTransaksiKasir(namaPemilik).setVisible(true);
            dispose();
        } else {
            JOptionPane.showMessageDialog(
                this,
                "Kasir belum membuka shift! Silakan buka shift terlebih dahulu.",
                "Shift Belum Dibuka",
                JOptionPane.WARNING_MESSAGE
            );
            new FormBukaShift(namaPemilik, true).setVisible(true);
            dispose();
        }
    }

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> new FormLaporanPemilik().setVisible(true));
    }
}
