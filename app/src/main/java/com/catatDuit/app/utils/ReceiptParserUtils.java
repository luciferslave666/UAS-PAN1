package com.catatDuit.app.utils;

import android.graphics.Rect;

import com.google.mlkit.vision.text.Text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ReceiptParserUtils {

    public static class ReceiptResult {
        public double amount;
        public String merchantName;
        public String category;

        public ReceiptResult(double amount, String merchantName, String category) {
            this.amount = amount;
            this.merchantName = merchantName;
            this.category = category;
        }
    }

    // ------------------------------------------------------------------
    // Keyword prioritas: makin tinggi angka, makin diprioritaskan.
    // Grand Total / Total Bayar > Total polos > Subtotal
    // ------------------------------------------------------------------
    private static final List<String[]> TOTAL_KEYWORD_TIERS = Arrays.asList(
            new String[]{"grand total", "total bayar", "total tagihan", "total belanja", "harus dibayar"},
            new String[]{"total"}, // generic, tier lebih rendah
            new String[]{"subtotal", "sub total"} // tier paling rendah
    );

    // Baris yang MENGANDUNG kata ini walau ada "total" tetap harus di-skip
    // (mis. "Total Qty", "Total Diskon" bukan nominal yang dibayar)
    private static final List<String> TOTAL_FALSE_POSITIVE = Arrays.asList(
            "qty", "item", "jumlah item", "jumlah barang", "diskon", "discount",
            "hemat", "poin", "point"
    );

    private static final List<String> EXCLUDE_LINE_KEYWORDS = Arrays.asList(
            "no.", "nomor", "kasir", "meja", "invoice", "ref", "telp", "tlp", "hp",
            "tgl", "tanggal", "kembali", "change", "npwp", "member", "kode", "id trx", "id transaksi"
    );

    public static ReceiptResult parseReceiptText(Text result) {
        if (result == null || result.getTextBlocks().isEmpty()) {
            return new ReceiptResult(0, "Struk Pembelian", "Lainnya");
        }

        String rawText = result.getText();
        List<Text.Line> allLines = new ArrayList<>();
        List<String> rawStringLines = new ArrayList<>();

        for (Text.TextBlock block : result.getTextBlocks()) {
            for (Text.Line line : block.getLines()) {
                if (line.getText() != null && !line.getText().trim().isEmpty()) {
                    allLines.add(line);
                }
            }
        }

        // PENTING: urutkan ulang berdasarkan posisi Y (lalu X) SEBENARNYA di gambar.
        // Jangan andalkan urutan block dari ML Kit karena tidak selalu top-to-bottom
        // pada layout struk multi-kolom.
        allLines = sortLinesByVisualPosition(allLines);

        for (Text.Line line : allLines) {
            rawStringLines.add(line.getText().trim());
        }

        String merchantName = extractMerchantName(rawStringLines);
        double amount = extractTotalAmountAdvanced(allLines);
        String category = predictCategory(merchantName, rawText);

        return new ReceiptResult(amount, merchantName, category);
    }

    private static List<Text.Line> sortLinesByVisualPosition(List<Text.Line> lines) {
        List<Text.Line> sorted = new ArrayList<>(lines);
        Collections.sort(sorted, new Comparator<Text.Line>() {
            @Override
            public int compare(Text.Line a, Text.Line b) {
                Rect ra = a.getBoundingBox();
                Rect rb = b.getBoundingBox();
                if (ra == null || rb == null) return 0;

                // Anggap satu "baris visual" kalau overlap Y cukup besar,
                // urutkan berdasarkan X kalau begitu; kalau tidak, urutkan berdasarkan Y.
                int centerYa = ra.top + ra.height() / 2;
                int centerYb = rb.top + rb.height() / 2;

                boolean sameRow = Math.abs(centerYa - centerYb) < (Math.min(ra.height(), rb.height()) * 0.6);

                if (sameRow) {
                    return Integer.compare(ra.left, rb.left);
                }
                return Integer.compare(ra.top, rb.top);
            }
        });
        return sorted;
    }

    private static double extractTotalAmountAdvanced(List<Text.Line> allLines) {
        String bestCandidate = null;
        int bestTier = Integer.MAX_VALUE; // makin kecil index tier, makin prioritas
        int bestLineIndex = -1;

        for (int i = 0; i < allLines.size(); i++) {
            Text.Line line = allLines.get(i);
            String lower = line.getText().toLowerCase();

            if (containsAny(lower, TOTAL_FALSE_POSITIVE)) continue;
            if (containsAny(lower, EXCLUDE_LINE_KEYWORDS)) continue;

            int tier = matchTier(lower);
            if (tier == -1) continue;

            // Cari angka di baris yang sama dulu
            String number = extractNumber(line.getText());
            Text.Line sourceLine = line;

            // Kalau tidak ada di baris sendiri, cari di baris yang SECARA VISUAL
            // benar-benar berdekatan (bukan cuma "index array berikutnya")
            if (number == null) {
                Text.Line nearby = findNearbyValueLine(allLines, i);
                if (nearby != null) {
                    number = extractNumber(nearby.getText());
                    sourceLine = nearby;
                }
            }

            if (number == null || !isValidCurrency(number)) continue;
            if (looksLikePhoneOrId(sourceLine.getText())) continue;

            // Prioritas: tier lebih kecil menang. Kalau tier sama, ambil yang
            // posisinya lebih bawah (index lebih besar) karena Grand Total
            // biasanya di akhir daftar total-total.
            if (tier < bestTier || (tier == bestTier && i > bestLineIndex)) {
                bestTier = tier;
                bestCandidate = number;
                bestLineIndex = i;
            }
        }

        if (bestCandidate != null) {
            return cleanNumber(bestCandidate);
        }

        List<String> stringLines = new ArrayList<>();
        for (Text.Line l : allLines) stringLines.add(l.getText());
        return extractFallbackLargestAmount(stringLines);
    }

    /**
     * FIX: cek tier paling SPESIFIK dulu (subtotal), baru tier generik ("total").
     * Sebelumnya "sub total" ikut tertangkap tier generik ("total") karena
     * substring "total" ada di dalamnya, sehingga Sub Total dan Total bisa
     * dianggap setara. Urutan pengecekan di bawah ini memastikan subtotal
     * selalu dapat tier paling rendah (2), grand-total/total-bayar dapat tier
     * tertinggi (0), dan "total" generik baru dicek terakhir.
     */
    private static int matchTier(String lowerLine) {
        // Tier 0: paling spesifik / prioritas tertinggi
        if (containsAny(lowerLine, Arrays.asList(TOTAL_KEYWORD_TIERS.get(0)))) return 0;
        // Tier 2: subtotal - dicek SEBELUM tier generik supaya tidak "dibajak"
        // oleh substring "total" pada tier 1.
        if (containsAny(lowerLine, Arrays.asList(TOTAL_KEYWORD_TIERS.get(2)))) return 2;
        // Tier 1: "total" generik - dicek terakhir.
        if (containsAny(lowerLine, Arrays.asList(TOTAL_KEYWORD_TIERS.get(1)))) return 1;
        return -1;
    }

    private static boolean containsAny(String text, List<String> keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    /**
     * Cari baris nilai yang berpasangan dengan baris label.
     *
     * FIX: sebelumnya jarak dihitung dengan menggabungkan verticalGap +
     * horizontalOffset dalam satu skor, sehingga nilai pada baris YANG SAMA
     * (kolom kanan, jauh secara horizontal dari label) bisa "kalah" dari nilai
     * pada baris LAIN yang kebetulan berada di kolom yang sama, terutama saat
     * foto struk sedikit miring/perspektif (bounding box tidak presisi).
     * Ini menyebabkan label "Total" salah mengambil nilai "Bayar (Cash)".
     *
     * Sekarang pencarian dilakukan 2 tahap:
     * 1) Cari HANYA kandidat pada baris visual yang SAMA (sameRow) dan berada
     *    di sisi kanan label -- ini prioritas mutlak, karena pada struk
     *    label & nominal selalu sebaris.
     * 2) Kalau tidak ada kandidat sebaris, baru fallback ke baris berdekatan
     *    (di atas/bawah) menggunakan jarak vertikal saja.
     */
    private static Text.Line findNearbyValueLine(List<Text.Line> allLines, int labelIndex) {
        Text.Line labelLine = allLines.get(labelIndex);
        Rect labelBox = labelLine.getBoundingBox();
        if (labelBox == null) return null;

        int searchRange = 3;

        // --- Tahap 1: cari kandidat SEBARIS (sameRow), di sisi kanan label ---
        Text.Line bestSameRow = null;
        int bestSameRowDist = Integer.MAX_VALUE;

        for (int j = Math.max(0, labelIndex - searchRange); j <= Math.min(allLines.size() - 1, labelIndex + searchRange); j++) {
            if (j == labelIndex) continue;
            Text.Line candidate = allLines.get(j);
            Rect box = candidate.getBoundingBox();
            if (box == null) continue;

            boolean sameRow = Math.abs((box.top + box.height() / 2) - (labelBox.top + labelBox.height() / 2))
                    < Math.max(box.height(), labelBox.height()) * 0.6;
            boolean toTheRight = box.left > labelBox.left;

            if (sameRow && toTheRight) {
                int dist = Math.abs(box.left - labelBox.left);
                if (dist < bestSameRowDist) {
                    bestSameRowDist = dist;
                    bestSameRow = candidate;
                }
            }
        }

        if (bestSameRow != null) {
            return bestSameRow;
        }

        // --- Tahap 2 (fallback): tidak ada kandidat sebaris, cari baris berdekatan ---
        Text.Line best = null;
        int bestDistance = Integer.MAX_VALUE;

        for (int j = Math.max(0, labelIndex - searchRange); j <= Math.min(allLines.size() - 1, labelIndex + searchRange); j++) {
            if (j == labelIndex) continue;
            Text.Line candidate = allLines.get(j);
            Rect box = candidate.getBoundingBox();
            if (box == null) continue;

            int verticalGap = Math.abs(box.top - labelBox.bottom);
            boolean horizontalOverlap = box.left < labelBox.right + 200 && box.right > labelBox.left - 200;

            boolean closeEnough = verticalGap < 60 && horizontalOverlap;

            if (closeEnough) {
                // FIX: hanya pakai verticalGap sebagai skor jarak pada fallback ini,
                // supaya baris yang lebih dekat secara vertikal selalu menang
                // (tidak lagi ditambah horizontal offset yang bisa menyesatkan).
                if (verticalGap < bestDistance) {
                    bestDistance = verticalGap;
                    best = candidate;
                }
            }
        }
        return best;
    }

    /** Deteksi tambahan: nomor yang polanya mirip telepon / ID panjang, meski baris tidak ada keyword-nya. */
    private static boolean looksLikePhoneOrId(String text) {
        if (text == null) return false;
        String digitsOnly = text.replaceAll("[^0-9]", "");
        // No HP Indonesia umumnya 10-13 digit & diawali 08 atau +62/62
        if (digitsOnly.length() >= 10 && (digitsOnly.startsWith("08") || digitsOnly.startsWith("62"))) {
            return true;
        }
        // ID transaksi / invoice panjang (>= 10 digit) tanpa pemisah ribuan yang wajar
        if (digitsOnly.length() >= 10 && !text.matches(".*[.,].*")) {
            return true;
        }
        return false;
    }

    private static String extractNumber(String text) {
        if (text == null) return null;
        Pattern pattern = Pattern.compile(
                "(?:Rp\\.?\\s*)?([0-9]{1,3}(?:[.,][0-9]{3})+(?:[.,][0-9]{2})?|[0-9]{4,8})",
                Pattern.CASE_INSENSITIVE
        );
        Matcher matcher = pattern.matcher(text);

        String lastMatch = null;
        while (matcher.find()) {
            lastMatch = matcher.group(1);
        }
        return lastMatch;
    }

    private static boolean isValidCurrency(String numberStr) {
        double val = cleanNumber(numberStr);
        return val >= 100 && val <= 100000000;
    }

    private static double extractFallbackLargestAmount(List<String> lines) {
        double maxAmount = 0;
        Pattern pattern = Pattern.compile("([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,8})");

        List<String> extraExclude = Arrays.asList(
                "telp", "tlp", "npwp", "no.", "nomor", "invoice", "ref", "tanggal", "tgl",
                "id trx", "id transaksi", "kode", "member", "kasir", "meja"
        );

        for (String line : lines) {
            String lower = line.toLowerCase();
            if (containsAny(lower, extraExclude)) continue;
            if (lower.matches(".*08[0-9]{7,}.*") || lower.matches(".*\\+?62[0-9]{7,}.*")) continue;
            if (looksLikePhoneOrId(line)) continue;

            Matcher matcher = pattern.matcher(line);
            while (matcher.find()) {
                double val = cleanNumber(matcher.group(1));
                if (val >= 100 && val <= 100000000 && val > maxAmount) {
                    maxAmount = val;
                }
            }
        }
        return maxAmount;
    }

    public static double cleanNumber(String numStr) {
        if (numStr == null) return 0;
        try {
            String clean = numStr.replaceAll("[,.][0-9]{2}$", "");
            clean = clean.replaceAll("[^0-9]", "");
            if (clean.isEmpty()) return 0;
            return Double.parseDouble(clean);
        } catch (Exception e) {
            return 0;
        }
    }

    private static String extractMerchantName(List<String> lines) {
        for (String line : lines) {
            String trimmed = line.trim();
            String lower = trimmed.toLowerCase();
            if (trimmed.length() >= 3 && !trimmed.matches("^[0-9\\W]+$")) {
                if (!lower.contains("jl.") && !lower.contains("telp") && !lower.contains("npwp")
                        && !lower.startsWith("pt.") && !lower.startsWith("pt ") && !lower.startsWith("cv.")
                        && !lower.contains("cashier") && !lower.contains("kasir")) {
                    return trimmed;
                }
            }
        }
        return "Struk Pembelian";
    }


    private static String predictCategory(String merchant, String fullText) {
        String combined = (merchant + " " + fullText).toLowerCase();
        if (combined.contains("resto") || combined.contains("cafe") || combined.contains("makan") || combined.contains("kopi") || combined.contains("warung") || combined.contains("bakso")) {
            return "Makan & Minum";
        } else if (combined.contains("alfamart") || combined.contains("indomaret") || combined.contains("supermarket") || combined.contains("mart") || combined.contains("belanja")) {
            return "Belanja";
        } else if (combined.contains("pertamina") || combined.contains("bensin") || combined.contains("gojek") || combined.contains("grab") || combined.contains("parkir")) {
            return "Transportasi";
        } else if (combined.contains("pln") || combined.contains("pdam") || combined.contains("pulsa") || combined.contains("telkom")) {
            return "Tagihan";
        }
        return "Lainnya";
    }
}
