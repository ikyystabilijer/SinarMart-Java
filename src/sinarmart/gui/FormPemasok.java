package sinarmart.gui;

import sinarmart.model.PenerimaanBarang;
import sinarmart.model.PurchaseOrder;
import sinarmart.service.KasirService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;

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
        JPanel pBtnPO = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pBtnPO.add(btnKirim);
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
        tabs.addTab("Catatan Penerimaan, Barang Cacat & Pembayaran", tabTerima);

        add(tabs, BorderLayout.CENTER);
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
