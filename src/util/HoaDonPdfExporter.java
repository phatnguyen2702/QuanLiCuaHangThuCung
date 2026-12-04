package util;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.DeflaterOutputStream;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;

public final class HoaDonPdfExporter {

    private static final int PAGE_WIDTH = 1240;
    private static final int PAGE_HEIGHT = 1754;
    private static final int MARGIN = 70;
    private static final int TABLE_WIDTH = PAGE_WIDTH - MARGIN * 2;
    private static final Color NAVY = new Color(18, 48, 82);
    private static final Color LIGHT_BLUE = new Color(229, 241, 252);
    private static final Color ROW_ALT = new Color(246, 249, 252);
    private static final Color BORDER = new Color(210, 220, 230);
    private static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 17);
    private static final Font TABLE_FONT = new Font("Segoe UI", Font.PLAIN, 16);
    private static final Font TABLE_HEADER_FONT = new Font("Segoe UI", Font.BOLD, 16);

    private HoaDonPdfExporter() {
    }

    public static Path chooseOutput(Component parent, String defaultName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Lưu hóa đơn PDF");
        chooser.setSelectedFile(new File(defaultName + ".pdf"));
        chooser.setFileFilter(new FileNameExtensionFilter("Tệp PDF (*.pdf)", "pdf"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }

        Path output = chooser.getSelectedFile().toPath();
        if (!output.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            output = output.resolveSibling(output.getFileName() + ".pdf");
        }
        if (Files.exists(output)
                && JOptionPane.showConfirmDialog(
                        parent,
                        "Tệp đã tồn tại. Bạn có muốn ghi đè không?",
                        "Xác nhận ghi đè",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return null;
        }
        return output;
    }

    public static void export(
            JTable table, String address, List<InfoRow> invoiceInfo, String summary, Path output)
            throws IOException {
        List<BufferedImage> pages = renderPages(table, address, invoiceInfo, summary);
        writePdf(pages, output);
    }

    private static List<BufferedImage> renderPages(
            JTable table, String address, List<InfoRow> invoiceInfo, String summary) {
        List<BufferedImage> pages = new ArrayList<>();
        int row = 0;
        do {
            BufferedImage page = new BufferedImage(
                    PAGE_WIDTH, PAGE_HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = page.createGraphics();
            graphics.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, PAGE_WIDTH, PAGE_HEIGHT);

            int y = drawInvoiceHeader(graphics, address, invoiceInfo);
            y = drawTableHeader(graphics, table, y);
            int rowsOnPage = 0;
            int contentBottom = PAGE_HEIGHT - 185;
            while (row < table.getRowCount()) {
                int rowHeight = getRowHeight(graphics, table, row);
                if (y + rowHeight > contentBottom && rowsOnPage > 0) {
                    break;
                }
                drawRow(graphics, table, row, y, rowHeight);
                y += rowHeight;
                row++;
                rowsOnPage++;
                if (y >= contentBottom) {
                    break;
                }
            }

            if (row == table.getRowCount()) {
                drawSummary(graphics, summary, Math.min(y + 28, PAGE_HEIGHT - 145));
            } else {
                graphics.setFont(new Font("Segoe UI", Font.ITALIC, 14));
                graphics.setColor(new Color(95, 112, 130));
                graphics.drawString("Còn tiếp ở trang sau", MARGIN, PAGE_HEIGHT - 95);
            }
            graphics.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            graphics.setColor(new Color(95, 112, 130));
            graphics.drawString(
                    "PET SHOP PRO", MARGIN, PAGE_HEIGHT - 45);
            graphics.drawString(
                    "Trang " + (pages.size() + 1), PAGE_WIDTH - MARGIN - 90, PAGE_HEIGHT - 45);
            graphics.dispose();
            pages.add(page);
        } while (row < table.getRowCount());
        return pages;
    }

    private static int drawInvoiceHeader(
            Graphics2D graphics, String address, List<InfoRow> info) {
        int x = MARGIN;
        int width = TABLE_WIDTH;
        int y = 55;
        graphics.setColor(NAVY);
        graphics.fillRoundRect(x, y, width, 155, 20, 20);
        graphics.setColor(Color.WHITE);
        graphics.setFont(new Font("Segoe UI", Font.BOLD, 36));
        graphics.drawString("PET SHOP PRO", x + 28, y + 53);
        graphics.setFont(new Font("Segoe UI", Font.BOLD, 24));
        graphics.drawString("HÓA ĐƠN THANH TOÁN", x + 28, y + 101);
        graphics.setFont(new Font("Segoe UI", Font.PLAIN, 17));
        graphics.drawString(address, x + 28, y + 133);

        y += 180;
        int detailsX = x + 2;
        int detailsWidth = width - 4;
        int columnWidth = (detailsWidth - 28) / 2;
        int labelWidth = 142;
        for (int index = 0; index < info.size(); index++) {
            InfoRow row = info.get(index);
            graphics.setFont(BODY_FONT);
            List<String> leftLines = wrap(
                    row.leftValue, BODY_FONT, columnWidth - labelWidth - 24, graphics);
            List<String> rightLines = wrap(
                    row.rightValue, BODY_FONT, columnWidth - labelWidth - 24, graphics);
            int rowHeight = Math.max(48,
                    Math.max(leftLines.size(), rightLines.size()) * 24 + 18);
            graphics.setColor((index % 2 == 0) ? ROW_ALT : Color.WHITE);
            graphics.fillRoundRect(detailsX, y, detailsWidth, rowHeight, 8, 8);
            graphics.setColor(BORDER);
            graphics.drawRoundRect(detailsX, y, detailsWidth, rowHeight, 8, 8);
            drawInfoField(graphics, row.leftLabel, leftLines, detailsX + 14,
                    y, labelWidth, rowHeight);
            drawInfoField(graphics, row.rightLabel, rightLines,
                    detailsX + columnWidth + 14, y, labelWidth, rowHeight);
            y += rowHeight + 4;
        }
        return y + 12;
    }

    private static void drawInfoField(
            Graphics2D graphics,
            String label,
            List<String> values,
            int x,
            int y,
            int labelWidth,
            int rowHeight) {
        graphics.setFont(new Font("Segoe UI", Font.BOLD, 15));
        graphics.setColor(new Color(95, 112, 130));
        FontMetrics labelMetrics = graphics.getFontMetrics();
        int labelY = y + (rowHeight - labelMetrics.getHeight()) / 2
                + labelMetrics.getAscent();
        graphics.drawString(label, x, labelY);

        graphics.setFont(BODY_FONT);
        graphics.setColor(new Color(45, 57, 70));
        FontMetrics valueMetrics = graphics.getFontMetrics();
        int valueHeight = values.size() * valueMetrics.getHeight();
        int baseline = y + (rowHeight - valueHeight) / 2 + valueMetrics.getAscent();
        for (String value : values) {
            graphics.drawString(value, x + labelWidth, baseline);
            baseline += valueMetrics.getHeight();
        }
    }

    private static int drawTableHeader(Graphics2D graphics, JTable table, int y) {
        int[] widths = getColumnWidths(table.getColumnCount());
        int x = MARGIN;
        graphics.setColor(NAVY);
        graphics.fillRoundRect(x, y, TABLE_WIDTH, 54, 8, 8);
        graphics.setFont(TABLE_HEADER_FONT);
        graphics.setColor(Color.WHITE);
        for (int column = 0; column < widths.length; column++) {
            String title = table.getColumnName(column);
            List<String> lines = wrap(title, TABLE_HEADER_FONT, widths[column] - 14, graphics);
            FontMetrics metrics = graphics.getFontMetrics();
            int lineY = y + (54 - lines.size() * metrics.getHeight()) / 2
                    + metrics.getAscent();
            for (String line : lines) {
                drawCellText(graphics, line, x, lineY, widths[column], column);
                lineY += metrics.getHeight();
            }
            x += widths[column];
        }
        return y + 54;
    }

    private static int getRowHeight(Graphics2D graphics, JTable table, int row) {
        int maxLines = 1;
        int[] widths = getColumnWidths(table.getColumnCount());
        graphics.setFont(TABLE_FONT);
        for (int column = 0; column < widths.length; column++) {
            Object value = table.getValueAt(row, column);
            maxLines = Math.max(maxLines, wrap(
                    value == null ? "" : value.toString(),
                    TABLE_FONT,
                    widths[column] - 14,
                    graphics).size());
        }
        return Math.max(46, maxLines * 23 + 16);
    }

    private static void drawRow(
            Graphics2D graphics, JTable table, int row, int y, int rowHeight) {
        int[] widths = getColumnWidths(table.getColumnCount());
        int x = MARGIN;
        graphics.setColor(row % 2 == 0 ? Color.WHITE : ROW_ALT);
        graphics.fillRect(x, y, TABLE_WIDTH, rowHeight);
        graphics.setColor(BORDER);
        graphics.drawRect(x, y, TABLE_WIDTH, rowHeight);
        graphics.setFont(TABLE_FONT);
        graphics.setColor(new Color(45, 57, 70));
        FontMetrics metrics = graphics.getFontMetrics();
        for (int column = 0; column < widths.length; column++) {
            graphics.setColor(BORDER);
            graphics.drawLine(x, y, x, y + rowHeight);
            graphics.setColor(new Color(45, 57, 70));
            Object value = table.getValueAt(row, column);
            List<String> lines = wrap(
                    value == null ? "" : value.toString(),
                    TABLE_FONT,
                    widths[column] - 14,
                    graphics);
            int lineY = y + (rowHeight - lines.size() * metrics.getHeight()) / 2
                    + metrics.getAscent();
            for (String line : lines) {
                drawCellText(graphics, line, x, lineY, widths[column], column);
                lineY += metrics.getHeight();
            }
            x += widths[column];
        }
        graphics.setColor(BORDER);
        graphics.drawLine(MARGIN + TABLE_WIDTH, y, MARGIN + TABLE_WIDTH, y + rowHeight);
    }

    private static void drawSummary(Graphics2D graphics, String summary, int y) {
        int height = 88;
        graphics.setColor(LIGHT_BLUE);
        graphics.fillRoundRect(MARGIN, y, TABLE_WIDTH, height, 12, 12);
        graphics.setColor(NAVY);
        graphics.setFont(new Font("Segoe UI", Font.BOLD, 19));
        List<String> lines = wrap(summary, graphics.getFont(), TABLE_WIDTH - 36, graphics);
        int baseline = y + 34;
        for (String line : lines) {
            graphics.drawString(line, MARGIN + 18, baseline);
            baseline += 26;
        }
    }

    private static void drawCellText(
            Graphics2D graphics, String text, int x, int baseline, int width, int column) {
        FontMetrics metrics = graphics.getFontMetrics();
        int textWidth = metrics.stringWidth(text);
        int textX;
        if (column == 0 || column == 5) {
            textX = x + (width - textWidth) / 2;
        } else if (column >= 6) {
            textX = x + width - textWidth - 8;
        } else {
            textX = x + 8;
        }
        graphics.drawString(text, textX, baseline);
    }

    private static int[] getColumnWidths(int count) {
        int[] widths = new int[count];
        double[] ratios = { 0.06, 0.12, 0.10, 0.22, 0.15, 0.07, 0.13, 0.15 };
        int used = 0;
        for (int column = 0; column < count; column++) {
            widths[column] = (int) (TABLE_WIDTH * ratios[column]);
            used += widths[column];
        }
        widths[count - 1] += TABLE_WIDTH - used;
        return widths;
    }

    private static List<String> wrap(
            String text, Font font, int maxWidth, Graphics2D graphics) {
        graphics.setFont(font);
        FontMetrics metrics = graphics.getFontMetrics();
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (metrics.stringWidth(candidate) <= maxWidth || line.length() == 0) {
                line.setLength(0);
                line.append(candidate);
            } else {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
            }
        }
        if (line.length() > 0 || lines.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    private static void writePdf(List<BufferedImage> pages, Path output) throws IOException {
        List<byte[]> images = new ArrayList<>();
        for (BufferedImage page : pages) {
            images.add(compress(page));
        }
        List<byte[]> objects = new ArrayList<>();
        objects.add(null);
        objects.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));

        StringBuilder kids = new StringBuilder();
        for (int page = 0; page < pages.size(); page++) {
            kids.append(3 + page * 3).append(" 0 R ");
        }
        objects.add(ascii("<< /Type /Pages /Kids [" + kids + "] /Count "
                + pages.size() + " >>"));

        for (int index = 0; index < pages.size(); index++) {
            int pageObject = 3 + index * 3;
            int contentObject = pageObject + 1;
            int imageObject = pageObject + 2;
            objects.add(ascii("<< /Type /Page /Parent 2 0 R "
                    + "/MediaBox [0 0 595.2 841.92] "
                    + "/Resources << /XObject << /Im0 " + imageObject + " 0 R >> >> "
                    + "/Contents " + contentObject + " 0 R >>"));
            byte[] content = ascii("q\n595.2 0 0 841.92 0 0 cm\n/Im0 Do\nQ\n");
            objects.add(streamObject("", content));
            objects.add(streamObject(
                    "/Type /XObject /Subtype /Image /Width " + PAGE_WIDTH
                            + " /Height " + PAGE_HEIGHT
                            + " /ColorSpace /DeviceRGB /BitsPerComponent 8 "
                            + "/Filter /FlateDecode",
                    images.get(index)));
        }

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        pdf.write("%PDF-1.4\n%\u00e2\u00e3\u00cf\u00d3\n".getBytes(StandardCharsets.ISO_8859_1));
        long[] offsets = new long[objects.size()];
        for (int object = 1; object < objects.size(); object++) {
            offsets[object] = pdf.size();
            pdf.write(ascii(object + " 0 obj\n"));
            pdf.write(objects.get(object));
            pdf.write(ascii("\nendobj\n"));
        }
        long xrefOffset = pdf.size();
        pdf.write(ascii("xref\n0 " + objects.size() + "\n"));
        pdf.write(ascii("0000000000 65535 f \n"));
        for (int object = 1; object < objects.size(); object++) {
            pdf.write(ascii(String.format(Locale.ROOT, "%010d 00000 n \n", offsets[object])));
        }
        pdf.write(ascii("trailer\n<< /Size " + objects.size()
                + " /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF\n"));
        Files.write(output, pdf.toByteArray());
    }

    private static byte[] compress(BufferedImage image) throws IOException {
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(compressed)) {
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int rgb = image.getRGB(x, y);
                    deflater.write((rgb >> 16) & 0xff);
                    deflater.write((rgb >> 8) & 0xff);
                    deflater.write(rgb & 0xff);
                }
            }
        }
        return compressed.toByteArray();
    }

    private static byte[] streamObject(String dictionary, byte[] data) throws IOException {
        ByteArrayOutputStream object = new ByteArrayOutputStream();
        object.write(ascii("<< " + dictionary + " /Length " + data.length + " >>\nstream\n"));
        object.write(data);
        object.write(ascii("\nendstream"));
        return object.toByteArray();
    }

    private static byte[] ascii(String value) {
        return value.getBytes(StandardCharsets.ISO_8859_1);
    }

    public static final class InfoRow {
        private final String leftLabel;
        private final String leftValue;
        private final String rightLabel;
        private final String rightValue;

        public InfoRow(String leftLabel, String leftValue, String rightLabel, String rightValue) {
            this.leftLabel = leftLabel == null ? "" : leftLabel;
            this.leftValue = leftValue == null ? "" : leftValue;
            this.rightLabel = rightLabel == null ? "" : rightLabel;
            this.rightValue = rightValue == null ? "" : rightValue;
        }

        public String getLeftLabel() {
            return leftLabel;
        }

        public String getLeftValue() {
            return leftValue;
        }

        public String getRightLabel() {
            return rightLabel;
        }

        public String getRightValue() {
            return rightValue;
        }
    }
}
