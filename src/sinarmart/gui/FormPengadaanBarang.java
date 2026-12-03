package sinarmart.gui;

import sinarmart.model.*;
import sinarmart.service.KasirService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * Form Pengadaan Barang (PO), Penerimaan Barang & Verifikasi Pemilik
 */
public class FormPengadaanBarang extends JFrame {
    private final String namaPengguna;
    private final boolean dariPemilik;
    private final KasirService service = KasirService.getInstance();

    private JTable tblStokMenipis, tblPO, tblPenerimaan;
    private DefaultTableModel modelMenipis, modelPO, modelPenerimaan;
    private JComboBox<Pemasok> cbPemasokPO, cbPemasokTerima;
    private JComboBox<Barang> cbBarangPO, cbBarangTerima;
    private JComboBox<String> cbPoRef, cbStatusBayar;
    private JSpinner spQtyPO, spJmlFaktur, spJmlBaik, spJmlRusak;
    private JTextField txtCatatanPO, txtNoFaktur, txtCatatanTerima, txtJatuhTempo;
    private JButton btnSetujuiTerima, btnTolakTerima;

    public FormPengadaanBarang(String namaPengguna, boolean dariPemilik) {
        this.namaPengguna = (namaPengguna != null && !namaPengguna.isEmpty()) ? namaPengguna : "Admin Gudang";
        this.dariPemilik = dariPemilik;
        initUI();
        muatSemuaData();
        setLocationRelativeTo(null);
    }

    private void initUI() {
        setTitle("Toko Sinar Mart - Pengadaan (PO) & Penerimaan Barang");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 640);
        setLayout(new BorderLayout(10, 10));

        // Header
        JPanel top = new JPanel(new BorderLayout(10, 10));
        top.setBorder(BorderFactory.createEmptyBorder(10, 15, 5, 15));
        JLabel lblJudul = new JLabel("PENGADAAN PO & PENERIMAAN BARANG MASUK");
        lblJudul.setFont(new Font("Segoe UI", Font.BOLD, 18));
        top.add(lblJudul, BorderLayout.WEST);

        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topRight.add(new JLabel("User: " + namaPengguna + (dariPemilik ? " (Pemilik)" : " (Admin Gudang)")));
        JButton btnKembaliBarang = new JButton("Kelola Barang");
        btnKembaliBarang.addActionListener(e -> {
            new FormKelolaBarang(namaPengguna, dariPemilik).setVisible(true);
            dispose();
        });
        topRight.add(btnKembaliBarang);
        if (dariPemilik) {
            JButton btnBeranda = new JButton("Beranda Pemilik");
            btnBeranda.addActionListener(e -> {
                new FormLaporanPemilik(namaPengguna).setVisible(true);
                dispose();
            });
            topRight.add(btnBeranda);
        }
        JButton btnLogout = new JButton("Logout");
        btnLogout.addActionListener(e -> {
            new FormLogin().setVisible(true);
            dispose();
        });
        topRight.add(btnLogout);
        top.add(topRight, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("1. Buat Purchase Order (PO) & Restock", buildTabPO());
        tabs.addTab("2. Penerimaan Barang & Verifikasi", buildTabPenerimaan());
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildTabPO() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Form PO + Stok Menipis
        JPanel topSplit = new JPanel(new GridLayout(1, 2, 10, 10));

        JPanel formPO = new JPanel(new GridBagLayout());
        formPO.setBorder(BorderFactory.createTitledBorder("Terbitkan Purchase Order (12 Pemasok Tetap)"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.fill = GridBagConstraints.HORIZONTAL;

        cbPemasokPO = new JComboBox<>();
        cbBarangPO = new JComboBox<>();
        spQtyPO = new JSpinner(new SpinnerNumberModel(24, 1, 10000, 1));
        txtCatatanPO = new JTextField();

        g.gridx = 0; g.gridy = 0; formPO.add(new JLabel("Pemasok:"), g);
        g.gridx = 1; g.weightx = 1; formPO.add(cbPemasokPO, g);
        g.gridx = 0; g.gridy = 1; g.weightx = 0; formPO.add(new JLabel("Barang:"), g);
        g.gridx = 1; g.weightx = 1; formPO.add(cbBarangPO, g);
        g.gridx = 0; g.gridy = 2; g.weightx = 0; formPO.add(new JLabel("Qty Order:"), g);
        g.gridx = 1; g.weightx = 1; formPO.add(spQtyPO, g);
        g.gridx = 0; g.gridy = 3; g.weightx = 0; formPO.add(new JLabel("Catatan PO:"), g);
        g.gridx = 1; g.weightx = 1; formPO.add(txtCatatanPO, g);

        JButton btnBuatPO = new JButton("Terbitkan PO");
        btnBuatPO.setBackground(new Color(0, 102, 153));
        btnBuatPO.setForeground(Color.WHITE);
        btnBuatPO.addActionListener(e -> aksiBuatPO());
        g.gridx = 1; g.gridy = 4; formPO.add(btnBuatPO, g);
        topSplit.add(formPO);

        modelMenipis = new DefaultTableModel(new String[]{"Kode", "Nama Barang", "Stok", "Stok Min"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tblStokMenipis = new JTable(modelMenipis);
        JScrollPane spMenipis = new JScrollPane(tblStokMenipis);
        spMenipis.setBorder(BorderFactory.createTitledBorder("Peringatan Barang di Bawah Stok Minimum"));
        topSplit.add(spMenipis);

        panel.add(topSplit, BorderLayout.NORTH);

        modelPO = new DefaultTableModel(new String[]{"No PO", "Tanggal", "Pemasok", "Kode", "Barang", "Qty", "Status", "Catatan"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tblPO = new JTable(modelPO);
        JScrollPane spPO = new JScrollPane(tblPO);
        spPO.setBorder(BorderFactory.createTitledBorder("Log Purchase Order (PO)"));
        panel.add(spPO, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildTabPenerimaan() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new GridLayout(5, 4, 8, 6));
        form.setBorder(BorderFactory.createTitledBorder("Catat Barang Masuk (Faktur, Kondisi Baik/Cacat, Pembayaran)"));

        txtNoFaktur = new JTextField("FKT-" + new SimpleDateFormat("yyyyMMdd-HHmm").format(new Date()));
        cbPoRef = new JComboBox<>();
        cbPemasokTerima = new JComboBox<>();
        cbBarangTerima = new JComboBox<>();
        spJmlFaktur = new JSpinner(new SpinnerNumberModel(24, 1, 10000, 1));
        spJmlBaik = new JSpinner(new SpinnerNumberModel(22, 0, 10000, 1));
        spJmlRusak = new JSpinner(new SpinnerNumberModel(2, 0, 10000, 1));
        txtCatatanTerima = new JTextField("Contoh: 1 minyak cacat / 2 botol penyok");
        cbStatusBayar = new JComboBox<>(new String[]{"tunai", "utang"});

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 30);
        txtJatuhTempo = new JTextField(new SimpleDateFormat("yyyy-MM-dd").format(cal.getTime()));

        form.add(new JLabel("No. Faktur:")); form.add(txtNoFaktur);
        form.add(new JLabel("Ref. No. PO:")); form.add(cbPoRef);
        form.add(new JLabel("Pemasok:")); form.add(cbPemasokTerima);
        form.add(new JLabel("Barang:")); form.add(cbBarangTerima);
        form.add(new JLabel("Qty Faktur:")); form.add(spJmlFaktur);
        form.add(new JLabel("Qty Baik:")); form.add(spJmlBaik);
        form.add(new JLabel("Qty Cacat/Rusak:")); form.add(spJmlRusak);
        form.add(new JLabel("Catatan Kondisi:")); form.add(txtCatatanTerima);
        form.add(new JLabel("Metode Bayar:")); form.add(cbStatusBayar);
        form.add(new JLabel("Jatuh Tempo (yyyy-MM-dd):")); form.add(txtJatuhTempo);

        panel.add(form, BorderLayout.NORTH);

        modelPenerimaan = new DefaultTableModel(
            new String[]{"ID", "No Faktur", "No PO", "Pemasok", "Barang", "Faktur", "Baik", "Rusak", "Bayar", "Jatuh Tempo", "Status", "Catatan"}, 0
        ) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tblPenerimaan = new JTable(modelPenerimaan);
        panel.add(new JScrollPane(tblPenerimaan), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        JButton btnCatat = new JButton("Catat Penerimaan (Menunggu Verifikasi)");
        btnCatat.setBackground(new Color(0, 128, 64));
        btnCatat.setForeground(Color.WHITE);
        btnCatat.addActionListener(e -> aksiCatatPenerimaan());
        bottom.add(btnCatat);

        btnSetujuiTerima = new JButton("Verifikasi Pemilik: Setujui & Tambah Stok Baik");
        btnSetujuiTerima.setBackground(new Color(0, 51, 153));
        btnSetujuiTerima.setForeground(Color.WHITE);
        btnSetujuiTerima.setEnabled(dariPemilik);
        btnSetujuiTerima.addActionListener(e -> aksiVerifikasi(true));
        bottom.add(btnSetujuiTerima);

        btnTolakTerima = new JButton("Verifikasi Pemilik: Tolak");
        btnTolakTerima.setEnabled(dariPemilik);
        btnTolakTerima.addActionListener(e -> aksiVerifikasi(false));
        bottom.add(btnTolakTerima);

        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private void muatSemuaData() {
        cbPemasokPO.removeAllItems();
        cbPemasokTerima.removeAllItems();
        for (Pemasok p : service.getSemuaPemasok()) {
            cbPemasokPO.addItem(p);
            cbPemasokTerima.addItem(p);
        }

        cbBarangPO.removeAllItems();
        cbBarangTerima.removeAllItems();
        for (Barang b : service.getSemuaBarang()) {
            if (b.isAktif()) {
                cbBarangPO.addItem(b);
                cbBarangTerima.addItem(b);
            }
        }

        modelMenipis.setRowCount(0);
        for (Barang b : service.getBarangStokMenipis()) {
            modelMenipis.addRow(new Object[]{b.getKodeBarang(), b.getNamaBarang(), b.getStok(), b.getStokMin()});
        }

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        modelPO.setRowCount(0);
        cbPoRef.removeAllItems();
        cbPoRef.addItem("");
        for (PurchaseOrder po : service.getSemuaPO()) {
            modelPO.addRow(new Object[]{
                po.getNoPo(), sdf.format(po.getTanggal()), po.getNamaPemasok(),
                po.getKodeBarang(), po.getNamaBarang(), po.getJumlahOrder(),
                po.getStatus(), po.getCatatan()
            });
            cbPoRef.addItem(po.getNoPo());
        }

        modelPenerimaan.setRowCount(0);
        for (PenerimaanBarang pb : service.getSemuaPenerimaan()) {
            String jt = (pb.getJatuhTempo() != null) ? sdf.format(pb.getJatuhTempo()) : "-";
            modelPenerimaan.addRow(new Object[]{
                pb.getId(), pb.getNoFaktur(), pb.getNoPo(), pb.getNamaPemasok(),
                pb.getNamaBarang(), pb.getJumlahFaktur(), pb.getJumlahBaik(), pb.getJumlahRusak(),
                pb.getStatusBayar().toUpperCase(), jt, pb.getStatusVerifikasi().toUpperCase(), pb.getCatatan()
            });
        }
    }

    private void aksiBuatPO() {
        try {
            Pemasok p = (Pemasok) cbPemasokPO.getSelectedItem();
            Barang b = (Barang) cbBarangPO.getSelectedItem();
            int qty = (Integer) spQtyPO.getValue();
            PurchaseOrder po = service.buatPurchaseOrder(p, b, qty, namaPengguna, txtCatatanPO.getText().trim());
            JOptionPane.showMessageDialog(this, "PO berhasil diterbitkan: " + po.getNoPo(), "Sukses", JOptionPane.INFORMATION_MESSAGE);
            txtCatatanPO.setText("");
            muatSemuaData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aksiCatatPenerimaan() {
        try {
            Pemasok p = (Pemasok) cbPemasokTerima.getSelectedItem();
            Barang b = (Barang) cbBarangTerima.getSelectedItem();
            int jFaktur = (Integer) spJmlFaktur.getValue();
            int jBaik = (Integer) spJmlBaik.getValue();
            int jRusak = (Integer) spJmlRusak.getValue();
            String metode = (String) cbStatusBayar.getSelectedItem();
            Date jt = null;
            if ("utang".equalsIgnoreCase(metode)) {
                jt = new SimpleDateFormat("yyyy-MM-dd").parse(txtJatuhTempo.getText().trim());
            }
            PenerimaanBarang pb = service.catatPenerimaan(
                txtNoFaktur.getText().trim(), (String) cbPoRef.getSelectedItem(),
                p, b, jFaktur, jBaik, jRusak, txtCatatanTerima.getText().trim(),
                metode, jt, namaPengguna
            );
            JOptionPane.showMessageDialog(
                this,
                "Penerimaan " + pb.getNoFaktur() + " dicatat!\n" +
                "Baik: " + jBaik + ", Cacat/Rusak: " + jRusak + "\n" +
                "Status: MENUNGGU VERIFIKASI PEMILIK (stok belum berubah).",
                "Penerimaan Tersimpan", JOptionPane.INFORMATION_MESSAGE
            );
            muatSemuaData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Kesalahan Input", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void aksiVerifikasi(boolean setuju) {
        int row = tblPenerimaan.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris penerimaan di tabel terlebih dahulu!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int id = (Integer) modelPenerimaan.getValueAt(row, 0);
            service.verifikasiPenerimaan(id, setuju, namaPengguna);
            JOptionPane.showMessageDialog(
                this,
                setuju ? "Penerimaan disetujui! Stok barang kondisi baik telah ditambahkan & barang cacat dicatat untuk klaim pemasok."
                       : "Penerimaan ditolak.",
                "Verifikasi Selesai", JOptionPane.INFORMATION_MESSAGE
            );
            muatSemuaData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Peringatan", JOptionPane.WARNING_MESSAGE);
        }
    }
}
