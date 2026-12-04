package UI;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;

import entity.ChiTietHoaDon;
import entity.HoaDon;
import util.HoaDonPdfExporter;

public class ChiTietHoaDonUI extends JPanel {

    private static final Color NAVY = new Color(18, 48, 82);
    private static final Color GREEN = new Color(25, 157, 107);
    private static final Color BORDER = new Color(210, 220, 230);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final NumberFormat MONEY = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

    private final Runnable quayLai;
    private final JLabel lblMaHoaDon = new JLabel();
    private final JLabel lblNgayLap = new JLabel();
    private final JLabel lblKhachHang = new JLabel();
    private final JLabel lblNhanVienLap = new JLabel();
    private final JLabel lblTrangThai = new JLabel("Đã thanh toán");
    private final JLabel lblMaKhachHang = new JLabel();
    private final JLabel lblTenKhachHang = new JLabel();
    private final JLabel lblSoDienThoai = new JLabel();
    private final JLabel lblThuCung = new JLabel("-");
    private final JLabel lblTongTien = new JLabel();
    private final JLabel lblGiamGia = new JLabel();
    private final JLabel lblPhuongThuc = new JLabel();
    private final DetailTableModel tableModel = new DetailTableModel();
    private final JTable tblChiTiet = new JTable(tableModel);

    private HoaDon hoaDon;
    private List<ChiTietHoaDon> chiTiet = List.of();
    private double tongTien;

    public ChiTietHoaDonUI(Runnable quayLai) {
        this.quayLai = quayLai;
        setLayout(new BorderLayout(0, 12));
        setOpaque(false);

        JPanel pnlTitle = new JPanel(new BorderLayout());
        pnlTitle.setOpaque(false);
        JLabel lblTitle = new JLabel("Chi tiết hóa đơn");
        lblTitle.setForeground(NAVY);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 25));
        pnlTitle.add(lblTitle, BorderLayout.WEST);

        JPanel pnlContent = new JPanel(new BorderLayout(0, 10));
        pnlContent.setBackground(Color.WHITE);
        pnlContent.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        pnlContent.add(createInvoiceInformation(), BorderLayout.NORTH);
        configureDetailTable(tblChiTiet);
        pnlContent.add(new JScrollPane(tblChiTiet), BorderLayout.CENTER);
        pnlContent.add(createFooter(), BorderLayout.SOUTH);

        add(pnlTitle, BorderLayout.NORTH);
        add(pnlContent, BorderLayout.CENTER);
    }

    public void hienThi(
            HoaDon hoaDon,
            List<ChiTietHoaDon> chiTiet,
            double tongTien) {
        this.hoaDon = hoaDon;
        this.chiTiet = List.copyOf(chiTiet);
        this.tongTien = tongTien;

        lblMaHoaDon.setText(hoaDon.getMaHoaDon());
        lblNgayLap.setText(formatDate(hoaDon.getNgayLap()));
        lblKhachHang.setText(hoaDon.getTenKhachHang());
        lblNhanVienLap.setText(safe(hoaDon.getTenNhanVien()));
        lblMaKhachHang.setText(hoaDon.getMaKhachHang());
        lblTenKhachHang.setText(hoaDon.getTenKhachHang());
        lblSoDienThoai.setText(hoaDon.getSoDienThoai());
        lblThuCung.setText(layTenThuCung(this.chiTiet));
        lblPhuongThuc.setText(hoaDon.getTenPhuongThuc());
        lblTongTien.setText(formatMoney(this.tongTien) + " ₫");
        lblGiamGia.setText(formatMoney(tinhTongTienGiam()) + " ₫");
        tableModel.setDetails(this.chiTiet);
    }

    private JPanel createInvoiceInformation() {
        JPanel pnlInformation = new JPanel(new GridLayout(1, 2, 26, 0));
        pnlInformation.setOpaque(false);

        JPanel pnlInvoiceInfo = new JPanel(new GridLayout(0, 2, 8, 6));
        pnlInvoiceInfo.setOpaque(false);
        pnlInvoiceInfo.add(sectionLabel("Thông tin hóa đơn"));
        pnlInvoiceInfo.add(new JLabel());
        addInfo(pnlInvoiceInfo, "Mã hóa đơn:", lblMaHoaDon);
        addInfo(pnlInvoiceInfo, "Ngày:", lblNgayLap);
        addInfo(pnlInvoiceInfo, "Khách hàng:", lblKhachHang);
        addInfo(pnlInvoiceInfo, "Nhân viên lập:", lblNhanVienLap);
        addInfo(pnlInvoiceInfo, "Trạng thái:", lblTrangThai);
        lblTrangThai.setForeground(GREEN);
        lblTrangThai.setFont(new Font("Segoe UI", Font.BOLD, 12));

        JPanel pnlCustomerInfo = new JPanel(new GridLayout(0, 2, 8, 6));
        pnlCustomerInfo.setOpaque(false);
        pnlCustomerInfo.add(sectionLabel("Thông tin khách hàng"));
        pnlCustomerInfo.add(new JLabel());
        addInfo(pnlCustomerInfo, "Mã khách hàng:", lblMaKhachHang);
        addInfo(pnlCustomerInfo, "Tên khách hàng:", lblTenKhachHang);
        addInfo(pnlCustomerInfo, "Số điện thoại:", lblSoDienThoai);
        addInfo(pnlCustomerInfo, "Thú cưng:", lblThuCung);
        addInfo(pnlCustomerInfo, "Thanh toán:", lblPhuongThuc);

        pnlInformation.add(pnlInvoiceInfo);
        pnlInformation.add(pnlCustomerInfo);
        return pnlInformation;
    }

    private JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 13));
        label.setForeground(NAVY);
        return label;
    }

    private void addInfo(JPanel panel, String title, JLabel value) {
        panel.add(new JLabel(title));
        panel.add(value);
    }

    private void configureDetailTable(JTable table) {
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setGridColor(new Color(190, 190, 190));
        table.setShowGrid(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.getTableHeader().setBackground(NAVY);
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        int[] widths = { 42, 105, 82, 205, 115, 55, 100, 115 };
        for (int column = 0; column < widths.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(widths[column]);
        }
        table.setDefaultRenderer(Object.class, new WrappedCellRenderer());
    }

    private JPanel createFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JPanel totals = new JPanel(new GridLayout(2, 2, 8, 4));
        totals.setOpaque(false);
        JLabel discountTitle = new JLabel("Giảm:", SwingConstants.RIGHT);
        JLabel totalTitle = new JLabel("Tổng cộng:", SwingConstants.RIGHT);
        lblGiamGia.setHorizontalAlignment(SwingConstants.RIGHT);
        totalTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTongTien.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTongTien.setHorizontalAlignment(SwingConstants.RIGHT);
        totals.add(discountTitle);
        totals.add(lblGiamGia);
        totals.add(totalTitle);
        totals.add(lblTongTien);
        JPanel totalsContainer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        totalsContainer.setOpaque(false);
        totalsContainer.add(totals);
        footer.add(totalsContainer, BorderLayout.NORTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actions.setOpaque(false);
        JButton exportButton = new JButton("Xuất hóa đơn");
        exportButton.addActionListener(event -> xuatHoaDon());
        JButton backButton = new JButton("Quay lại");
        backButton.addActionListener(event -> quayLai.run());
        actions.add(exportButton);
        actions.add(backButton);
        footer.add(actions, BorderLayout.SOUTH);
        return footer;
    }

    private double tinhTongTienGiam() {
        double tongTruocGiam = 0;
        for (ChiTietHoaDon item : chiTiet) {
            tongTruocGiam += tinhThanhTienChuaGiam(item);
        }
        return Math.max(tongTruocGiam - tongTien, 0);
    }

    private static double tinhThanhTienChuaGiam(ChiTietHoaDon item) {
        return item.getDonGia() * item.getSoLuong();
    }

    private String layTenThuCung(List<ChiTietHoaDon> chiTiet) {
        List<String> names = new ArrayList<>();
        for (ChiTietHoaDon detail : chiTiet) {
            String name = layTenThuCung(detail);
            if (!"Không có".equals(name) && !names.contains(name)) {
                names.add(name);
            }
        }
        return names.isEmpty() ? "Không có" : String.join(", ", names);
    }

    private void xuatHoaDon() {
        if (hoaDon == null) {
            return;
        }
        JPanel preview = new JPanel(new BorderLayout(0, 8));
        preview.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        preview.setPreferredSize(new Dimension(980, 590));
        JPanel information = taoThongTinHoaDonPanel();
        JTable previewTable = new JTable(new DetailTableModel(chiTiet));
        configureDetailTable(previewTable);
        previewTable.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                SwingUtilities.invokeLater(() -> adjustRowHeights(previewTable));
            }
        });
        preview.add(new JScrollPane(information), BorderLayout.NORTH);
        preview.add(new JScrollPane(previewTable), BorderLayout.CENTER);

        JLabel total = new JLabel("TỔNG CỘNG: " + formatMoney(tongTien) + " ₫");
        total.setFont(new Font("Segoe UI", Font.BOLD, 15));
        total.setForeground(NAVY);
        total.setHorizontalAlignment(SwingConstants.RIGHT);
        total.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                BorderFactory.createEmptyBorder(8, 0, 0, 4)));
        preview.add(total, BorderLayout.SOUTH);

        int action = JOptionPane.showOptionDialog(
                this,
                preview,
                "Hóa đơn",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                new Object[] { "Lưu PDF", "Đóng" },
                "Đóng");
        if (action == 0) {
            inHoaDonPdf(previewTable);
        }
    }

    private JPanel taoThongTinHoaDonPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(246, 249, 252));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        JLabel title = new JLabel("PET SHOP PRO");
        title.setFont(new Font("Segoe UI", Font.BOLD, 14));
        title.setForeground(NAVY);
        addInvoiceInfoCell(panel, title, 0, 0, 4, 1.0);
        JLabel address = new JLabel("12 Nguyễn Văn Bảo, Hạnh Thông, Hồ Chí Minh");
        address.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        address.setForeground(new Color(95, 112, 130));
        addInvoiceInfoCell(panel, address, 0, 1, 4, 1.0);

        List<HoaDonPdfExporter.InfoRow> rows = taoDongThongTinHoaDon();
        for (int row = 0; row < rows.size(); row++) {
            HoaDonPdfExporter.InfoRow info = rows.get(row);
            int gridY = row + 2;
            addInvoiceInfoCell(panel, taoNhanThongTin(info.getLeftLabel()), 0, gridY, 1, 0.18);
            addInvoiceInfoCell(panel, taoGiaTriThongTin(info.getLeftValue()), 1, gridY, 1, 0.32);
            addInvoiceInfoCell(panel, taoNhanThongTin(info.getRightLabel()), 2, gridY, 1, 0.18);
            addInvoiceInfoCell(panel, taoGiaTriThongTin(info.getRightValue()), 3, gridY, 1, 0.32);
        }
        return panel;
    }

    private List<HoaDonPdfExporter.InfoRow> taoDongThongTinHoaDon() {
        return List.of(
                new HoaDonPdfExporter.InfoRow(
                        "Mã hóa đơn:", safe(hoaDon.getMaHoaDon()),
                        "Ngày lập:", formatDate(hoaDon.getNgayLap())),
                new HoaDonPdfExporter.InfoRow(
                        "Khách hàng:", safe(hoaDon.getTenKhachHang()),
                        "Mã khách hàng:", safe(hoaDon.getMaKhachHang())),
                new HoaDonPdfExporter.InfoRow(
                        "Nhân viên lập:", safe(hoaDon.getTenNhanVien()),
                        "Số điện thoại:", safe(hoaDon.getSoDienThoai())),
                new HoaDonPdfExporter.InfoRow(
                        "Thú cưng:", layTenThuCung(chiTiet),
                        "Thanh toán:", safe(hoaDon.getTenPhuongThuc())));
    }

    private static JLabel taoNhanThongTin(String value) {
        JLabel label = new JLabel(value);
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        label.setForeground(new Color(95, 112, 130));
        return label;
    }

    private static JLabel taoGiaTriThongTin(String value) {
        JLabel label = new JLabel(value);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        label.setForeground(new Color(45, 57, 70));
        return label;
    }

    private static void addInvoiceInfoCell(
            JPanel panel, java.awt.Component component, int x, int y, int width, double weight) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = x;
        constraints.gridy = y;
        constraints.gridwidth = width;
        constraints.weightx = weight;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(3, 5, 3, 5);
        panel.add(component, constraints);
    }

    private void inHoaDonPdf(JTable table) {
        Path output = HoaDonPdfExporter.chooseOutput(this, hoaDon.getMaHoaDon());
        if (output == null) {
            return;
        }
        try {
            adjustRowHeights(table);
            HoaDonPdfExporter.export(
                    table,
                    "Địa chỉ: 12 Nguyễn Văn Bảo, Hạnh Thông, Hồ Chí Minh",
                    taoDongThongTinHoaDon(),
                    "Giảm giá: " + formatMoney(tinhTongTienGiam())
                            + "    TỔNG CỘNG: " + formatMoney(tongTien) + " ₫",
                    output);
            JOptionPane.showMessageDialog(
                    this,
                    "Đã lưu hóa đơn PDF:\n" + output.toAbsolutePath(),
                    "Xuất hóa đơn thành công",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(
                    this,
                    "Không thể lưu hóa đơn PDF.\n" + e.getMessage(),
                    "Lỗi xuất hóa đơn",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String formatDate(LocalDateTime dateTime) {
        return dateTime == null ? "" : dateTime.format(DATE_TIME);
    }

    private static String formatMoney(double amount) {
        return MONEY.format(amount);
    }

    private static String layTenThuCung(ChiTietHoaDon detail) {
        if ("Thú cưng".equals(detail.getLoaiHang())) {
            String name = detail.getTenHang();
            return name == null || name.isBlank() ? "Không có" : name;
        }
        String name = detail.getTenThuCung();
        return name == null || name.isBlank() ? "Không có" : name;
    }

    private static void adjustRowHeights(JTable table) {
        for (int row = 0; row < table.getRowCount(); row++) {
            int height = 28;
            for (int column = 0; column < table.getColumnCount(); column++) {
                Component renderer = table.prepareRenderer(
                        table.getCellRenderer(row, column), row, column);
                renderer.setSize(table.getColumnModel().getColumn(column).getWidth(), Short.MAX_VALUE);
                height = Math.max(height, renderer.getPreferredSize().height + 6);
            }
            table.setRowHeight(row, height);
        }
    }

    private static class DetailTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {
                "STT", "Mã hàng", "Loại", "Tên hàng", "Thú cưng",
                "SL", "Đơn giá", "Thành tiền"
        };
        private List<ChiTietHoaDon> details = List.of();

        private DetailTableModel() {
        }

        private DetailTableModel(List<ChiTietHoaDon> details) {
            this.details = List.copyOf(details);
        }

        @Override
        public int getRowCount() {
            return details.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            ChiTietHoaDon detail = details.get(row);
            switch (column) {
                case 0:
                    return row + 1;
                case 1:
                    return detail.getMaHang();
                case 2:
                    return detail.getLoaiHang();
                case 3:
                    return detail.getTenHang();
                case 4:
                    return layTenThuCung(detail);
                case 5:
                    return detail.getSoLuong();
                case 6:
                    return formatMoney(detail.getDonGia()) + " ₫";
                case 7:
                    return formatMoney(tinhThanhTienChuaGiam(detail)) + " ₫";
                default:
                    return "";
            }
        }

        private void setDetails(List<ChiTietHoaDon> details) {
            this.details = List.copyOf(details);
            fireTableDataChanged();
        }
    }

    private static class WrappedCellRenderer extends JLabel implements TableCellRenderer {
        private WrappedCellRenderer() {
            setOpaque(true);
            setFont(new Font("Segoe UI", Font.PLAIN, 12));
            setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));
            setVerticalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            String text = value == null ? "" : value.toString();
            setText("<html>" + text.replace("&", "&amp;")
                    .replace("<", "&lt;").replace(">", "&gt;") + "</html>");
            setBackground(selected ? table.getSelectionBackground()
                    : row % 2 == 0 ? Color.WHITE : new Color(246, 249, 252));
            setForeground(selected ? table.getSelectionForeground() : table.getForeground());
            setComponentOrientation(table.getComponentOrientation());
            setHorizontalAlignment(column == 0 || column == 5
                    ? SwingConstants.CENTER
                    : column >= 6 ? SwingConstants.RIGHT : SwingConstants.LEFT);
            return this;
        }
    }
}
