package sinarmart.gui;

import sinarmart.model.Barang;
import sinarmart.model.Pemasok;
import sinarmart.model.PenerimaanBarang;
import sinarmart.model.PurchaseOrder;
import sinarmart.service.KasirService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * Form Khusus Role Pemasok (Supplier)
 * Melihat PO masuk, mengirim barang, melihat catatan barang cacat/rusak, dan status pembayaran (Tunai/Utang).
 */
public class FormPemasok extends JFrame {
    private final String namaPemasok;
    private final int pemasokId;
    private final boolean dariPemilik;
    private final KasirService service = KasirService.getInstance();

    private JTable tblPO, tblPenerimaan;
    private DefaultTableModel modelPO, modelPenerimaan;

    public FormPemasok(String namaPemasok, int pemasokId) {
        this(namaPemasok, pemasokId, false);
    }

    public FormPemasok(String namaPemasok, int pemasokId, boolean dariPemilik) {
        this.namaPemasok = (namaPemasok != null && !namaPemasok.isEmpty()) ? namaPemasok : "CV Tirta Makmur";
        this.pemasokId = pemasokId;
        this.dariPemilik = dariPemilik;
        initUI();
        muatData();
        setLocationRelativeTo(null);
    }

    private void initUI() {
        setTitle("Toko Sinar Mart - Portal Pemasok (" + namaPemasok + ")");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(940, 580);
        setLayout(new BorderLayout(10, 10));

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(12, 15, 6, 15));
        JLabel lblJudul = new JLabel("PORTAL PEMASOK: " + namaPemasok.toUpperCase());
        lblJudul.setFont(new Font("Segoe UI", Font.BOLD, 18));
        top.add(lblJudul, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.addActionListener(e -> muatData());
        right.add(btnRefresh);
        if (dariPemilik) {
            JButton btnKembali = new JButton("Kembali ke Beranda");
            btnKembali.addActionListener(e -> {
                new FormLaporanPemilik(namaPemasok).setVisible(true);
                dispose();
            });
            right.add(btnKembali);
        }
        JButton btnLogout = new JButton("Logout");
        btnLogout.addActionListener(e -> {
            new FormLogin().setVisible(true);
            dispose();
        });
        right.add(btnLogout);
        top.add(right, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();

        // Tab 1: Daftar PO Masuk
        JPanel tabPO = new JPanel(new BorderLayout(8, 8));
        tabPO.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        modelPO = new DefaultTableModel(new String[]{"No PO", "Tanggal", "Kode", "Barang", "Qty Order", "Status", "Catatan"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tblPO = new JTable(modelPO);
        tabPO.add(new JScrollPane(tblPO), BorderLayout.CENTER);

        JButton btnKirim = new JButton("Kirim Barang Sesuai PO Terpilih");
        btnKirim.setBackground(new Color(0, 102, 153));
        btnKirim.setForeground(Color.WHITE);
        btnKirim.addActionListener(e -> {
            int row = tblPO.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Pilih PO yang akan dikirim terlebih dahulu!", "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String noPo = (String) modelPO.getValueAt(row, 0);
            service.tandaiPODikirim(noPo);
            JOptionPane.showMessageDialog(this, "Status PO " + noPo + " diperbarui menjadi DIKIRIM.", "Sukses", JOptionPane.INFORMATION_MESSAGE);
            muatData();
        });
        JButton btnTerimaPO = new JButton("Terima Barang dari PO Terpilih");
        btnTerimaPO.setBackground(new Color(15, 118, 110));
        btnTerimaPO.setForeground(Color.WHITE);
        btnTerimaPO.addActionListener(e -> {
            int row = tblPO.getSelectedRow();
            String noPo = (row >= 0) ? (String) modelPO.getValueAt(row, 0) : null;
            String kodeBrg = (row >= 0) ? (String) modelPO.getValueAt(row, 2) : null;
            int qty = (row >= 0) ? Integer.parseInt(modelPO.getValueAt(row, 4).toString()) : 24;
            bukaDialogPenerimaan(noPo, kodeBrg, qty);
        });

        JPanel pBtnPO = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pBtnPO.add(btnKirim);
        pBtnPO.add(btnTerimaPO);
        tabPO.add(pBtnPO, BorderLayout.SOUTH);
        tabs.addTab("Daftar Purchase Order (PO)", tabPO);

        // Tab 2: Catatan Penerimaan, Barang Cacat & Pembayaran (Tunai/Utang)
        JPanel tabTerima = new JPanel(new BorderLayout(8, 8));
        tabTerima.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        modelPenerimaan = new DefaultTableModel(
            new String[]{"No Faktur", "No PO", "Barang", "Qty Faktur", "Qty Baik", "Qty Cacat/Rusak", "Catatan Barang Cacat", "Pembayaran", "Jatuh Tempo", "Verifikasi Pemilik"}, 0
        ) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tblPenerimaan = new JTable(modelPenerimaan);
        tabTerima.add(new JScrollPane(tblPenerimaan), BorderLayout.CENTER);

        JButton btnCatatTerima = new JButton("Catat Penerimaan Barang Baru");
        btnCatatTerima.setBackground(new Color(15, 118, 110));
        btnCatatTerima.setForeground(Color.WHITE);
        btnCatatTerima.addActionListener(e -> bukaDialogPenerimaan(null, null, 24));
        JPanel pBtnTerima = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pBtnTerima.add(btnCatatTerima);
        tabTerima.add(pBtnTerima, BorderLayout.SOUTH);

        tabs.addTab("Catatan Penerimaan, Barang Cacat & Pembayaran", tabTerima);

        add(tabs, BorderLayout.CENTER);
    }

    private void bukaDialogPenerimaan(String defaultNoPo, String defaultKodeBarang, int defaultQty) {
        List<Barang> semuaBarang = service.getSemuaBarang();
        if (semuaBarang.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Data barang kosong.", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Pemasok pemasokObj = null;
        for (Pemasok p : service.getSemuaPemasok()) {
            if (p.getId() == pemasokId) {
                pemasokObj = p;
                break;
            }
        }
        if (pemasokObj == null && !service.getSemuaPemasok().isEmpty()) {
            pemasokObj = service.getSemuaPemasok().get(0);
        }

        String defaultFaktur = "FKT-" + new SimpleDateFormat("yyyyMMdd").format(new Date()) + "-" + (100 + (int) (Math.random() * 900));
        JTextField txtFaktur = new JTextField(defaultFaktur);
        JTextField txtPo = new JTextField(defaultNoPo != null ? defaultNoPo : "");

        JComboBox<Barang> cbBarang = new JComboBox<>(semuaBarang.toArray(new Barang[0]));
        if (defaultKodeBarang != null) {
            for (int i = 0; i < cbBarang.getItemCount(); i++) {
                if (cbBarang.getItemAt(i).getKodeBarang().equalsIgnoreCase(defaultKodeBarang)) {
                    cbBarang.setSelectedIndex(i);
                    break;
                }
            }
        }

        JTextField txtFakturQty = new JTextField(String.valueOf(defaultQty));
        JTextField txtBaik = new JTextField(String.valueOf(defaultQty));
        JTextField txtRusak = new JTextField("0");
        JComboBox<String> cbBayar = new JComboBox<>(new String[]{"tunai", "utang"});
        JTextField txtCatatan = new JTextField();

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("No. Faktur:")); form.add(txtFaktur);
        form.add(new JLabel("No. PO (opsional):")); form.add(txtPo);
        form.add(new JLabel("Barang:")); form.add(cbBarang);
        form.add(new JLabel("Jumlah Faktur:")); form.add(txtFakturQty);
        form.add(new JLabel("Jumlah Baik:")); form.add(txtBaik);
        form.add(new JLabel("Jumlah Rusak:")); form.add(txtRusak);
        form.add(new JLabel("Pembayaran:")); form.add(cbBayar);
        form.add(new JLabel("Catatan Kondisi:")); form.add(txtCatatan);

        int res = JOptionPane.showConfirmDialog(this, form, "Catat Penerimaan Barang (Pemasok)", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            int jmlFaktur = Integer.parseInt(txtFakturQty.getText().trim());
            int jmlBaik = Integer.parseInt(txtBaik.getText().trim());
            int jmlRusak = Integer.parseInt(txtRusak.getText().trim());
            String bayar = (String) cbBayar.getSelectedItem();
            Date jatuhTempo = "utang".equalsIgnoreCase(bayar) ? new Date(System.currentTimeMillis() + 14L * 86400000L) : null;

            service.catatPenerimaan(
                txtFaktur.getText().trim(),
                txtPo.getText().trim(),
                pemasokObj,
                (Barang) cbBarang.getSelectedItem(),
                jmlFaktur,
                jmlBaik,
                jmlRusak,
                txtCatatan.getText().trim(),
                bayar,
                jatuhTempo,
                namaPemasok
            );
            JOptionPane.showMessageDialog(this, "Penerimaan berhasil dicatat (menunggu verifikasi Pemilik).", "Sukses", JOptionPane.INFORMATION_MESSAGE);
            muatData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void muatData() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        modelPO.setRowCount(0);
        for (PurchaseOrder po : service.getPOPemasok(pemasokId)) {
            modelPO.addRow(new Object[]{
                po.getNoPo(), sdf.format(po.getTanggal()), po.getKodeBarang(),
                po.getNamaBarang(), po.getJumlahOrder(), po.getStatus(), po.getCatatan()
            });
        }

        modelPenerimaan.setRowCount(0);
        for (PenerimaanBarang pb : service.getPenerimaanPemasok(pemasokId)) {
            String jt = (pb.getJatuhTempo() != null) ? sdf.format(pb.getJatuhTempo()) : "-";
            modelPenerimaan.addRow(new Object[]{
                pb.getNoFaktur(), pb.getNoPo(), pb.getNamaBarang(),
                pb.getJumlahFaktur(), pb.getJumlahBaik(), pb.getJumlahRusak(),
                pb.getCatatan(), pb.getStatusBayar().toUpperCase(), jt, pb.getStatusVerifikasi().toUpperCase()
            });
        }
    }
}
