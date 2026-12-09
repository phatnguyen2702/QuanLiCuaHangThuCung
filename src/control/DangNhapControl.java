package control;

import dao.DangNhapDAO;
import entity.NhanVien;
import util.GmailSmtpSender;
import java.io.IOException;
import java.sql.SQLException;
import java.text.Normalizer;
import java.util.Locale;

public final class DangNhapControl {
    private final DangNhapDAO dao = new DangNhapDAO();

    public boolean guiMatKhauQuen(String maNhanVien, String email) throws SQLException, IOException {
        if (maNhanVien == null || maNhanVien.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập mã nhân viên!");
        }
        String emailDaTrim = email == null ? "" : email.trim();
        if (!emailDaTrim.matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")) {
            throw new IllegalArgumentException("Vui lòng nhập email hợp lệ!");
        }
        String matKhau = dao.layMatKhauQuen(maNhanVien.trim(), emailDaTrim);
        if (matKhau == null || matKhau.isEmpty()) {
            return false;
        }

        String noiDung = "Mã nhân viên: " + maNhanVien.trim()
                + "\nMật khẩu hiện tại: " + matKhau
                + "\n\nNếu bạn không yêu cầu email này, hãy bỏ qua và báo quản lý cửa hàng.";
        GmailSmtpSender.send(emailDaTrim, "[PETSHOPPRO] Mật khẩu hiện tại của bạn", noiDung);
        return true;
    }

    public NhanVien dangNhap(String taiKhoanNhap, char[] matKhau) throws SQLException {
        String ten = taiKhoanNhap == null ? "" : taiKhoanNhap.trim().toLowerCase(java.util.Locale.ROOT);
        if (ten.isEmpty())
            throw new IllegalArgumentException("Vui lòng nhập tài khoản!");
        if (matKhau == null || matKhau.length == 0)
            throw new IllegalArgumentException("Vui lòng nhập mật khẩu!");
        return dao.xacThuc(ten, new String(matKhau));
    }

    public String chuanHoaTaiKhoan(String text) {
        return (text == null ? "" : text).toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    public static String taoTaiKhoan(String hoTen, String maNhanVien) {
        if (hoTen == null || maNhanVien == null || maNhanVien.length() < 3)
            return "";

        String ten = Normalizer.normalize(hoTen, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('đ', 'd').replace('Đ', 'D')
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", "");
        return ten + maNhanVien.substring(maNhanVien.length() - 3);
    }

}
