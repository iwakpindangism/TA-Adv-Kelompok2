package app;

import evaluasi.IncomeGroup;
import evaluasi.PriorityEvaluator;
import produk.DataProduk;
import produk.Product;
import produk.TingkatKebutuhan;
import simulasi.HasilSimulasi;
import simulasi.Menampilkan;
import simulasi.SimulationHistory;
import simulasi.TaxSimulator;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

// Program utama TaxFair (Tax Fairness Simulator).
// Catatan: exception handling dipusatkan di bacaAngka() dan blok try-catch pada alur simulasi.
public class Main {

    private Main() {
    }

    private static final Scanner INPUT = new Scanner(System.in);
    private static final List<Product> KATALOG = DataProduk.getKatalog();
    private static final List<IncomeGroup> KELOMPOK = IncomeGroup.getDaftarKelompok();
    private static final TaxSimulator SIMULATOR = new TaxSimulator();
    private static final SimulationHistory RIWAYAT = new SimulationHistory();

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("   TaxFair - Tax Fairness Simulator");
        System.out.println("   Simulasi akademis, bukan penentu tarif pajak resmi.");
        System.out.println("==================================================");

        boolean berjalan = true;
        while (berjalan) {
            tampilkanMenu();
            int pilihan = bacaAngka("Pilih menu (1-4): ", 1, 4);
            switch (pilihan) {
                case 1: inputProduk(); break;
                case 2: menuRiwayat(); break;
                case 3: tambahProdukBaru(); break;
                case 4: berjalan = false; break;
                default: break;
            }
        }

        System.out.println("Terima kasih telah menggunakan TaxFair.");
        System.out.println("Riwayat simulasi tidak disimpan setelah program ditutup.");
        INPUT.close();
    }

    private static void tampilkanMenu() {
        System.out.println("\n==================================================");
        System.out.println("                   MENU UTAMA");
        System.out.println("==================================================");
        System.out.println("1. Simulasi Pajak");
        System.out.println("2. Riwayat Simulasi");
        System.out.println("3. Tambah Produk Baru");
        System.out.println("4. Keluar");
        System.out.println("==================================================");
    }

    // Alur simulasi: pilih kategori -> produk -> kelompok pendapatan -> hitung -> tampilkan.
    private static void inputProduk() {
        while (true) {
            List<String> kategori = ambilKategori();

            System.out.println("\n--- PILIH KATEGORI ---");
            for (int i = 0; i < kategori.size(); i++) {
                System.out.println((i + 1) + ". " + kategori.get(i));
            }
            System.out.println("0. Kembali ke menu utama");
            int idxKategori = bacaAngka("Pilih kategori: ", 0, kategori.size());
            if (idxKategori == 0) {
                return;
            }

            Product produk = pilihProduk(kategori.get(idxKategori - 1));
            if (produk == null) {
                continue;   // pengguna memilih kembali, ulangi dari kategori
            }

            IncomeGroup kelompok = inputPendapatan();
            if (kelompok == null) {
                continue;
            }

            boolean sukses = jalankanSimulasi(produk, kelompok);
            if (!sukses) {
                continue;
            }

            System.out.println();
            int lanjut = bacaAngka("1 = Ulangi simulasi, 0 = Kembali ke menu utama: ", 0, 1);
            if (lanjut == 0) {
                return;
            }
        }
    }

    // Kategori unik sesuai urutan kemunculan di katalog.
    private static List<String> ambilKategori() {
        Set<String> unik = new LinkedHashSet<>();
        for (Product p : KATALOG) {
            unik.add(p.getKategori());   // polymorphism: getKategori() dari tipe Product
        }
        return new ArrayList<>(unik);
    }

    // Mengembalikan produk siap simulasi (termasuk opsi tambah produk baru atau penyesuaian harga).
    // Mengembalikan null jika pengguna memilih kembali ke daftar kategori.
    private static Product pilihProduk(String kategoriDipilih) {
        while (true) {
            List<Product> daftar = new ArrayList<>();
            for (Product p : KATALOG) {
                if (p.getKategori().equals(kategoriDipilih)) {
                    daftar.add(p);
                }
            }

            int opsiTambahBaru = daftar.size() + 1;

            System.out.println("\n--- PRODUK KATEGORI " + kategoriDipilih.toUpperCase() + " ---");
            for (int i = 0; i < daftar.size(); i++) {
                Product p = daftar.get(i);
                System.out.println((i + 1) + ". " + p.getNamaProduk()
                        + " (" + HasilSimulasi.rupiah(p.getHarga()) + ")");
            }
            System.out.println(opsiTambahBaru + ". Tambah produk baru di kategori " + kategoriDipilih);
            System.out.println("0. Kembali");

            int idx = bacaAngka("Pilih produk: ", 0, opsiTambahBaru);
            if (idx == 0) {
                return null;
            }
            if (idx == opsiTambahBaru) {
                Product produkBaru = tambahProdukSaatSimulasi(kategoriDipilih);
                if (produkBaru != null) {
                    return produkBaru;
                }
                continue;
            }

            Product produkDipilih = daftar.get(idx - 1);
            Product produkSiapSimulasi = sesuaikanHargaProduk(produkDipilih);
            if (produkSiapSimulasi != null) {
                return produkSiapSimulasi;
            }
        }
    }

    // Memberi opsi memakai harga bawaan katalog atau menyesuaikan harga sesuai wilayah.
    // Perubahan harga hanya berlaku pada simulasi ini dan tidak mengubah harga asli di katalog.
    private static Product sesuaikanHargaProduk(Product produkDipilih) {
        System.out.println("\nProduk dipilih: " + produkDipilih.getNamaProduk()
                + " (" + HasilSimulasi.rupiah(produkDipilih.getHarga()) + ")");
        System.out.println("1. Gunakan harga katalog (" + HasilSimulasi.rupiah(produkDipilih.getHarga()) + ")");
        System.out.println("2. Ubah harga sesuai wilayah");
        System.out.println("0. Kembali");

        int opsi = bacaAngka("Pilih opsi harga: ", 0, 2);
        if (opsi == 0) {
            return null;
        }
        if (opsi == 1) {
            return produkDipilih;
        }

        double hargaBaru = bacaDesimal(
                "Masukkan harga baru sesuai wilayah (Rp, tidak negatif): ",
                0,
                Double.MAX_VALUE,
                "Harga tidak boleh negatif.");

        Product produkDisesuaikan = DataProduk.salinDenganHarga(produkDipilih, hargaBaru);
        System.out.println("Harga untuk simulasi ini disesuaikan menjadi "
                + HasilSimulasi.rupiah(produkDisesuaikan.getHarga())
                + " (harga asli di katalog tetap "
                + HasilSimulasi.rupiah(produkDipilih.getHarga()) + ").");
        return produkDisesuaikan;
    }

    // Menambahkan produk baru langsung dalam kategori yang sedang dipilih saat simulasi.
    private static Product tambahProdukSaatSimulasi(String kategoriDipilih) {
        System.out.println("\n--- TAMBAH PRODUK BARU (KATEGORI " + kategoriDipilih.toUpperCase() + ") ---");

        String namaProduk = bacaNamaProdukBaru();
        if (namaProduk == null) {
            System.out.println("Penambahan produk dibatalkan.");
            return null;
        }

        return lengkapiDanSimpanProduk(namaProduk, kategoriDipilih);
    }

    // Pengguna memilih kelompok pendapatan dari daftar. Mengembalikan null jika kembali.
    private static IncomeGroup inputPendapatan() {
        System.out.println("\n--- PILIH KELOMPOK PENDAPATAN ---");
        for (int i = 0; i < KELOMPOK.size(); i++) {
            System.out.println((i + 1) + ". " + KELOMPOK.get(i).getLabelMenu());
        }
        System.out.println("0. Kembali");

        int idx = bacaAngka("Pilih kelompok: ", 0, KELOMPOK.size());
        return idx == 0 ? null : KELOMPOK.get(idx - 1);
    }

    // Menjalankan evaluasi prioritas dan simulasi pajak, lalu menampilkan hasil.
    // Mengembalikan false jika terjadi error validasi.
    private static boolean jalankanSimulasi(Product produk, IncomeGroup kelompok) {
        try {
            PriorityEvaluator evaluator = new PriorityEvaluator(
                    produk.getSkorUrgensi(), produk.getFrekuensiPenggunaan());

            HasilSimulasi hasil = SIMULATOR.jalankanSimulasi(
                    produk, evaluator.getKategoriPrioritas(), kelompok.getNamaKelompok());

            tampilkanHasil(evaluator, hasil);
            RIWAYAT.tambahRiwayat(hasil);
            return true;
        } catch (IllegalArgumentException e) {
            System.out.println("[!] Simulasi gagal: " + e.getMessage());
            return false;
        }
    }

    // Menampilkan skor prioritas dan perbandingan pajak sebelum & sesudah simulasi.
    private static void tampilkanHasil(PriorityEvaluator evaluator, HasilSimulasi hasil) {
        System.out.println();
        System.out.printf("Skor prioritas produk: %.1f (%s)%n",
                evaluator.getSkorPrioritas(), evaluator.getKategoriPrioritas().getLabel());
        Menampilkan tampilanHasil = hasil;
        tampilanHasil.tampilkan();
    }

    private static void menuRiwayat() {
        while (true) {
            System.out.println("\n--- RIWAYAT SIMULASI ---");
            System.out.println("1. Tampilkan riwayat");
            System.out.println("2. Hapus riwayat");
            System.out.println("0. Kembali ke menu utama");

            int pilihan = bacaAngka("Pilih: ", 0, 2);
            switch (pilihan) {
                case 0:
                    return;
                case 1:
                    RIWAYAT.tampilkan();
                    break;
                case 2:
                    hapusRiwayatDenganKonfirmasi();
                    break;
                default:
                    break;
            }
        }
    }

    private static void hapusRiwayatDenganKonfirmasi() {
        if (RIWAYAT.getJumlah() == 0) {
            System.out.println("Riwayat masih kosong.");
            return;
        }
        int yakin = bacaAngka("Hapus " + RIWAYAT.getJumlah() + " riwayat? (1 = Ya, 0 = Tidak): ", 0, 1);
        if (yakin == 1) {
            RIWAYAT.hapusRiwayat();
            System.out.println("Riwayat berhasil dihapus.");
        } else {
            System.out.println("Penghapusan dibatalkan.");
        }
    }

    // Membaca bilangan bulat dalam rentang [min, max]. Terus meminta input ulang
    // jika berupa teks, di luar rentang, atau kosong, tanpa menghentikan program.
    private static int bacaAngka(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            if (!INPUT.hasNextLine()) {
                // Input ditutup (mis. Ctrl+D): akhiri program dengan rapi.
                System.out.println("\nInput ditutup. Program dihentikan.");
                System.exit(0);
            }
            String teks = INPUT.nextLine().trim();
            try {
                int angka = Integer.parseInt(teks);
                if (angka < min || angka > max) {
                    throw new IllegalArgumentException(
                            "Pilihan harus antara " + min + " dan " + max + ".");
                }
                return angka;
            } catch (NumberFormatException e) {
                System.out.println("[!] Input harus berupa angka bulat, bukan \"" + teks + "\". Coba lagi.");
            } catch (IllegalArgumentException e) {
                System.out.println("[!] " + e.getMessage() + " Coba lagi.");
            }
        }
    }

    // Alur penambahan produk baru secara permanen ke katalog dan file CSV.
    private static void tambahProdukBaru() {
        System.out.println("\n--- TAMBAH PRODUK BARU ---");

        String namaProduk = bacaNamaProdukBaru();
        if (namaProduk == null) {
            System.out.println("Penambahan produk dibatalkan.");
            return;
        }

        String kategori = pilihKategoriBaru();
        if (kategori == null) {
            System.out.println("Penambahan produk dibatalkan.");
            return;
        }

        lengkapiDanSimpanProduk(namaProduk, kategori);
    }

    // Melengkapi data produk baru, memvalidasi lewat class Product, lalu menyimpannya permanen.
    private static Product lengkapiDanSimpanProduk(String namaProduk, String kategori) {
        double harga = bacaDesimal(
                "Harga produk sesuai wilayah (Rp, tidak negatif): ",
                0,
                Double.MAX_VALUE,
                "Harga tidak boleh negatif.");

        double tarifAcuan = bacaDesimal(
                "Tarif acuan (desimal 0 - 1, contoh 0.12 untuk 12%): ",
                0,
                1,
                "Tarif acuan harus berada di antara 0 dan 1.");

        int frekuensi = bacaAngkaMinimal(
                "Frekuensi penggunaan (kali per bulan, minimal 0): ",
                0,
                "Frekuensi penggunaan tidak boleh negatif.");

        int skorUrgensi = bacaAngka("Skor urgensi (1-5): ", 1, 5);

        TingkatKebutuhan tingkatKebutuhan = pilihTingkatKebutuhan();
        if (tingkatKebutuhan == null) {
            System.out.println("Penambahan produk dibatalkan.");
            return null;
        }

        try {
            Product produkBaru = DataProduk.buatProduk(
                    kategori,
                    namaProduk,
                    harga,
                    tarifAcuan,
                    frekuensi,
                    skorUrgensi,
                    tingkatKebutuhan);

            DataProduk.tambahProdukPermanen(KATALOG, produkBaru);
            System.out.println("\nProduk baru berhasil ditambahkan dan disimpan secara permanen:");
            System.out.println(produkBaru);
            return produkBaru;
        } catch (IllegalArgumentException e) {
            System.out.println("[!] Produk gagal ditambahkan: " + e.getMessage());
            return null;
        } catch (IOException e) {
            System.out.println("[!] Gagal menyimpan produk ke file penyimpanan: " + e.getMessage());
            System.out.println("[!] Produk tidak ditambahkan ke katalog.");
            return null;
        }
    }

    // Membaca nama produk baru yang tidak kosong dan belum terdaftar. Mengembalikan null jika batal.
    private static String bacaNamaProdukBaru() {
        while (true) {
            System.out.print("Nama produk (ketik 0 untuk kembali): ");
            if (!INPUT.hasNextLine()) {
                System.out.println("\nInput ditutup. Program dihentikan.");
                System.exit(0);
            }
            String teks = INPUT.nextLine().trim();
            if (teks.equals("0")) {
                return null;
            }
            if (teks.isEmpty()) {
                System.out.println("[!] Nama produk tidak boleh kosong. Coba lagi.");
                continue;
            }
            if (DataProduk.apakahNamaTerdaftar(KATALOG, teks)) {
                System.out.println("[!] Produk dengan nama \"" + teks + "\" sudah terdaftar. Coba lagi.");
                continue;
            }
            return teks;
        }
    }

    private static String pilihKategoriBaru() {
        List<String> daftarKategori = DataProduk.getDaftarKategori();
        System.out.println("\n--- PILIH KATEGORI PRODUK ---");
        for (int i = 0; i < daftarKategori.size(); i++) {
            System.out.println((i + 1) + ". " + daftarKategori.get(i));
        }
        System.out.println("0. Batal");

        int idx = bacaAngka("Pilih kategori: ", 0, daftarKategori.size());
        return idx == 0 ? null : daftarKategori.get(idx - 1);
    }

    private static TingkatKebutuhan pilihTingkatKebutuhan() {
        TingkatKebutuhan[] daftar = TingkatKebutuhan.values();
        System.out.println("\n--- PILIH TINGKAT KEBUTUHAN ---");
        for (int i = 0; i < daftar.length; i++) {
            System.out.println((i + 1) + ". " + daftar[i]);
        }
        System.out.println("0. Batal");

        int idx = bacaAngka("Pilih tingkat kebutuhan: ", 0, daftar.length);
        return idx == 0 ? null : daftar[idx - 1];
    }

    private static double bacaDesimal(String prompt, double min, double max, String pesanRentang) {
        while (true) {
            System.out.print(prompt);
            if (!INPUT.hasNextLine()) {
                System.out.println("\nInput ditutup. Program dihentikan.");
                System.exit(0);
            }
            String teks = INPUT.nextLine().trim();
            if (teks.isEmpty()) {
                System.out.println("[!] Input tidak boleh kosong. Coba lagi.");
                continue;
            }
            try {
                double angka = Double.parseDouble(teks);
                if (!Double.isFinite(angka)) {
                    throw new NumberFormatException("Bukan angka terbatas");
                }
                if (angka < min || angka > max) {
                    throw new IllegalArgumentException(pesanRentang);
                }
                return angka;
            } catch (NumberFormatException e) {
                System.out.println("[!] Input harus berupa angka (gunakan titik untuk desimal), bukan \""
                        + teks + "\". Coba lagi.");
            } catch (IllegalArgumentException e) {
                System.out.println("[!] " + e.getMessage() + " Coba lagi.");
            }
        }
    }

    private static int bacaAngkaMinimal(String prompt, int min, String pesanError) {
        while (true) {
            System.out.print(prompt);
            if (!INPUT.hasNextLine()) {
                System.out.println("\nInput ditutup. Program dihentikan.");
                System.exit(0);
            }
            String teks = INPUT.nextLine().trim();
            try {
                int angka = Integer.parseInt(teks);
                if (angka < min) {
                    throw new IllegalArgumentException(pesanError);
                }
                return angka;
            } catch (NumberFormatException e) {
                System.out.println("[!] Input harus berupa angka bulat, bukan \"" + teks + "\". Coba lagi.");
            } catch (IllegalArgumentException e) {
                System.out.println("[!] " + e.getMessage() + " Coba lagi.");
            }
        }
    }
}
