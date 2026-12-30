// MoneyStudent - Aplikasi Pengelolaan Keuangan Mahasiswa (Java Swing) - PBL PBO Kelompok 2
// Versi 2.2: Dual Wallet (E-MONEY & CASH) + Transfer Saldo + Sort Terbaru + Analisis Keuangan
// Semua class ada di SATU file, dibagi per anggota (cari "BAGIAN"). Jalankan: javac MoneyStudent.java lalu java MoneyStudent
import java.awt.*;                          // layout, font, warna
import java.awt.event.ActionListener;
import java.io.*;                           // File, FileWriter, IOException
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Scanner;
import javax.swing.*;                       // komponen GUI (JFrame, JPanel, JButton, ...)
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;

// ===== BAGIAN 1 - ADRIAN PANJI RAMADHANI : Kategori (enkapsulasi) & KategoriPanel (CRUD kategori) =====
class Kategori {
    // Kategori bawaan khusus transaksi Transfer (tidak masuk tabel CRUD agar tidak bisa dihapus/diedit)
    public static final Kategori TRANSFER = new Kategori("KAT-00", "Pindah Saldo", "TRANSFER");

    private final String id;    // private = enkapsulasi, final = tidak bisa diganti
    private String nama, jenis; // jenis: "MASUK", "KELUAR", atau "TRANSFER"
    public Kategori(String id, String nama, String jenis) {
        this.id = id;           // this.id = atribut, id = parameter
        this.nama = nama;
        this.jenis = jenis;
    }
    public String getId() { return id; }
    public String getNama() { return nama; }
    public String getJenis() { return jenis; }
    public void setNama(String nama) { this.nama = nama; }
    @Override public String toString() { return nama + " (" + jenis + ")"; } // teks yang tampil di JComboBox
}

class KategoriPanel extends JPanel {
    private TransaksiService service;
    private MainFrame frame;
    private DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Nama Kategori", "Jenis", "Total E-Money", "Total Cash"}, 0);
    private JTable tabel = new JTable(model);

    public KategoriPanel(TransaksiService service, MainFrame frame) {
        this.service = service;
        this.frame = frame;
        setLayout(new BorderLayout(0, 8));
        tabel.setDefaultEditor(Object.class, null); // sel tabel tidak bisa diketik langsung
        UITheme.rapikanTabelKategori(tabel);

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        add(scroll, BorderLayout.CENTER);

        JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        MainFrame.tombolUtama(panelTombol, "+ Tambah", UITheme.PRIMARY, e -> jalankan("Tambah"));
        MainFrame.tombol(panelTombol, "Edit", e -> jalankan("Edit"));
        MainFrame.tombol(panelTombol, "Hapus", e -> jalankan("Hapus"));
        add(panelTombol, BorderLayout.SOUTH);
    }

    public void refresh() {
        model.setRowCount(0);
        for (Kategori k : service.getDaftarKategori()) {
            double totalEmoney = service.hitungTotalKategori(k, FormatHelper.TIPE_EMONEY);
            double totalCash = service.hitungTotalKategori(k, FormatHelper.TIPE_CASH);
            model.addRow(new Object[]{
                    k.getId(), k.getNama(), k.getJenis(),
                    FormatHelper.rupiah(totalEmoney),
                    FormatHelper.rupiah(totalCash)
            });
        }
    }

    private void jalankan(String aksi) {
        int baris = tabel.getSelectedRow(); // -1 kalau belum ada baris yang dipilih
        try {
            if (aksi.equals("Tambah")) {
                JTextField txtNama = new JTextField();
                JComboBox<String> cbJenis = new JComboBox<>(new String[]{"MASUK", "KELUAR"});
                Object[] form = {"Nama kategori:", txtNama, "Jenis:", cbJenis};
                if (JOptionPane.showConfirmDialog(this, form, "Tambah Kategori", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
                service.tambahKategori(txtNama.getText(), (String) cbJenis.getSelectedItem());
            } else if (baris < 0) {
                throw new InvalidInputException("Pilih dulu kategori di tabel.");
            } else if (aksi.equals("Edit")) {
                String nama = JOptionPane.showInputDialog(this, "Nama kategori baru:", model.getValueAt(baris, 1));
                if (nama == null) return; // klik Cancel
                service.ubahKategori(baris, nama);
            } else if (JOptionPane.showConfirmDialog(this, "Yakin hapus kategori ini?", "Konfirmasi", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                service.hapusKategori(baris);
            }
            frame.refreshSemua();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }
}

// ===== BAGIAN 2 - ADRIAN YUDHA PRASETYA : MainFrame (sidebar + CardLayout) & DashboardPanel (kartu ringkasan) =====
class MainFrame extends JFrame {
    private DashboardPanel dashboard;
    private TransaksiPanel transaksi;
    private KategoriPanel kategori;
    private LaporanPanel laporan;
    private AnalisisPanel analisis;
    private CardLayout kartu = new CardLayout(); // panel ditumpuk seperti kartu, yang tampil hanya 1
    private JPanel konten = new JPanel(kartu);

    public MainFrame(TransaksiService service) {
        setTitle("MoneyStudent - Pengelolaan Keuangan Mahasiswa (E-Money & Cash)");
        setSize(1120, 680);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null); // jendela di tengah layar

        dashboard = new DashboardPanel(service, this);
        transaksi = new TransaksiPanel(service, this);
        kategori = new KategoriPanel(service, this);
        laporan = new LaporanPanel(service, this);
        analisis = new AnalisisPanel(service);

        konten.add(dashboard, "Dashboard");
        konten.add(transaksi, "Transaksi");
        konten.add(kategori, "Kategori");
        konten.add(laporan, "Laporan");
        konten.add(analisis, "Analisis");
        konten.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS)); // susun dari atas ke bawah
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 15, 15, 15));
        JLabel judul = new JLabel("MoneyStudent");
        judul.setFont(new Font("Arial", Font.BOLD, 18));
        sidebar.add(judul);
        for (String menu : new String[]{"Dashboard", "Transaksi", "Kategori", "Laporan", "Analisis"}) {
            sidebar.add(Box.createVerticalStrut(12)); // jarak kosong
            tombol(sidebar, menu, e -> kartu.show(konten, menu)).setMaximumSize(new Dimension(150, 35));
        }
        sidebar.add(Box.createVerticalGlue()); // dorong label versi ke paling bawah
        sidebar.add(new JLabel("v2.2 - E-Money & Cash"));
        add(sidebar, BorderLayout.WEST);
        add(konten, BorderLayout.CENTER);
        refreshSemua();
    }

    public void refreshSemua() { // dipanggil setiap data berubah supaya semua menu ikut ter-update
        dashboard.refresh();
        transaksi.refresh();
        kategori.refresh();
        laporan.refresh();
        analisis.refresh();
    }

    // Buat tombol standar tanpa kotak fokus hitam
    public static JButton tombol(JPanel panel, String teks, ActionListener aksi) {
        JButton b = new JButton(teks);
        b.setFocusPainted(false);
        b.addActionListener(aksi);
        panel.add(b);
        return b;
    }

    // Buat tombol beraksen warna untuk aksi utama (+ Tambah Transaksi, Ekspor CSV)
    public static JButton tombolUtama(JPanel panel, String teks, Color warna, ActionListener aksi) {
        JButton b = new JButton(teks);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setBackground(warna);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(aksi);
        panel.add(b);
        return b;
    }
}

class DashboardPanel extends JPanel {
    private TransaksiService service;
    private JLabel lblMasuk = new JLabel(), lblKeluar = new JLabel(), lblSaldo = new JLabel();
    private JLabel lblSaldoEmoney = new JLabel(), lblInfoEmoney = new JLabel();
    private JLabel lblSaldoCash = new JLabel(), lblInfoCash = new JLabel();
    private TransaksiPanel riwayat; // tabel + cari + filter tipe + CRUD dipakai ulang dari BAGIAN 3

    public DashboardPanel(TransaksiService service, MainFrame frame) {
        this.service = service;
        riwayat = new TransaksiPanel(service, frame);
        setLayout(new BorderLayout(0, 12));

        // Baris 1: 3 kartu total gabungan (dasar putih + TitledBorder tipis)
        JPanel barisTotal = new JPanel(new GridLayout(1, 3, 12, 0));
        String[] judulTotal = {"Total Pemasukan", "Total Pengeluaran", "Total Saldo (E-Money + Cash)"};
        JLabel[] isiTotal = {lblMasuk, lblKeluar, lblSaldo};
        for (int i = 0; i < 3; i++) {
            isiTotal[i].setFont(new Font("Arial", Font.BOLD, 18));
            isiTotal[i].setOpaque(true);
            isiTotal[i].setBackground(Color.WHITE);
            isiTotal[i].setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createTitledBorder(judulTotal[i]),
                    BorderFactory.createEmptyBorder(4, 8, 6, 8)));
            barisTotal.add(isiTotal[i]);
        }

        // Baris 2: 2 kartu khusus saldo E-MONEY dan CASH
        JPanel barisTipe = new JPanel(new GridLayout(1, 2, 12, 0));
        barisTipe.add(buatKartuTipe("Saldo E-Money (M-Banking / E-Wallet)", lblSaldoEmoney, lblInfoEmoney));
        barisTipe.add(buatKartuTipe("Saldo Cash (Uang Tunai)", lblSaldoCash, lblInfoCash));

        JPanel panelAtas = new JPanel(new BorderLayout(0, 10));
        panelAtas.add(barisTotal, BorderLayout.NORTH);
        panelAtas.add(barisTipe, BorderLayout.CENTER);

        add(panelAtas, BorderLayout.NORTH);
        add(riwayat, BorderLayout.CENTER);
    }

    private JPanel buatKartuTipe(String judul, JLabel lblNilai, JLabel lblInfo) {
        JPanel kartu = new JPanel(new BorderLayout(0, 4));
        kartu.setBackground(Color.WHITE);
        kartu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(judul),
                BorderFactory.createEmptyBorder(4, 10, 6, 10)));
        lblNilai.setFont(new Font("Arial", Font.BOLD, 20));
        lblInfo.setFont(new Font("Arial", Font.PLAIN, 12));
        kartu.add(lblNilai, BorderLayout.CENTER);
        kartu.add(lblInfo, BorderLayout.SOUTH);
        return kartu;
    }

    public void refresh() {
        double masukTotal = service.hitungTotal("MASUK");
        double keluarTotal = service.hitungTotal("KELUAR");
        double saldoTotal = service.hitungSaldo();
        lblMasuk.setText(FormatHelper.rupiah(masukTotal));
        lblMasuk.setForeground(new Color(0, 128, 70));
        lblKeluar.setText(FormatHelper.rupiah(keluarTotal));
        lblKeluar.setForeground(new Color(180, 40, 40));
        lblSaldo.setText(FormatHelper.rupiah(saldoTotal));
        lblSaldo.setForeground(saldoTotal < 0 ? new Color(180, 40, 40) : Color.BLACK);

        // Update kartu E-MONEY
        double saldoEmoney = service.hitungSaldo(FormatHelper.TIPE_EMONEY);
        lblSaldoEmoney.setText(FormatHelper.rupiah(saldoEmoney));
        lblSaldoEmoney.setForeground(saldoEmoney < 0 ? new Color(180, 40, 40) : new Color(20, 90, 160));
        lblInfoEmoney.setText("Masuk: " + FormatHelper.rupiah(service.hitungTotal("MASUK", FormatHelper.TIPE_EMONEY))
                + "  |  Keluar: " + FormatHelper.rupiah(service.hitungTotal("KELUAR", FormatHelper.TIPE_EMONEY))
                + "  |  Transfer: " + FormatHelper.rupiah(service.hitungNettoTransfer(FormatHelper.TIPE_EMONEY)));

        // Update kartu CASH
        double saldoCash = service.hitungSaldo(FormatHelper.TIPE_CASH);
        lblSaldoCash.setText(FormatHelper.rupiah(saldoCash));
        lblSaldoCash.setForeground(saldoCash < 0 ? new Color(180, 40, 40) : new Color(30, 120, 60));
        lblInfoCash.setText("Masuk: " + FormatHelper.rupiah(service.hitungTotal("MASUK", FormatHelper.TIPE_CASH))
                + "  |  Keluar: " + FormatHelper.rupiah(service.hitungTotal("KELUAR", FormatHelper.TIPE_CASH))
                + "  |  Transfer: " + FormatHelper.rupiah(service.hitungNettoTransfer(FormatHelper.TIPE_CASH)));

        riwayat.refresh();
    }
}

// ===== BAGIAN 3 - ATTAR NASHWAN ASRUM : TransaksiService (ArrayList, CRUD, transfer, hitung, cari) & TransaksiPanel =====
class TransaksiService {
    private ArrayList<Kategori> daftarKategori;
    private ArrayList<Transaksi> daftarTransaksi; // berisi campuran Pemasukan, Pengeluaran, & Transfer
    private CsvStorage storage = new CsvStorage();

    public TransaksiService() throws IOException {
        daftarKategori = storage.bacaKategori();
        daftarTransaksi = storage.bacaTransaksi(daftarKategori);
    }

    public ArrayList<Kategori> getDaftarKategori() { return daftarKategori; }
    public ArrayList<Transaksi> getDaftarTransaksi() { return daftarTransaksi; }

    private String idTransaksiBaru() {
        int terbesar = 0;
        for (Transaksi t : daftarTransaksi) {
            terbesar = Math.max(terbesar, Integer.parseInt(t.getId().substring(4)));
        }
        return String.format("TRX-%03d", terbesar + 1);
    }

    // ----- CRUD transaksi (Pemasukan / Pengeluaran) -----
    public void tambahTransaksi(String tgl, Kategori k, String tipe, String ket, String nominal) throws InvalidInputException, IOException {
        daftarTransaksi.add(buatTransaksi(idTransaksiBaru(), tgl, k, tipe, ket, nominal));
        storage.simpanTransaksi(daftarTransaksi);
    }

    public void ubahTransaksi(Transaksi lama, String tgl, Kategori k, String tipe, String ket, String nominal) throws InvalidInputException, IOException {
        daftarTransaksi.set(daftarTransaksi.indexOf(lama), buatTransaksi(lama.getId(), tgl, k, tipe, ket, nominal));
        storage.simpanTransaksi(daftarTransaksi);
    }

    // ----- CRUD transfer antar-dompet (E-MONEY <-> CASH) -----
    public void tambahTransfer(String tgl, String tipeAsal, String tipeTujuan, String ket, String nominal) throws InvalidInputException, IOException {
        daftarTransaksi.add(buatTransfer(idTransaksiBaru(), tgl, tipeAsal, tipeTujuan, ket, nominal));
        storage.simpanTransaksi(daftarTransaksi);
    }

    public void ubahTransfer(Transaksi lama, String tgl, String tipeAsal, String tipeTujuan, String ket, String nominal) throws InvalidInputException, IOException {
        daftarTransaksi.set(daftarTransaksi.indexOf(lama), buatTransfer(lama.getId(), tgl, tipeAsal, tipeTujuan, ket, nominal));
        storage.simpanTransaksi(daftarTransaksi);
    }

    public void hapusTransaksi(Transaksi t) throws IOException {
        daftarTransaksi.remove(t);
        storage.simpanTransaksi(daftarTransaksi);
    }

    private Transaksi buatTransaksi(String id, String tgl, Kategori k, String tipe, String ket, String nominal) throws InvalidInputException {
        if (k == null) throw new InvalidInputException("Pilih kategori terlebih dahulu.");
        String tipeValid = InputValidator.cekTipe(tipe);
        LocalDate tanggal = InputValidator.cekTanggal(tgl);
        String keterangan = InputValidator.cekTeks(ket, "Keterangan");
        double nilai = InputValidator.cekNominal(nominal);
        if (k.getJenis().equals("MASUK")) return new Pemasukan(id, tanggal, keterangan, nilai, k, tipeValid);
        return new Pengeluaran(id, tanggal, keterangan, nilai, k, tipeValid);
    }

    private Transaksi buatTransfer(String id, String tgl, String tipeAsal, String tipeTujuan, String ket, String nominal) throws InvalidInputException {
        String asalValid = InputValidator.cekTipe(tipeAsal);
        String tujuanValid = InputValidator.cekTipe(tipeTujuan);
        if (asalValid.equals(tujuanValid)) throw new InvalidInputException("Tipe asal dan tujuan transfer tidak boleh sama.");
        LocalDate tanggal = InputValidator.cekTanggal(tgl);
        String keterangan = InputValidator.cekTeks(ket, "Keterangan");
        double nilai = InputValidator.cekNominal(nominal);
        return new Transfer(id, tanggal, keterangan, nilai, asalValid, tujuanValid);
    }

    // ----- CRUD kategori -----
    public void tambahKategori(String nama, String jenis) throws InvalidInputException, IOException {
        int terbesar = 0; // "KAT-04" -> 4
        for (Kategori k : daftarKategori) terbesar = Math.max(terbesar, Integer.parseInt(k.getId().substring(4)));
        daftarKategori.add(new Kategori(String.format("KAT-%02d", terbesar + 1), InputValidator.cekTeks(nama, "Nama kategori"), jenis));
        storage.simpanKategori(daftarKategori);
    }

    public void ubahKategori(int index, String nama) throws InvalidInputException, IOException {
        daftarKategori.get(index).setNama(InputValidator.cekTeks(nama, "Nama kategori"));
        storage.simpanKategori(daftarKategori);
    }

    public void hapusKategori(int index) throws InvalidInputException, IOException {
        Kategori k = daftarKategori.get(index);
        for (Transaksi t : daftarTransaksi) {
            if (t.getKategori().getId().equals(k.getId())) {
                throw new InvalidInputException("Kategori \"" + k.getNama() + "\" masih dipakai transaksi, tidak bisa dihapus.");
            }
        }
        daftarKategori.remove(index);
        storage.simpanKategori(daftarKategori);
    }

    // ----- Hitung total & saldo (method overloading) -----
    public double hitungTotal(String jenis) { return hitungTotal(jenis, FormatHelper.FILTER_SEMUA_TIPE, daftarTransaksi); }
    public double hitungTotal(String jenis, ArrayList<Transaksi> data) { return hitungTotal(jenis, FormatHelper.FILTER_SEMUA_TIPE, data); }
    public double hitungTotal(String jenis, String tipe) { return hitungTotal(jenis, tipe, daftarTransaksi); }
    public double hitungTotal(String jenis, String tipe, ArrayList<Transaksi> data) {
        double total = 0;
        boolean semua = tipe == null || tipe.equals(FormatHelper.FILTER_SEMUA_TIPE);
        for (Transaksi t : data) {
            if (t.getJenis().equals(jenis) && (semua || t.getTipe().equals(tipe))) {
                total = total + t.getNominal();
            }
        }
        return total;
    }

    public double hitungSaldo() { return hitungSaldo(daftarTransaksi); }
    public double hitungSaldo(ArrayList<Transaksi> data) {
        double saldo = 0;
        for (Transaksi t : data) saldo = saldo + t.hitungDampakSaldo();
        return saldo;
    }
    public double hitungSaldo(String tipe) { return hitungSaldo(tipe, daftarTransaksi); }
    public double hitungSaldo(String tipe, ArrayList<Transaksi> data) {
        double saldo = 0;
        for (Transaksi t : data) saldo = saldo + t.hitungDampakSaldo(tipe);
        return saldo;
    }

    public double hitungNettoTransfer(String tipe) { return hitungNettoTransfer(tipe, daftarTransaksi); }
    public double hitungNettoTransfer(String tipe, ArrayList<Transaksi> data) {
        double total = 0;
        for (Transaksi t : data) {
            if (t.getJenis().equals("TRANSFER")) total = total + t.hitungDampakSaldo(tipe);
        }
        return total;
    }

    public double hitungSaldoTanpa(String tipe, Transaksi kecualikan) {
        double saldo = 0;
        for (Transaksi t : daftarTransaksi) {
            if (t != kecualikan) saldo = saldo + t.hitungDampakSaldo(tipe);
        }
        return saldo;
    }

    public double hitungTotalKategori(Kategori k, String tipe) {
        double total = 0;
        for (Transaksi t : daftarTransaksi) {
            if (t.getKategori().getId().equals(k.getId()) && t.getTipe().equals(tipe)) {
                total = total + t.getNominal();
            }
        }
        return total;
    }

    // ----- Cari kata kunci + filter bulan + filter tipe, urut dari paling baru -----
    public ArrayList<Transaksi> cariDanFilter(String kataKunci, int bulan) {
        return cariDanFilter(kataKunci, bulan, FormatHelper.FILTER_SEMUA_TIPE);
    }

    public ArrayList<Transaksi> cariDanFilter(String kataKunci, int bulan, String filterTipe) {
        ArrayList<Transaksi> hasil = new ArrayList<>();
        String kata = kataKunci.trim().toLowerCase();
        boolean semuaTipe = filterTipe == null || filterTipe.equals(FormatHelper.FILTER_SEMUA_TIPE);
        for (Transaksi t : daftarTransaksi) {
            boolean cocokBulan = bulan == 0 || t.getTanggal().getMonthValue() == bulan;
            boolean cocokTipe = semuaTipe || t.melibatkanTipe(filterTipe);
            boolean cocokTeks = t.getKeterangan().toLowerCase().contains(kata)
                    || t.getKategori().getNama().toLowerCase().contains(kata)
                    || t.getLabelTipe().toLowerCase().contains(kata);
            if (cocokBulan && cocokTipe && cocokTeks) hasil.add(t);
        }

        // Urutkan dari tanggal paling baru; jika tanggal sama, ID terbesar (terakhir dibuat) di atas
        hasil.sort((a, b) -> {
            int bandingTanggal = b.getTanggal().compareTo(a.getTanggal());
            if (bandingTanggal != 0) return bandingTanggal;
            int idA = Integer.parseInt(a.getId().substring(4));
            int idB = Integer.parseInt(b.getId().substring(4));
            return Integer.compare(idB, idA);
        });

        return hasil;
    }

    public void eksporLaporan(String namaFile, ArrayList<Transaksi> data) throws IOException {
        storage.ekspor(namaFile, data);
    }
}

class TransaksiPanel extends JPanel {
    protected TransaksiService service;                       // protected: bisa dipakai class anak (LaporanPanel)
    protected ArrayList<Transaksi> hasil = new ArrayList<>(); // data yang sedang tampil di tabel
    protected JLabel lblJudul = new JLabel("Riwayat Transaksi");
    protected JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    protected JPanel panelBawah = new JPanel(new BorderLayout());
    protected JComboBox<String> cbTipe = new JComboBox<>(FormatHelper.FILTER_TIPE);
    protected JComboBox<String> cbBulan = new JComboBox<>(FormatHelper.NAMA_BULAN);
    private MainFrame frame;
    private JTextField txtCari = new JTextField(14);
    private DefaultTableModel model = new DefaultTableModel(
            new String[]{"Tanggal", "Keterangan", "Kategori", "Tipe", "Nominal", "Jenis"}, 0);
    private JTable tabel = new JTable(model);
    private JLabel lblPeriode = new JLabel();

    public TransaksiPanel(TransaksiService service, MainFrame frame) {
        this.service = service;
        this.frame = frame;
        setLayout(new BorderLayout(0, 8));
        txtCari.addActionListener(e -> refresh()); // tekan Enter di kotak cari
        cbTipe.addActionListener(e -> refresh());  // ganti filter E-MONEY / CASH
        cbBulan.addActionListener(e -> refresh()); // ganti pilihan bulan

        lblJudul.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblJudul.setForeground(UITheme.TEXT_DARK);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JLabel lblCari = new JLabel("Cari (Enter):");
        lblCari.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblCari.setForeground(UITheme.TEXT_MUTED);
        toolbar.add(lblCari);
        toolbar.add(txtCari);
        toolbar.add(cbTipe);
        toolbar.add(cbBulan);

        JPanel atas = new JPanel(new BorderLayout());
        atas.add(lblJudul, BorderLayout.WEST);
        atas.add(toolbar, BorderLayout.EAST);
        add(atas, BorderLayout.NORTH);

        tabel.setDefaultEditor(Object.class, null);
        UITheme.rapikanTabelTransaksi(tabel);

        JScrollPane scroll = new JScrollPane(tabel);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        add(scroll, BorderLayout.CENTER);

        MainFrame.tombolUtama(panelTombol, "+ Tambah Transaksi", UITheme.PRIMARY, e -> jalankan("Tambah"));
        MainFrame.tombol(panelTombol, "Transfer Saldo", e -> jalankan("Transfer"));
        MainFrame.tombol(panelTombol, "Edit", e -> jalankan("Edit"));
        MainFrame.tombol(panelTombol, "Hapus", e -> jalankan("Hapus"));

        lblPeriode.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblPeriode.setForeground(UITheme.TEXT_MUTED);

        panelBawah.add(panelTombol, BorderLayout.WEST);
        panelBawah.add(lblPeriode, BorderLayout.EAST);
        add(panelBawah, BorderLayout.SOUTH);
    }

    public void refresh() {
        String filterTipe = (String) cbTipe.getSelectedItem();
        hasil = service.cariDanFilter(txtCari.getText(), cbBulan.getSelectedIndex(), filterTipe);
        model.setRowCount(0); // kosongkan tabel dulu
        for (Transaksi t : hasil) {
            model.addRow(new Object[]{
                    t.getTanggal(), t.getKeterangan(), t.getKategori().getNama(),
                    t.getLabelTipe(), FormatHelper.rupiah(t.getNominal()), t.getJenis()
            });
        }
        lblPeriode.setText("Tipe: " + filterTipe + "  •  Periode: " + cbBulan.getSelectedItem() + "  •  " + hasil.size() + " data");
    }

    private void jalankan(String aksi) {
        try {
            if (aksi.equals("Tambah")) {
                bukaFormTransaksi(null);
            } else if (aksi.equals("Transfer")) {
                bukaFormTransfer(null);
            } else {
                int baris = tabel.getSelectedRow(); // -1 kalau belum ada baris yang dipilih
                if (baris < 0) throw new InvalidInputException("Pilih dulu transaksi di tabel.");
                Transaksi lama = hasil.get(baris);
                if (aksi.equals("Hapus")) {
                    if (JOptionPane.showConfirmDialog(this, "Yakin hapus \"" + lama.getKeterangan() + "\"?",
                            "Konfirmasi", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                    service.hapusTransaksi(lama);
                } else if (lama instanceof Transfer) {
                    bukaFormTransfer(lama);
                } else {
                    bukaFormTransaksi(lama);
                }
            }
            frame.refreshSemua();
        } catch (InvalidInputException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Input Tidak Valid", JOptionPane.WARNING_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan file CSV: " + ex.getMessage());
        }
    }

    private void bukaFormTransaksi(Transaksi lama) throws InvalidInputException, IOException {
        JTextField txtTanggal = new JTextField(LocalDate.now().toString());
        JTextField txtKet = new JTextField();
        JTextField txtNominal = new JTextField();
        JComboBox<Kategori> cbKategori = new JComboBox<>(service.getDaftarKategori().toArray(new Kategori[0]));
        JComboBox<String> cbFormTipe = new JComboBox<>(FormatHelper.PILIHAN_TIPE);

        if (lama == null && !FormatHelper.FILTER_SEMUA_TIPE.equals(cbTipe.getSelectedItem())) {
            cbFormTipe.setSelectedItem(cbTipe.getSelectedItem());
        }
        if (lama != null) {
            txtTanggal.setText(lama.getTanggal().toString());
            txtKet.setText(lama.getKeterangan());
            txtNominal.setText(FormatHelper.angkaInput(lama.getNominal()));
            cbKategori.setSelectedItem(lama.getKategori());
            cbFormTipe.setSelectedItem(lama.getTipe());
        }

        Object[] form = {
                "Tanggal (YYYY-MM-DD):", txtTanggal,
                "Kategori (jenis ikut kategori):", cbKategori,
                "Tipe Keuangan (E-MONEY = M-Banking/E-Wallet):", cbFormTipe,
                "Keterangan (bisa tambah info GoPay/BCA/dll):", txtKet,
                "Nominal (angka saja, contoh 25000):", txtNominal
        };
        if (JOptionPane.showConfirmDialog(this, form, lama == null ? "Tambah Transaksi" : "Edit Transaksi",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;

        Kategori k = (Kategori) cbKategori.getSelectedItem();
        if (k == null) throw new InvalidInputException("Pilih kategori terlebih dahulu.");
        String tipe = (String) cbFormTipe.getSelectedItem();
        InputValidator.cekTanggal(txtTanggal.getText());
        InputValidator.cekTeks(txtKet.getText(), "Keterangan");
        double nominal = InputValidator.cekNominal(txtNominal.getText());

        if (k.getJenis().equals("KELUAR") && !konfirmasiJikaMinus(tipe, nominal, lama)) return;

        if (lama == null) service.tambahTransaksi(txtTanggal.getText(), k, tipe, txtKet.getText(), txtNominal.getText());
        else service.ubahTransaksi(lama, txtTanggal.getText(), k, tipe, txtKet.getText(), txtNominal.getText());
    }

    private void bukaFormTransfer(Transaksi lama) throws InvalidInputException, IOException {
        JTextField txtTanggal = new JTextField(LocalDate.now().toString());
        JComboBox<String> cbArah = new JComboBox<>(new String[]{
                "E-MONEY -> CASH (Tarik Tunai)",
                "CASH -> E-MONEY (Top Up / Setor)"
        });
        JTextField txtKet = new JTextField(lama == null ? "Tarik tunai ATM" : lama.getKeterangan());
        JTextField txtNominal = new JTextField();

        cbArah.addActionListener(e -> {
            String isi = txtKet.getText().trim();
            if (isi.isEmpty() || isi.equals("Tarik tunai ATM") || isi.equals("Top up e-wallet")) {
                txtKet.setText(cbArah.getSelectedIndex() == 0 ? "Tarik tunai ATM" : "Top up e-wallet");
            }
        });

        if (lama != null) {
            txtTanggal.setText(lama.getTanggal().toString());
            txtNominal.setText(FormatHelper.angkaInput(lama.getNominal()));
            cbArah.setSelectedIndex(lama.getTipe().equals(FormatHelper.TIPE_EMONEY) ? 0 : 1);
        } else if (FormatHelper.TIPE_CASH.equals(cbTipe.getSelectedItem())) {
            cbArah.setSelectedIndex(1);
        }

        Object[] form = {
                "Tanggal (YYYY-MM-DD):", txtTanggal,
                "Arah Transfer Saldo:", cbArah,
                "Keterangan:", txtKet,
                "Nominal (angka saja, contoh 100000):", txtNominal
        };
        if (JOptionPane.showConfirmDialog(this, form, lama == null ? "Transfer Saldo (Pindah Dompet)" : "Edit Transfer Saldo",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;

        String asal = cbArah.getSelectedIndex() == 0 ? FormatHelper.TIPE_EMONEY : FormatHelper.TIPE_CASH;
        String tujuan = cbArah.getSelectedIndex() == 0 ? FormatHelper.TIPE_CASH : FormatHelper.TIPE_EMONEY;
        InputValidator.cekTanggal(txtTanggal.getText());
        InputValidator.cekTeks(txtKet.getText(), "Keterangan");
        double nominal = InputValidator.cekNominal(txtNominal.getText());

        if (!konfirmasiJikaMinus(asal, nominal, lama)) return;

        if (lama == null) service.tambahTransfer(txtTanggal.getText(), asal, tujuan, txtKet.getText(), txtNominal.getText());
        else service.ubahTransfer(lama, txtTanggal.getText(), asal, tujuan, txtKet.getText(), txtNominal.getText());
    }

    private boolean konfirmasiJikaMinus(String tipe, double nominal, Transaksi kecualikan) {
        double sisa = service.hitungSaldoTanpa(tipe, kecualikan);
        if (nominal > sisa) {
            int pilihan = JOptionPane.showConfirmDialog(this,
                    "Saldo " + tipe + " saat ini " + FormatHelper.rupiah(sisa)
                            + ".\nTransaksi ini membuat saldo " + tipe + " menjadi minus ("
                            + FormatHelper.rupiah(sisa - nominal) + "). Tetap simpan?",
                    "Peringatan Saldo Kurang", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            return pilihan == JOptionPane.YES_OPTION;
        }
        return true;
    }
}

// ===== BAGIAN 4 - MUHAMMAD RIZKI FATIH : Exportable (interface), CsvStorage (File I/O), LaporanPanel & AnalisisPanel =====
interface Exportable { // daftar method yang WAJIB dibuat oleh class yang "implements" interface ini
    void ekspor(String namaFile, ArrayList<Transaksi> data) throws IOException;
}

class CsvStorage implements Exportable {
    private final String FILE_KATEGORI = "data/kategori.csv", FILE_TRANSAKSI = "data/transaksi.csv";

    public ArrayList<Kategori> bacaKategori() throws IOException {
        ArrayList<Kategori> hasil = new ArrayList<>();
        if (!new File(FILE_KATEGORI).exists()) { // pertama kali dibuka: pakai kategori bawaan
            hasil.add(new Kategori("KAT-01", "Uang saku", "MASUK"));
            hasil.add(new Kategori("KAT-02", "Makanan", "KELUAR"));
            hasil.add(new Kategori("KAT-03", "Transportasi", "KELUAR"));
            hasil.add(new Kategori("KAT-04", "Kuliah", "KELUAR"));
            simpanKategori(hasil);
            return hasil;
        }
        for (String[] kolom : bacaCsv(FILE_KATEGORI)) {
            if (kolom.length == 3) hasil.add(new Kategori(kolom[0].trim(), kolom[1].trim(), kolom[2].trim()));
        }
        return hasil;
    }

    public ArrayList<Transaksi> bacaTransaksi(ArrayList<Kategori> daftarKategori) throws IOException {
        ArrayList<Transaksi> hasil = new ArrayList<>();
        for (String[] kolom : bacaCsv(FILE_TRANSAKSI)) {
            String tipe, tipeTujuan;
            if (kolom.length == 6) {
                tipe = FormatHelper.TIPE_EMONEY;
                tipeTujuan = "-";
            } else if (kolom.length == 8) {
                tipe = kolom[6].trim().toUpperCase();
                tipeTujuan = kolom[7].trim().toUpperCase();
            } else {
                continue;
            }

            if (!tipe.equals(FormatHelper.TIPE_EMONEY) && !tipe.equals(FormatHelper.TIPE_CASH)) {
                throw new IOException("Tipe keuangan \"" + tipe + "\" di transaksi.csv tidak valid.");
            }

            String id = kolom[0].trim();
            LocalDate tanggal = LocalDate.parse(kolom[1].trim());
            String keterangan = kolom[2].trim();
            double nominal = Double.parseDouble(kolom[3].trim());
            String idKategori = kolom[4].trim();
            String jenis = kolom[5].trim().toUpperCase();

            if (jenis.equals("TRANSFER")) {
                if (!tipeTujuan.equals(FormatHelper.TIPE_EMONEY) && !tipeTujuan.equals(FormatHelper.TIPE_CASH)) {
                    throw new IOException("Tipe tujuan transfer \"" + tipeTujuan + "\" di transaksi.csv tidak valid.");
                }
                if (tipe.equals(tipeTujuan)) {
                    throw new IOException("Tipe asal dan tujuan transfer sama pada " + id + ".");
                }
                hasil.add(new Transfer(id, tanggal, keterangan, nominal, tipe, tipeTujuan));
            } else {
                Kategori kategori = null;
                for (Kategori k : daftarKategori) {
                    if (k.getId().equals(idKategori)) kategori = k;
                }
                if (kategori == null) throw new IOException("Kategori " + idKategori + " di transaksi.csv tidak ditemukan.");
                if (jenis.equals("MASUK")) hasil.add(new Pemasukan(id, tanggal, keterangan, nominal, kategori, tipe));
                else if (jenis.equals("KELUAR")) hasil.add(new Pengeluaran(id, tanggal, keterangan, nominal, kategori, tipe));
                else throw new IOException("Jenis transaksi \"" + jenis + "\" pada " + id + " tidak valid.");
            }
        }
        return hasil;
    }

    private ArrayList<String[]> bacaCsv(String namaFile) throws IOException {
        ArrayList<String[]> hasil = new ArrayList<>();
        File file = new File(namaFile);
        if (!file.exists()) return hasil;
        Scanner myReader = new Scanner(file);
        try {
            if (myReader.hasNextLine()) myReader.nextLine(); // lewati header
            while (myReader.hasNextLine()) {
                String baris = myReader.nextLine().trim();
                if (!baris.isEmpty()) hasil.add(baris.split(",", -1));
            }
        } finally {
            myReader.close(); // finally: SELALU dijalankan, file pasti ditutup
        }
        return hasil;
    }

    public void simpanKategori(ArrayList<Kategori> data) throws IOException {
        ArrayList<String> baris = new ArrayList<>();
        for (Kategori k : data) baris.add(k.getId() + "," + k.getNama() + "," + k.getJenis());
        tulisCsv(FILE_KATEGORI, "id_kategori,nama_kategori,jenis_default", baris);
    }

    public void simpanTransaksi(ArrayList<Transaksi> data) throws IOException { ekspor(FILE_TRANSAKSI, data); }

    @Override
    public void ekspor(String namaFile, ArrayList<Transaksi> data) throws IOException {
        ArrayList<String> baris = new ArrayList<>();
        for (Transaksi t : data) {
            baris.add(t.getId() + "," + t.getTanggal() + "," + t.getKeterangan() + "," + t.getNominal()
                    + "," + t.getKategori().getId() + "," + t.getJenis() + "," + t.getTipe() + "," + t.getTipeTujuan());
        }
        tulisCsv(namaFile, "id_transaksi,tanggal,keterangan,nominal,id_kategori,jenis,tipe,tipe_tujuan", baris);
    }

    private void tulisCsv(String namaFile, String header, ArrayList<String> baris) throws IOException {
        File parent = new File(namaFile).getParentFile();
        if (parent != null) parent.mkdirs();
        FileWriter myWriter = new FileWriter(namaFile);
        try {
            myWriter.write(header + "\n");
            for (String b : baris) myWriter.write(b + "\n");
        } finally {
            myWriter.close();
        }
    }
}

class LaporanPanel extends TransaksiPanel { // inheritance: cari + filter tipe + filter bulan + tabel diwarisi dari TransaksiPanel
    private JLabel lblRingkasan = new JLabel();

    public LaporanPanel(TransaksiService service, MainFrame frame) {
        super(service, frame);
        lblJudul.setText("Laporan Transaksi (E-Money & Cash)");
        panelTombol.removeAll();
        MainFrame.tombolUtama(panelTombol, "Ekspor CSV", UITheme.GREEN, e -> ekspor());

        lblRingkasan.setFont(new Font("Arial", Font.BOLD, 13));
        lblRingkasan.setOpaque(true);
        lblRingkasan.setBackground(Color.WHITE);
        lblRingkasan.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Ringkasan Laporan (Sesuai Filter)"),
                BorderFactory.createEmptyBorder(4, 8, 6, 8)));

        remove(panelBawah);
        JPanel footerLaporan = new JPanel(new BorderLayout(0, 8));
        footerLaporan.add(lblRingkasan, BorderLayout.NORTH);
        footerLaporan.add(panelBawah, BorderLayout.SOUTH);
        add(footerLaporan, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        super.refresh();
        if (lblRingkasan == null) return;
        String tipeAktif = (String) cbTipe.getSelectedItem();
        double masuk = service.hitungTotal("MASUK", tipeAktif, hasil);
        double keluar = service.hitungTotal("KELUAR", tipeAktif, hasil);
        if (FormatHelper.FILTER_SEMUA_TIPE.equals(tipeAktif)) {
            lblRingkasan.setText("Masuk: " + FormatHelper.rupiah(masuk)
                    + "   |   Keluar: " + FormatHelper.rupiah(keluar)
                    + "   |   E-Money: " + FormatHelper.rupiah(service.hitungSaldo(FormatHelper.TIPE_EMONEY, hasil))
                    + "   |   Cash: " + FormatHelper.rupiah(service.hitungSaldo(FormatHelper.TIPE_CASH, hasil))
                    + "   |   Total: " + FormatHelper.rupiah(service.hitungSaldo(hasil)));
        } else {
            double transferNetto = service.hitungNettoTransfer(tipeAktif, hasil);
            lblRingkasan.setText("Filter " + tipeAktif
                    + "  ->  Masuk: " + FormatHelper.rupiah(masuk)
                    + "   |   Keluar: " + FormatHelper.rupiah(keluar)
                    + "   |   Transfer: " + FormatHelper.rupiah(transferNetto)
                    + "   |   Arus/Saldo " + tipeAktif + ": " + FormatHelper.rupiah(service.hitungSaldo(tipeAktif, hasil)));
        }
    }

    private void ekspor() {
        try {
            String tipeAktif = (String) cbTipe.getSelectedItem();
            String namaFile = "laporan.csv";
            if (FormatHelper.TIPE_EMONEY.equals(tipeAktif)) namaFile = "laporan_emoney.csv";
            else if (FormatHelper.TIPE_CASH.equals(tipeAktif)) namaFile = "laporan_cash.csv";
            service.eksporLaporan(namaFile, hasil);
            JOptionPane.showMessageDialog(this, "Laporan tersimpan di:\n" + new File(namaFile).getAbsolutePath());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Gagal ekspor: " + ex.getMessage());
        }
    }
}

class AnalisisPanel extends JPanel {
    private TransaksiService service;
    private JComboBox<String> cbTipe = new JComboBox<>(FormatHelper.FILTER_TIPE);
    private JComboBox<String> cbBulan = new JComboBox<>(FormatHelper.NAMA_BULAN);

    private JLabel lblMasuk = new JLabel(), lblKeluar = new JLabel();
    private JLabel lblRasio = new JLabel(), lblSisa = new JLabel();
    private JPanel panelBarKategori = new JPanel();
    private JTextArea txtKomentar = new JTextArea();

    public AnalisisPanel(TransaksiService service) {
        this.service = service;
        setLayout(new BorderLayout(0, 12));

        // Header + Filter Bulan & Tipe
        JLabel lblJudul = new JLabel("Analisis & Statistik Keuangan");
        lblJudul.setFont(new Font("Segoe UI", Font.BOLD, 16));
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbar.add(new JLabel("Filter:"));
        toolbar.add(cbTipe);
        toolbar.add(cbBulan);
        cbTipe.addActionListener(e -> refresh());
        cbBulan.addActionListener(e -> refresh());

        JPanel header = new JPanel(new BorderLayout());
        header.add(lblJudul, BorderLayout.WEST);
        header.add(toolbar, BorderLayout.EAST);

        // Baris 4 kartu statistik (gaya putih + TitledBorder)
        JPanel panelKartu = new JPanel(new GridLayout(1, 4, 10, 0));
        panelKartu.add(buatKartu("Total Pemasukan", lblMasuk));
        panelKartu.add(buatKartu("Total Pengeluaran", lblKeluar));
        panelKartu.add(buatKartu("Rasio Pengeluaran", lblRasio));
        panelKartu.add(buatKartu("Sisa / Tabungan", lblSisa));

        JPanel panelAtas = new JPanel(new BorderLayout(0, 10));
        panelAtas.add(header, BorderLayout.NORTH);
        panelAtas.add(panelKartu, BorderLayout.CENTER);
        add(panelAtas, BorderLayout.NORTH);

        // Tengah: Grafik batang horizontal per kategori pengeluaran
        panelBarKategori.setLayout(new BoxLayout(panelBarKategori, BoxLayout.Y_AXIS));
        panelBarKategori.setBackground(Color.WHITE);
        panelBarKategori.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane scrollBar = new JScrollPane(panelBarKategori);
        scrollBar.setBorder(BorderFactory.createTitledBorder("Rincian Pengeluaran per Kategori"));
        add(scrollBar, BorderLayout.CENTER);

        // Bawah: Komentar / Insight otomatis
        txtKomentar.setEditable(false);
        txtKomentar.setLineWrap(true);
        txtKomentar.setWrapStyleWord(true);
        txtKomentar.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtKomentar.setBackground(Color.WHITE);
        txtKomentar.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane scrollKomentar = new JScrollPane(txtKomentar);
        scrollKomentar.setPreferredSize(new Dimension(0, 155));
        scrollKomentar.setBorder(BorderFactory.createTitledBorder("Komentar & Evaluasi Otomatis"));
        add(scrollKomentar, BorderLayout.SOUTH);
    }

    private JPanel buatKartu(String judul, JLabel lblNilai) {
        JPanel kartu = new JPanel(new BorderLayout());
        kartu.setBackground(Color.WHITE);
        kartu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(judul),
                BorderFactory.createEmptyBorder(6, 10, 8, 10)));
        lblNilai.setFont(new Font("Arial", Font.BOLD, 17));
        kartu.add(lblNilai, BorderLayout.CENTER);
        return kartu;
    }

    public void refresh() {
        String filterTipe = (String) cbTipe.getSelectedItem();
        int bulan = cbBulan.getSelectedIndex();
        ArrayList<Transaksi> data = service.cariDanFilter("", bulan, filterTipe);

        double masuk = service.hitungTotal("MASUK", filterTipe, data);
        double keluar = service.hitungTotal("KELUAR", filterTipe, data);
        double sisa = masuk - keluar;
        double rasioKeluar = masuk > 0 ? (keluar / masuk) * 100.0 : (keluar > 0 ? 100.0 : 0.0);
        double rasioHemat = masuk > 0 ? (sisa / masuk) * 100.0 : 0.0;

        lblMasuk.setText(FormatHelper.rupiah(masuk));
        lblMasuk.setForeground(new Color(0, 128, 70));
        lblKeluar.setText(FormatHelper.rupiah(keluar));
        lblKeluar.setForeground(new Color(180, 40, 40));
        lblRasio.setText(String.format(Locale.US, "%.1f%%", rasioKeluar));
        lblRasio.setForeground(rasioKeluar > 80 ? new Color(180, 40, 40) : (rasioKeluar > 60 ? new Color(180, 110, 0) : new Color(0, 128, 70)));
        lblSisa.setText(FormatHelper.rupiah(sisa));
        lblSisa.setForeground(sisa < 0 ? new Color(180, 40, 40) : new Color(20, 90, 160));

        // Hitung & tampilkan bar chart per kategori pengeluaran
        panelBarKategori.removeAll();
        String namaTerboros = "-";
        double nominalTerboros = 0;

        for (Kategori k : service.getDaftarKategori()) {
            if (!k.getJenis().equals("KELUAR")) continue;
            double totalKat = 0;
            for (Transaksi t : data) {
                if (t.getJenis().equals("KELUAR") && t.getKategori().getId().equals(k.getId())) {
                    totalKat += t.getNominal();
                }
            }
            if (totalKat <= 0) continue;

            if (totalKat > nominalTerboros) {
                nominalTerboros = totalKat;
                namaTerboros = k.getNama();
            }

            double persen = keluar > 0 ? (totalKat / keluar) * 100.0 : 0;
            JPanel baris = new JPanel(new BorderLayout(10, 2));
            baris.setOpaque(false);
            baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

            JLabel lblInfo = new JLabel(k.getNama() + " — " + FormatHelper.rupiah(totalKat)
                    + String.format(Locale.US, " (%.1f%%)", persen));
            lblInfo.setFont(new Font("Segoe UI", Font.PLAIN, 12));

            JProgressBar bar = new JProgressBar(0, 100);
            bar.setValue((int) Math.round(persen));
            bar.setStringPainted(false);
            bar.setPreferredSize(new Dimension(0, 14));
            bar.setForeground(new Color(37, 99, 235));

            baris.add(lblInfo, BorderLayout.NORTH);
            baris.add(bar, BorderLayout.CENTER);
            panelBarKategori.add(baris);
            panelBarKategori.add(Box.createVerticalStrut(8));
        }

        if (panelBarKategori.getComponentCount() == 0) {
            JLabel kosong = new JLabel("Belum ada data pengeluaran pada filter ini.");
            kosong.setForeground(Color.GRAY);
            panelBarKategori.add(kosong);
        }
        panelBarKategori.revalidate();
        panelBarKategori.repaint();

        // Bangun komentar & evaluasi otomatis
        StringBuilder komentar = new StringBuilder();
        if (data.isEmpty()) {
            komentar.append("Belum ada transaksi pada filter ini. Tambahkan transaksi dulu biar sistem bisa menganalisis kondisi keuangan kamu.");
        } else {
            if (masuk == 0 && keluar > 0) {
                komentar.append("• Status: DEFISIT (belum ada pemasukan tercatat, tapi pengeluaran sudah ")
                        .append(FormatHelper.rupiah(keluar)).append(").\n");
            } else if (sisa < 0) {
                komentar.append("• Status: TEKOR — Pengeluaran kamu melebihi pemasukan sebesar ")
                        .append(FormatHelper.rupiah(Math.abs(sisa))).append(". Rem dulu jajan non-prioritas ya!\n");
            } else if (rasioKeluar <= 50) {
                komentar.append(String.format(Locale.US,
                        "• Status: SANGAT HEMAT — Baru terpakai %.1f%% dari pemasukan (sisa tabungan %.1f%%). Mantap, pertahanin!\n",
                        rasioKeluar, rasioHemat));
            } else if (rasioKeluar <= 80) {
                komentar.append(String.format(Locale.US,
                        "• Status: AMAN — Pengeluaran kamu di %.1f%% dari pemasukan. Masih ada ruang aman %.1f%% buat ditabung.\n",
                        rasioKeluar, rasioHemat));
            } else {
                komentar.append(String.format(Locale.US,
                        "• Status: WASPADA — Pengeluaran sudah tembus %.1f%% dari pemasukan. Sisanya tinggal tipis banget (%s).\n",
                        rasioKeluar, FormatHelper.rupiah(sisa)));
            }

            if (nominalTerboros > 0) {
                double porsiBoros = keluar > 0 ? (nominalTerboros / keluar) * 100.0 : 0;
                komentar.append(String.format(Locale.US,
                        "• Kategori Paling Besar: %s (%s / %.1f%% dari total pengeluaran).\n",
                        namaTerboros, FormatHelper.rupiah(nominalTerboros), porsiBoros));
            }

            if (FormatHelper.FILTER_SEMUA_TIPE.equals(filterTipe) && keluar > 0) {
                double keluarEmoney = service.hitungTotal("KELUAR", FormatHelper.TIPE_EMONEY, data);
                double keluarCash = service.hitungTotal("KELUAR", FormatHelper.TIPE_CASH, data);
                if (keluarEmoney > keluarCash) {
                    komentar.append("• Kebiasaan Dompet: Kamu lebih dominan belanja pakai E-MONEY (")
                            .append(FormatHelper.rupiah(keluarEmoney)).append(") dibanding CASH (")
                            .append(FormatHelper.rupiah(keluarCash)).append(").");
                } else if (keluarCash > keluarEmoney) {
                    komentar.append("• Kebiasaan Dompet: Kamu lebih dominan belanja pakai CASH (")
                            .append(FormatHelper.rupiah(keluarCash)).append(") dibanding E-MONEY (")
                            .append(FormatHelper.rupiah(keluarEmoney)).append(").");
                } else {
                    komentar.append("• Kebiasaan Dompet: Pengeluaran E-MONEY dan CASH kamu seimbang.");
                }
            }
        }
        txtKomentar.setText(komentar.toString());
    }
}

// ===== BAGIAN 5 - NAZWA AULIA SALSABILLAH : InvalidInputException, InputValidator, FormatHelper & UITheme =====
class InvalidInputException extends Exception { // custom exception untuk kesalahan input
    public InvalidInputException(String pesan) { super(pesan); }
}

class InputValidator {
    public static String cekTeks(String teks, String namaKolom) throws InvalidInputException {
        teks = teks.trim();
        if (teks.isEmpty()) throw new InvalidInputException(namaKolom + " tidak boleh kosong.");
        if (teks.contains(",")) throw new InvalidInputException(namaKolom + " tidak boleh mengandung tanda koma (,).");
        return teks;
    }

    public static String cekTipe(String tipe) throws InvalidInputException {
        if (tipe == null) throw new InvalidInputException("Pilih tipe keuangan (E-MONEY atau CASH).");
        String bersih = tipe.trim().toUpperCase();
        if (!bersih.equals(FormatHelper.TIPE_EMONEY) && !bersih.equals(FormatHelper.TIPE_CASH)) {
            throw new InvalidInputException("Tipe keuangan hanya boleh E-MONEY atau CASH.");
        }
        return bersih;
    }

    public static LocalDate cekTanggal(String teks) throws InvalidInputException {
        try {
            return LocalDate.parse(teks.trim());
        } catch (DateTimeParseException e) {
            throw new InvalidInputException("Format tanggal wajib YYYY-MM-DD, contoh 2026-11-01.");
        }
    }

    public static double cekNominal(String teks) throws InvalidInputException {
        double nominal;
        try {
            nominal = Double.parseDouble(teks.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Nominal harus berupa angka, contoh 25000.");
        }
        if (nominal <= 0 || Double.isNaN(nominal) || Double.isInfinite(nominal)) {
            throw new InvalidInputException("Nominal harus lebih besar dari 0.");
        }
        return nominal;
    }
}

class FormatHelper {
    public static final String TIPE_EMONEY = "E-MONEY";
    public static final String TIPE_CASH = "CASH";
    public static final String FILTER_SEMUA_TIPE = "Semua Tipe";
    public static final String[] PILIHAN_TIPE = {TIPE_EMONEY, TIPE_CASH};
    public static final String[] FILTER_TIPE = {FILTER_SEMUA_TIPE, TIPE_EMONEY, TIPE_CASH};
    public static final String[] NAMA_BULAN = {"Semua Bulan", "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"};

    public static String rupiah(double nilai) {
        String tanda = nilai < 0 ? "-" : "";
        return tanda + "Rp" + String.format(Locale.US, "%,.0f", Math.abs(nilai)).replace(",", ".");
    }

    public static String angkaInput(double nilai) {
        if (nilai == Math.rint(nilai)) return String.format(Locale.US, "%.0f", nilai);
        return String.valueOf(nilai);
    }
}

// Palet warna & styling khusus tabel agar rapi tanpa mengubah tema Metal pada kartu saldo
class UITheme {
    public static final Color ROW_ALT = new Color(249, 250, 252);
    public static final Color ROW_SELECT = new Color(224, 236, 255);
    public static final Color BORDER = new Color(218, 224, 232);
    public static final Color PRIMARY = new Color(37, 99, 235);
    public static final Color GREEN = new Color(22, 130, 76);
    public static final Color RED = new Color(190, 46, 46);
    public static final Color TEXT_DARK = new Color(30, 41, 59);
    public static final Color TEXT_MUTED = new Color(100, 116, 139);

    public static void rapikanTabelTransaksi(JTable tabel) {
        gayaDasarTabel(tabel);
        TableColumnModel col = tabel.getColumnModel();
        col.getColumn(0).setPreferredWidth(105); // Tanggal
        col.getColumn(1).setPreferredWidth(260); // Keterangan
        col.getColumn(2).setPreferredWidth(120); // Kategori
        col.getColumn(3).setPreferredWidth(115); // Tipe
        col.getColumn(4).setPreferredWidth(125); // Nominal
        col.getColumn(5).setPreferredWidth(95);  // Jenis

        col.getColumn(0).setCellRenderer(buatRenderer(SwingConstants.CENTER, false));
        col.getColumn(1).setCellRenderer(buatRenderer(SwingConstants.LEFT, false));
        col.getColumn(2).setCellRenderer(buatRenderer(SwingConstants.LEFT, false));
        col.getColumn(3).setCellRenderer(buatRenderer(SwingConstants.CENTER, false));
        col.getColumn(4).setCellRenderer(buatRenderer(SwingConstants.RIGHT, false));
        col.getColumn(5).setCellRenderer(buatRenderer(SwingConstants.CENTER, true));
    }

    public static void rapikanTabelKategori(JTable tabel) {
        gayaDasarTabel(tabel);
        TableColumnModel col = tabel.getColumnModel();
        col.getColumn(0).setPreferredWidth(85);  // ID
        col.getColumn(1).setPreferredWidth(240); // Nama
        col.getColumn(2).setPreferredWidth(95);  // Jenis
        col.getColumn(3).setPreferredWidth(140); // Total E-Money
        col.getColumn(4).setPreferredWidth(140); // Total Cash

        col.getColumn(0).setCellRenderer(buatRenderer(SwingConstants.CENTER, false));
        col.getColumn(1).setCellRenderer(buatRenderer(SwingConstants.LEFT, false));
        col.getColumn(2).setCellRenderer(buatRenderer(SwingConstants.CENTER, true));
        col.getColumn(3).setCellRenderer(buatRenderer(SwingConstants.RIGHT, false));
        col.getColumn(4).setCellRenderer(buatRenderer(SwingConstants.RIGHT, false));
    }

    private static void gayaDasarTabel(JTable tabel) {
        tabel.setRowHeight(28);
        tabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tabel.setShowVerticalLines(false);
        tabel.setGridColor(new Color(235, 239, 244));
        tabel.setSelectionBackground(ROW_SELECT);
        tabel.setSelectionForeground(TEXT_DARK);
        tabel.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabel.getTableHeader().setPreferredSize(new Dimension(0, 32));
        tabel.getTableHeader().setReorderingAllowed(false);
    }

    private static DefaultTableCellRenderer buatRenderer(int align, boolean warnaiJenis) {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(align);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                if (isSelected) {
                    setBackground(ROW_SELECT);
                    setForeground(TEXT_DARK);
                } else {
                    setBackground(row % 2 == 0 ? Color.WHITE : ROW_ALT);
                    setForeground(TEXT_DARK);
                    if (warnaiJenis && value != null) {
                        String teks = value.toString();
                        setFont(getFont().deriveFont(Font.BOLD));
                        if (teks.equals("MASUK")) setForeground(GREEN);
                        else if (teks.equals("KELUAR")) setForeground(RED);
                        else if (teks.equals("TRANSFER")) setForeground(PRIMARY);
                    }
                }
                return this;
            }
        };
    }
}

// ===== BAGIAN 6 - RADIT RESTU JUNIARKO : main, abstract Transaksi, inheritance & polymorphism =====
public class MoneyStudent {
    public static void main(String[] args) {
        try {
            // Memakai tema default Metal agar kartu saldo tetap santai & serasi
            TransaksiService service = new TransaksiService();
            new MainFrame(service).setVisible(true);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Gagal membuka data CSV: " + e.getMessage());
        }
    }
}

abstract class Transaksi {
    private final String id;
    private LocalDate tanggal;
    private String keterangan;
    private double nominal;
    private Kategori kategori;
    private String tipe;

    public Transaksi(String id, LocalDate tanggal, String keterangan, double nominal, Kategori kategori, String tipe) {
        this.id = id;
        this.tanggal = tanggal;
        this.keterangan = keterangan;
        this.nominal = nominal;
        this.kategori = kategori;
        this.tipe = tipe;
    }

    public String getId() { return id; }
    public LocalDate getTanggal() { return tanggal; }
    public String getKeterangan() { return keterangan; }
    public double getNominal() { return nominal; }
    public Kategori getKategori() { return kategori; }
    public String getTipe() { return tipe; }
    public String getTipeTujuan() { return "-"; }
    public String getLabelTipe() { return tipe; }
    public boolean melibatkanTipe(String target) { return tipe.equals(target); }

    public abstract String getJenis();
    public abstract double hitungDampakSaldo();
    public abstract double hitungDampakSaldo(String targetTipe);
}

class Pemasukan extends Transaksi {
    public Pemasukan(String id, LocalDate tanggal, String keterangan, double nominal, Kategori kategori, String tipe) {
        super(id, tanggal, keterangan, nominal, kategori, tipe);
    }
    @Override public String getJenis() { return "MASUK"; }
    @Override public double hitungDampakSaldo() { return getNominal(); }
    @Override public double hitungDampakSaldo(String targetTipe) {
        return getTipe().equals(targetTipe) ? getNominal() : 0;
    }
}

class Pengeluaran extends Transaksi {
    public Pengeluaran(String id, LocalDate tanggal, String keterangan, double nominal, Kategori kategori, String tipe) {
        super(id, tanggal, keterangan, nominal, kategori, tipe);
    }
    @Override public String getJenis() { return "KELUAR"; }
    @Override public double hitungDampakSaldo() { return -getNominal(); }
    @Override public double hitungDampakSaldo(String targetTipe) {
        return getTipe().equals(targetTipe) ? -getNominal() : 0;
    }
}

class Transfer extends Transaksi {
    private String tipeTujuan;

    public Transfer(String id, LocalDate tanggal, String keterangan, double nominal, String tipeAsal, String tipeTujuan) {
        super(id, tanggal, keterangan, nominal, Kategori.TRANSFER, tipeAsal);
        this.tipeTujuan = tipeTujuan;
    }

    @Override public String getTipeTujuan() { return tipeTujuan; }
    @Override public String getLabelTipe() { return getTipe() + " -> " + tipeTujuan; }
    @Override public boolean melibatkanTipe(String target) {
        return getTipe().equals(target) || tipeTujuan.equals(target);
    }
    @Override public String getJenis() { return "TRANSFER"; }
    @Override public double hitungDampakSaldo() { return 0; }
    @Override public double hitungDampakSaldo(String targetTipe) {
        if (getTipe().equals(targetTipe)) return -getNominal();
        if (tipeTujuan.equals(targetTipe)) return getNominal();
        return 0;
    }
}