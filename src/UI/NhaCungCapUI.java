package UI;

import UI.TrangChuUI.UIStyle;
import control.NhapKhoControl;
import entity.NhaCungCap;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;

public class NhaCungCapUI extends JFrame {
    private final DefaultTableModel model = new DefaultTableModel(
            new String[] { "Mã NCC", "Tên nhà cung cấp", "Số điện thoại", "Email", "Địa chỉ" }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblNhaCungCap = new JTable(model);
    private final JTextField txtTim = UIStyle.o(20);
    private ArrayList<NhaCungCap> dsNhaCungCap = new ArrayList<>();

    public NhaCungCapUI() {
        setLayout(new BorderLayout(0, 12));
        getContentPane().setBackground(UIStyle.LIGHT_BLUE);
        ((JPanel) getContentPane()).setBorder(new EmptyBorder(20, 25, 20, 25));

        JLabel lblTieuDe = new JLabel("Quản lý nhà cung cấp");
        lblTieuDe.setFont(UIStyle.font(Font.BOLD, 26));
        JButton btnThem = UIStyle.nutXanh("+ Thêm nhà cung cấp");
        btnThem.addActionListener(e -> themNhaCungCap());
        JPanel pnlDau = new JPanel(new BorderLayout());
        pnlDau.setOpaque(false);
        pnlDau.add(lblTieuDe, BorderLayout.WEST);
        pnlDau.add(btnThem, BorderLayout.EAST);
        add(pnlDau, BorderLayout.NORTH);

        JPanel pnlThe = UIStyle.the();
        pnlThe.setLayout(new BorderLayout(0, 12));
        JPanel pnlCongCu = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        pnlCongCu.setOpaque(false);
        JButton btnTim = UIStyle.nutChinh("Tải lại danh sách");
        btnTim.addActionListener(e -> napLai());
        txtTim.addActionListener(e -> napLai());
        pnlCongCu.add(UIStyle.nhan("Tìm theo mã hoặc tên:"));
        pnlCongCu.add(txtTim);
        pnlCongCu.add(btnTim);
        UIStyle.taoBang(tblNhaCungCap, 0, 1, 2, 3, 4);
        pnlThe.add(pnlCongCu, BorderLayout.NORTH);
        pnlThe.add(UIStyle.cuon(tblNhaCungCap), BorderLayout.CENTER);
        add(pnlThe, BorderLayout.CENTER);
        napLai();
    }

    public void napLai() {
        dsNhaCungCap = NhapKhoControl.layDanhSachNhaCungCap();
        String tuKhoa = txtTim.getText().trim().toLowerCase();
        model.setRowCount(0);
        for (NhaCungCap ncc : dsNhaCungCap) {
            String ma = giaTri(ncc.getMaNhaCungCap());
            String ten = giaTri(ncc.getTenNhaCungCap());
            if (!tuKhoa.isEmpty() && !ma.toLowerCase().contains(tuKhoa)
                    && !ten.toLowerCase().contains(tuKhoa))
                continue;
            model.addRow(new Object[] { ma, ten, ncc.getSoDienThoai(), ncc.getEmail(), ncc.getDiaChi() });
        }
    }

    private static String giaTri(String s) {
        return s == null ? "" : s;
    }

    private void themNhaCungCap() {
        try {
            NhaCungCapDialog dlg = new NhaCungCapDialog(
                    SwingUtilities.getWindowAncestor(this), NhapKhoControl.taoMaNhaCungCapMoi());
            dlg.setVisible(true);
            if (dlg.daLuu())
                napLai();
        } catch (Exception ex) {
            UIStyle.loi(this, ex);
        }
    }

    private static class NhaCungCapDialog extends JDialog {
        private final JTextField txtMa = UIStyle.o(22);
        private final JTextField txtTen = UIStyle.o(22);
        private final JTextField txtSdt = UIStyle.o(22);
        private final JTextField txtEmail = UIStyle.o(22);
        private final JTextField txtDiaChi = UIStyle.o(22);
        private boolean daLuu;

        NhaCungCapDialog(Window cha, String maMoi) {
            super(cha, "Thêm nhà cung cấp", ModalityType.APPLICATION_MODAL);
            JPanel pnlForm = new JPanel(new GridBagLayout());
            pnlForm.setBorder(new EmptyBorder(20, 25, 10, 25));
            UIStyle.hang(pnlForm, 0, "Mã NCC", txtMa, false);
            UIStyle.hang(pnlForm, 1, "Tên NCC", txtTen, false);
            UIStyle.hang(pnlForm, 2, "Số điện thoại", txtSdt, false);
            UIStyle.hang(pnlForm, 3, "Email", txtEmail, false);
            UIStyle.hang(pnlForm, 4, "Địa chỉ", txtDiaChi, false);
            txtMa.setText(maMoi);
            txtMa.setEditable(false);
            txtMa.setBackground(UIStyle.READONLY);

            JButton btnHuy = UIStyle.nutPhu("Hủy");
            JButton btnLuu = UIStyle.nutXanh("Lưu");
            btnHuy.addActionListener(e -> dispose());
            btnLuu.addActionListener(e -> luu());
            JPanel pnlNut = UIStyle.hangNut(btnHuy, btnLuu);
            pnlNut.setBorder(new EmptyBorder(5, 25, 20, 25));
            setLayout(new BorderLayout());
            add(pnlForm, BorderLayout.CENTER);
            add(pnlNut, BorderLayout.SOUTH);
            getRootPane().setDefaultButton(btnLuu);
            pack();
            setResizable(false);
            setLocationRelativeTo(cha);
        }

        private void luu() {
            String ma = txtMa.getText().trim();
            String ten = txtTen.getText().trim();
            String sdt = txtSdt.getText().trim();
            String email = txtEmail.getText().trim();
            String diaChi = txtDiaChi.getText().trim();
            if (ma.isEmpty() || ten.isEmpty()) {
                UIStyle.canhBao(this, "Vui lòng nhập mã và tên nhà cung cấp.");
                return;
            }
            if (ten.length() > 50 || sdt.length() > 15 || email.length() > 50 || diaChi.length() > 50) {
                UIStyle.canhBao(this, "Độ dài tối đa: tên 50, SĐT 15, email 50, địa chỉ 50 ký tự.");
                return;
            }
            if (!sdt.isEmpty() && !sdt.matches("[0-9+ .-]+")) {
                UIStyle.canhBao(this, "Số điện thoại chỉ gồm chữ số.");
                return;
            }
            if (!email.isEmpty() && !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                UIStyle.canhBao(this, "Email chưa đúng định dạng.");
                return;
            }

            NhaCungCap ncc = new NhaCungCap(ma, ten, nullNeuRong(sdt), nullNeuRong(email), nullNeuRong(diaChi));
            try {
                if (!NhapKhoControl.themNhaCungCap(ncc))
                    throw new IllegalStateException("Không thêm được nhà cung cấp.");
                daLuu = true;
                dispose();
            } catch (Exception ex) {
                UIStyle.loi(this, ex);
            }
        }

        private static String nullNeuRong(String s) {
            return s.isEmpty() ? null : s;
        }

        boolean daLuu() {
            return daLuu;
        }
    }
}
