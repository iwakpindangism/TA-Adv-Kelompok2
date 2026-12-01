package produk;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Mengelola penyimpanan permanen produk tambahan pada file CSV lokal.
public class ProductStorage {

    public static final Path DEFAULT_FILE_PATH = Paths.get("data", "produk_tambahan.csv");
    private static final String HEADER =
            "namaProduk,kategori,harga,tarifAcuan,frekuensiPenggunaan,skorUrgensi,tingkatKebutuhan";
    private static final int JUMLAH_KOLOM = 7;

    private final Path filePath;

    public ProductStorage() {
        this(DEFAULT_FILE_PATH);
    }

    public ProductStorage(Path filePath) {
        if (filePath == null) {
            throw new IllegalArgumentException("Path file penyimpanan tidak boleh null.");
        }
        this.filePath = filePath;
    }

    public Path getFilePath() {
        return filePath;
    }

    // Membaca seluruh produk tambahan dari file CSV. Mengembalikan list kosong jika file belum ada.
    public List<Product> muatProduk() throws IOException {
        List<Product> hasil = new ArrayList<>();
        if (!Files.exists(filePath)) {
            return hasil;
        }
        if (Files.isDirectory(filePath)) {
            throw new IOException("Path penyimpanan produk adalah direktori, bukan file: " + filePath);
        }

        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String baris;
            int nomorBaris = 0;
            boolean headerSudahDicek = false;

            while ((baris = reader.readLine()) != null) {
                nomorBaris++;
                if (nomorBaris == 1 && baris.startsWith("\uFEFF")) {
                    baris = baris.substring(1);
                }
                if (baris.trim().isEmpty()) {
                    continue;
                }
                if (!headerSudahDicek) {
                    headerSudahDicek = true;
                    if (baris.trim().equalsIgnoreCase(HEADER)) {
                        continue;
                    }
                }

                try {
                    Product produk = parseProdukDariCsv(baris);
                    hasil.add(produk);
                } catch (IllegalArgumentException e) {
                    System.err.println("[!] Peringatan: Baris ke-" + nomorBaris
                            + " pada " + filePath + " tidak valid dan dilewati (" + e.getMessage() + ").");
                }
            }
        }

        return hasil;
    }

    // Menyimpan satu produk baru secara permanen ke file CSV.
    // Melempar IOException jika proses penulisan ke file gagal.
    public void simpanProduk(Product produk) throws IOException {
        if (produk == null) {
            throw new IllegalArgumentException("Produk tidak boleh null.");
        }
        String nama = produk.getNamaProduk();
        if (nama.contains("\n") || nama.contains("\r")) {
            throw new IllegalArgumentException("Nama produk tidak boleh mengandung baris baru.");
        }
        if (Files.isDirectory(filePath)) {
            throw new IOException("Path penyimpanan produk adalah direktori, bukan file: " + filePath);
        }

        String barisCsv = formatBarisCsv(produk);

        Path parent = filePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        boolean fileAda = Files.exists(filePath);
        boolean perluHeader = !fileAda || Files.size(filePath) == 0;

        if (perluHeader) {
            try (BufferedWriter writer = Files.newBufferedWriter(
                    filePath,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.TRUNCATE_EXISTING)) {
                writer.write(HEADER);
                writer.newLine();
                writer.write(barisCsv);
                writer.newLine();
                writer.flush();
            }
        } else {
            boolean butuhBarisBaru = !diakhiriBarisBaru(filePath);
            try (BufferedWriter writer = Files.newBufferedWriter(
                    filePath,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.APPEND)) {
                if (butuhBarisBaru) {
                    writer.newLine();
                }
                writer.write(barisCsv);
                writer.newLine();
                writer.flush();
            }
        }
    }

    private static boolean diakhiriBarisBaru(Path path) throws IOException {
        long ukuran = Files.size(path);
        if (ukuran == 0) {
            return true;
        }
        try (SeekableByteChannel channel = Files.newByteChannel(path, StandardOpenOption.READ)) {
            channel.position(ukuran - 1);
            ByteBuffer buffer = ByteBuffer.allocate(1);
            int dibaca = channel.read(buffer);
            if (dibaca <= 0) {
                return true;
            }
            byte terakhir = buffer.get(0);
            return terakhir == '\n' || terakhir == '\r';
        }
    }

    private static Product parseProdukDariCsv(String baris) {
        List<String> kolom = parseBarisCsv(baris);
        if (kolom.size() != JUMLAH_KOLOM) {
            throw new IllegalArgumentException(
                    "Jumlah kolom harus " + JUMLAH_KOLOM + ", ditemukan " + kolom.size());
        }

        String namaProduk = kolom.get(0);
        String kategori = kolom.get(1);
        double harga = parseDouble(kolom.get(2), "harga");
        double tarifAcuan = parseDouble(kolom.get(3), "tarif acuan");
        int frekuensiPenggunaan = parseInt(kolom.get(4), "frekuensi penggunaan");
        int skorUrgensi = parseInt(kolom.get(5), "skor urgensi");
        TingkatKebutuhan tingkatKebutuhan = parseTingkatKebutuhan(kolom.get(6));

        return DataProduk.buatProduk(
                kategori,
                namaProduk,
                harga,
                tarifAcuan,
                frekuensiPenggunaan,
                skorUrgensi,
                tingkatKebutuhan);
    }

    private static double parseDouble(String teks, String namaField) {
        try {
            return Double.parseDouble(teks.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Nilai " + namaField + " tidak valid: " + teks);
        }
    }

    private static int parseInt(String teks, String namaField) {
        try {
            return Integer.parseInt(teks.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Nilai " + namaField + " tidak valid: " + teks);
        }
    }

    private static TingkatKebutuhan parseTingkatKebutuhan(String teks) {
        String bersih = teks.trim().toUpperCase(Locale.ROOT);
        try {
            return TingkatKebutuhan.valueOf(bersih);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Tingkat kebutuhan tidak valid: " + teks);
        }
    }

    private static String formatBarisCsv(Product produk) {
        return escapeCsv(produk.getNamaProduk()) + ","
                + escapeCsv(produk.getKategori()) + ","
                + formatAngkaDesimal(produk.getHarga()) + ","
                + formatAngkaDesimal(produk.getTarifAcuan()) + ","
                + produk.getFrekuensiPenggunaan() + ","
                + produk.getSkorUrgensi() + ","
                + produk.getTingkatKebutuhan().name();
    }

    private static String formatAngkaDesimal(double nilai) {
        return BigDecimal.valueOf(nilai).stripTrailingZeros().toPlainString();
    }

    private static String escapeCsv(String nilai) {
        boolean perluKutip = nilai.contains(",") || nilai.contains("\"")
                || nilai.contains("\n") || nilai.contains("\r");
        if (!perluKutip) {
            return nilai;
        }
        return "\"" + nilai.replace("\"", "\"\"") + "\"";
    }

    // Parser CSV sesuai RFC 4180 (mendukung koma dan tanda kutip ganda di dalam kolom).
    private static List<String> parseBarisCsv(String baris) {
        List<String> kolom = new ArrayList<>();
        StringBuilder saatIni = new StringBuilder();
        boolean dalamKutip = false;

        for (int i = 0; i < baris.length(); i++) {
            char c = baris.charAt(i);
            if (dalamKutip) {
                if (c == '"') {
                    if (i + 1 < baris.length() && baris.charAt(i + 1) == '"') {
                        saatIni.append('"');
                        i++;
                    } else {
                        dalamKutip = false;
                    }
                } else {
                    saatIni.append(c);
                }
            } else {
                if (c == '"') {
                    if (saatIni.length() == 0) {
                        dalamKutip = true;
                    } else {
                        throw new IllegalArgumentException("Tanda kutip tidak valid di tengah kolom.");
                    }
                } else if (c == ',') {
                    kolom.add(saatIni.toString());
                    saatIni.setLength(0);
                } else {
                    saatIni.append(c);
                }
            }
        }

        if (dalamKutip) {
            throw new IllegalArgumentException("Tanda kutip CSV tidak tertutup.");
        }

        kolom.add(saatIni.toString());
        return kolom;
    }
}
