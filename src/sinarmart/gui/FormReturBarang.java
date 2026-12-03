package sinarmart.gui;

import sinarmart.model.Barang;
import sinarmart.model.ReturBarang;
import sinarmart.service.KasirService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;

/**
 * Form Retur Barang Pelanggan (Kasir Ajukan -> Pemilik Otorisasi)
 * Aturan 6 & 7: Maksimal 2 hari setelah pembelian, wajib nomor transaksi/struk.
 * Barang tidak layak jual dicatat sebagai kerugian dan tidak masuk stok jual.
 */
public class FormReturBarang extends JFrame {
    private final String namaPengguna;
    private final boolean isPemilik;
    private final KasirService service = KasirService.getInstance();

    private JTextField txtNoTrx, txtAlasan;
    private JComboBox<Barang> cbBarang;
    private JComboBox<String> cbTindakan;
    private JCheckBox chkLayakJual;
    private JSpinner spJumlah;
    private JTable tblRetur;
    private DefaultTableModel modelRetur;

    public FormReturBarang(String namaPengguna, boolean isPemilik) {
        this.namaPengguna = (namaPengguna != null && !namaPengguna.isEmpty()) ? namaPengguna : "Kasir";
        this.isPemilik = isPemilik;
        initUI();
        muatData();
        setLocationRelativeTo(null);
    }

    private void initUI() {
        setTitle("Toko Sinar Mart - Retur Barang Pelanggan");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(900, 560);
        setLayout(new BorderLayout(10, 10));

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(10, 15, 5, 15));
        JLabel lbl = new JLabel("RETUR BARANG PELANGGAN (MAKSIMAL 2 HARI)");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 17));
        top.add(lbl, BorderLayout.WEST);
        top.add(new JLabel("User: " + namaPengguna + (isPemilik ? " (Pemilik)" : " (Kasir)")), BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(3, 4, 8, 6));
        form.setBorder(BorderFactory.createTitledBorder("Pengajuan Retur Pelanggan (Wajib Nomor Struk / Transaksi)"));

        txtNoTrx = new JTextField();
        cbBarang = new JComboBox<>();
        for (Barang b : service.getSemuaBarang()) {
            cbBarang.addItem(b);
        }
        spJumlah = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));
        txtAlasan = new JTextField("Botol bocor / kemasan rusak");
        cbTindakan = new JComboBox<>(new String[]{"uang_kembali", "tukar_barang"});
        chkLayakJual = new JCheckBox("Barang Masih Layak Jual (Masuk Stok)");
        chkLayakJual.setSelected(false);

        form.add(new JLabel("No. Transaksi (Struk):")); form.add(txtNoTrx);
        form.add(new JLabel("Barang Diretur:")); form.add(cbBarang);
        form.add(new JLabel("Jumlah Retur:")); form.add(spJumlah);
        form.add(new JLabel("Tindakan:")); form.add(cbTindakan);
        form.add(new JLabel("Alasan Retur:")); form.add(txtAlasan);
        form.add(new JLabel("Kondisi Fisik:")); form.add(chkLayakJual);

        JPanel centerWrap = new JPanel(new BorderLayout(8, 8));
        centerWrap.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        centerWrap.add(form, BorderLayout.NORTH);

        modelRetur = new DefaultTableModel(
            new String[]{"ID", "No Retur", "No Transaksi", "Tanggal", "Barang", "Qty", "Tindakan", "Layak Jual", "Nilai/Rugi (Rp)", "Status", "Alasan"}, 0
        ) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tblRetur = new JTable(modelRetur);
        centerWrap.add(new JScrollPane(tblRetur), BorderLayout.CENTER);
        add(centerWrap, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        JButton btnAjukan = new JButton("Ajukan Retur");
        btnAjukan.setBackground(new Color(0, 102, 153));
        btnAjukan.setForeground(Color.WHITE);
        btnAjukan.addActionListener(e -> aksiAjukan());
        bottom.add(btnAjukan);

        JButton btnSetujui = new JButton("Otorisasi Pemilik: Setujui Retur");
        btnSetujui.setBackground(new Color(0, 128, 64));
        btnSetujui.setForeground(Color.WHITE);
        btnSetujui.setEnabled(isPemilik);
        btnSetujui.addActionListener(e -> aksiOtorisasi(true));
        bottom.add(btnSetujui);

        JButton btnTolak = new JButton("Otorisasi Pemilik: Tolak Retur");
        btnTolak.setEnabled(isPemilik);
        btnTolak.addActionListener(e -> aksiOtorisasi(false));
        bottom.add(btnTolak);

        JButton btnTutup = new JButton("Tutup");
        btnTutup.addActionListener(e -> dispose());
        bottom.add(btnTutup);

        add(bottom, BorderLayout.SOUTH);
    }

    private void muatData() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        modelRetur.setRowCount(0);
        for (ReturBarang rb : service.getSemuaRetur()) {
            modelRetur.addRow(new Object[]{
                rb.getId(), rb.getNoRetur(), rb.getNoTransaksi(), sdf.format(rb.getTanggalRetur()),
                rb.getNamaBarang(), rb.getJumlah(), rb.getTindakan(),
                rb.isLayakJual() ? "Ya (Masuk Stok)" : "Tidak (Rusak/Rugi)",
                String.format("%,.0f", rb.getNilaiKerugian()),
                rb.getStatus().toUpperCase(), rb.getAlasan()
            });
        }
    }

    private void aksiAjukan() {
        try {
            Barang b = (Barang) cbBarang.getSelectedItem();
            if (b == null) return;
            ReturBarang rb = service.ajukanRetur(
                txtNoTrx.getText().trim(), b.getKodeBarang(),
                (Integer) spJumlah.getValue(), txtAlasan.getText().trim(),
                (String) cbTindakan.getSelectedItem(), chkLayakJual.isSelected()
            );
            JOptionPane.showMessageDialog(
                this,
                "Pengajuan retur " + rb.getNoRetur() + " berhasil dicatat (Menunggu Otorisasi Pemilik).",
                "Sukses", JOptionPane.INFORMATION_MESSAGE
            );
            muatData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi Retur Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aksiOtorisasi(boolean setuju) {
        int row = tblRetur.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris retur di tabel terlebih dahulu!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int id = (Integer) modelRetur.getValueAt(row, 0);
            service.prosesReturPemilik(id, setuju, namaPengguna);
            JOptionPane.showMessageDialog(
                this,
                setuju ? "Retur disetujui! Barang layak jual masuk stok, barang rusak dicatat sebagai kerugian (tidak menambah stok jual)."
                       : "Retur ditolak.",
                "Otorisasi Retur", JOptionPane.INFORMATION_MESSAGE
            );
            muatData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Peringatan", JOptionPane.WARNING_MESSAGE);
        }
    }
}
