package produk;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class DataProduk {
    private DataProduk() {
    }
    private static final TingkatKebutuhan E = TingkatKebutuhan.ESSENTIAL;
    private static final TingkatKebutuhan N = TingkatKebutuhan.NON_ESSENTIAL;
    private static final TingkatKebutuhan L = TingkatKebutuhan.LUXURY;

    private static final ProductStorage DEFAULT_STORAGE = new ProductStorage();
    private static final List<String> DAFTAR_KATEGORI = Collections.unmodifiableList(
            Arrays.asList("Pangan", "Kesehatan", "Rumah Tangga", "Elektronik", "Hiburan"));

    // Mengembalikan katalog lengkap: 15 produk bawaan + produk tambahan yang tersimpan permanen.
    public static List<Product> getKatalog() {
        return getKatalog(DEFAULT_STORAGE);
    }

    // Versi dengan ProductStorage khusus (memudahkan pengujian tanpa mengubah file utama).
    public static List<Product> getKatalog(ProductStorage storage) {
        List<Product> katalog = getKatalogBawaan();
        if (storage == null) {
            return katalog;
        }

        try {
            List<Product> produkTambahan = storage.muatProduk();
            for (Product p : produkTambahan) {
                if (!apakahNamaTerdaftar(katalog, p.getNamaProduk())) {
                    katalog.add(p);
                } else {
                    System.err.println("[!] Peringatan: Produk tambahan \"" + p.getNamaProduk()
                            + "\" dilewati karena namanya sudah terdaftar di katalog.");
                }
            }
        } catch (IOException e) {
            System.err.println("[!] Peringatan: Gagal membaca produk tambahan dari penyimpanan lokal ("
                    + e.getMessage() + "). Hanya produk bawaan yang dimuat.");
        }

        return katalog;
    }

    // Mengembalikan 15 produk bawaan asli (polymorphism: List<Product>).
    public static List<Product> getKatalogBawaan() {
        List<Product> katalog = new ArrayList<>();

        // Pangan
        katalog.add(new ProdukPangan("Beras", 15000, 0, 30, 5, E));
        katalog.add(new ProdukPangan("Garam Beryodium Halus", 6000, 0, 30, 5, E));
        katalog.add(new ProdukPangan("Telur Ayam", 24000, 0, 20, 5, E));

        // Kesehatan
        katalog.add(new ProdukKesehatan("Pembalut", 20000, 0.11, 20, 5, E));
        katalog.add(new ProdukKesehatan("Vitamin C", 30000, 0.11, 30, 2, N));
        katalog.add(new ProdukKesehatan("Masker", 20000, 0.11, 10, 3, N));

        // Rumah Tangga
        katalog.add(new ProdukRumahTangga("Sabun Mandi", 5000, 0.11, 30, 5, E));
        katalog.add(new ProdukRumahTangga("Sampo", 22000, 0.11, 15, 4, E));
        katalog.add(new ProdukRumahTangga("Deterjen", 20000, 0.11, 12, 4, E));

        // Elektronik
        katalog.add(new ProdukElektronik("Xiaomi Pad 7 (8GB/256GB)", 5499000, 0.11, 15, 3, N));
        katalog.add(new ProdukElektronik("Xiaomi 14T (12GB/512GB)", 6999000, 0.11, 30, 5, E));
        katalog.add(new ProdukElektronik("Lenovo IdeaPad Slim 5 14ABR8 (Ryzen 7 7730U/16GB/512GB)", 10999000, 0.11, 25, 5, E));

        // Hiburan
        katalog.add(new ProdukHiburan("Netflix Paket Premium", 186000, 0.11, 15, 1, N));
        katalog.add(new ProdukHiburan("Tiket Dufan Premium / Fast Trax", 1250000, 0.11, 1, 1, N));
        katalog.add(new ProdukHiburan("Tiket Bioskop", 40000, 0.11, 2, 2, N));

        return katalog;
    }

    public static List<String> getDaftarKategori() {
        return DAFTAR_KATEGORI;
    }

    // Membuat objek subclass Product sesuai kategori yang sudah ada.
    public static Product buatProduk(String kategori, String namaProduk, double harga,
                                     double tarifAcuan, int frekuensiPenggunaan,
                                     int skorUrgensi, TingkatKebutuhan tingkatKebutuhan) {
        if (kategori == null || kategori.trim().isEmpty()) {
            throw new IllegalArgumentException("Kategori produk tidak boleh kosong.");
        }
        String k = kategori.trim();
        if (k.equalsIgnoreCase("Pangan")) {
            return new ProdukPangan(namaProduk, harga, tarifAcuan, frekuensiPenggunaan, skorUrgensi, tingkatKebutuhan);
        }
        if (k.equalsIgnoreCase("Kesehatan")) {
            return new ProdukKesehatan(namaProduk, harga, tarifAcuan, frekuensiPenggunaan, skorUrgensi, tingkatKebutuhan);
        }
        if (k.equalsIgnoreCase("Rumah Tangga")) {
            return new ProdukRumahTangga(namaProduk, harga, tarifAcuan, frekuensiPenggunaan, skorUrgensi, tingkatKebutuhan);
        }
        if (k.equalsIgnoreCase("Elektronik")) {
            return new ProdukElektronik(namaProduk, harga, tarifAcuan, frekuensiPenggunaan, skorUrgensi, tingkatKebutuhan);
        }
        if (k.equalsIgnoreCase("Hiburan")) {
            return new ProdukHiburan(namaProduk, harga, tarifAcuan, frekuensiPenggunaan, skorUrgensi, tingkatKebutuhan);
        }
        throw new IllegalArgumentException("Kategori produk tidak dikenali: " + kategori);
    }

    // Membuat salinan objek produk dengan harga disesuaikan untuk simulasi
    // tanpa mengubah data asli produk di katalog.
    public static Product salinDenganHarga(Product produkAsal, double hargaBaru) {
        if (produkAsal == null) {
            throw new IllegalArgumentException("Produk asal tidak boleh null.");
        }
        return buatProduk(
                produkAsal.getKategori(),
                produkAsal.getNamaProduk(),
                hargaBaru,
                produkAsal.getTarifAcuan(),
                produkAsal.getFrekuensiPenggunaan(),
                produkAsal.getSkorUrgensi(),
                produkAsal.getTingkatKebutuhan());
    }

    // Memeriksa apakah nama produk sudah ada di katalog (tidak peka huruf besar/kecil).
    public static boolean apakahNamaTerdaftar(List<Product> katalog, String namaProduk) {
        if (katalog == null || namaProduk == null) {
            return false;
        }
        String target = namaProduk.trim();
        for (Product p : katalog) {
            if (p != null && p.getNamaProduk().trim().equalsIgnoreCase(target)) {
                return true;
            }
        }
        return false;
    }

    // Menyimpan produk baru ke file permanen terlebih dahulu, baru menambahkannya ke katalog memori.
    public static void tambahProdukPermanen(List<Product> katalog, Product produkBaru) throws IOException {
        tambahProdukPermanen(katalog, produkBaru, DEFAULT_STORAGE);
    }

    public static void tambahProdukPermanen(List<Product> katalog, Product produkBaru,
                                            ProductStorage storage) throws IOException {
        if (katalog == null) {
            throw new IllegalArgumentException("Katalog tidak boleh null.");
        }
        if (produkBaru == null) {
            throw new IllegalArgumentException("Produk baru tidak boleh null.");
        }
        if (storage == null) {
            throw new IllegalArgumentException("Penyimpanan produk tidak boleh null.");
        }
        if (apakahNamaTerdaftar(katalog, produkBaru.getNamaProduk())) {
            throw new IllegalArgumentException(
                    "Produk dengan nama \"" + produkBaru.getNamaProduk() + "\" sudah terdaftar.");
        }

        // Simpan permanen terlebih dahulu. Jika gagal (IOException), katalog tidak berubah.
        storage.simpanProduk(produkBaru);
        katalog.add(produkBaru);
    }
}
