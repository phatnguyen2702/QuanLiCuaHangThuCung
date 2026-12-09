package util;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

public final class GmailSmtpSender {
    private static final String SMTP_HOST = "smtp.gmail.com";
    private static final int SMTP_PORT = 465;

    private GmailSmtpSender() {
    }

    public static void send(String recipient, String subject, String body) throws IOException {
        String sender = System.getenv("PETSHOP_GMAIL_USER");
        String appPassword = System.getenv("PETSHOP_GMAIL_APP_PASSWORD");
        if (sender == null || sender.isBlank() || appPassword == null || appPassword.isBlank()) {
            throw new IOException(
                    "Thiếu biến môi trường PETSHOP_GMAIL_USER hoặc PETSHOP_GMAIL_APP_PASSWORD.");
        }

        sender = sender.trim();
        if (!isEmail(sender) || !isEmail(recipient)) {
            throw new IOException("Địa chỉ email gửi hoặc nhận không hợp lệ.");
        }
        appPassword = appPassword.replaceAll("\\s", "");

        try (SSLSocket socket = (SSLSocket) SSLSocketFactory.getDefault().createSocket()) {
            socket.connect(new InetSocketAddress(SMTP_HOST, SMTP_PORT), 15000);
            socket.setSoTimeout(15000);

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
                    BufferedWriter writer = new BufferedWriter(
                            new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.US_ASCII))) {
                expectReply(reader, 220);
                command(writer, reader, "EHLO localhost", 250);
                command(writer, reader, "AUTH LOGIN", 334);
                command(writer, reader, encode(sender), 334);
                command(writer, reader, encode(appPassword), 235);
                command(writer, reader, "MAIL FROM:<" + sender + ">", 250);
                command(writer, reader, "RCPT TO:<" + recipient + ">", 250, 251);
                command(writer, reader, "DATA", 354);

                writer.write("From: <" + sender + ">\r\n");
                writer.write("To: <" + recipient + ">\r\n");
                writer.write("Subject: =?UTF-8?B?" + encode(subject) + "?=\r\n");
                writer.write("MIME-Version: 1.0\r\n");
                writer.write("Content-Type: text/plain; charset=UTF-8\r\n");
                writer.write("Content-Transfer-Encoding: base64\r\n\r\n");
                writer.write(Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII))
                        .encodeToString(body.getBytes(StandardCharsets.UTF_8)));
                writer.write("\r\n.\r\n");
                writer.flush();
                expectReply(reader, 250);

                writer.write("QUIT\r\n");
                writer.flush();
            }
        }
    }

    private static void command(BufferedWriter writer, BufferedReader reader, String command, int... expectedCodes)
            throws IOException {
        writer.write(command);
        writer.write("\r\n");
        writer.flush();
        expectReply(reader, expectedCodes);
    }

    private static void expectReply(BufferedReader reader, int... expectedCodes) throws IOException {
        String line = reader.readLine();
        if (line == null || line.length() < 3) {
            throw new IOException("Máy chủ Gmail trả về phản hồi SMTP không hợp lệ.");
        }

        int responseCode;
        try {
            responseCode = Integer.parseInt(line.substring(0, 3));
        } catch (NumberFormatException ex) {
            throw new IOException("Máy chủ Gmail trả về phản hồi SMTP không hợp lệ.", ex);
        }

        while (line.length() > 3 && line.charAt(3) == '-') {
            line = reader.readLine();
            if (line == null || line.length() < 3) {
                throw new IOException("Máy chủ Gmail trả về phản hồi SMTP không đầy đủ.");
            }
        }

        for (int expectedCode : expectedCodes) {
            if (responseCode == expectedCode) {
                return;
            }
        }
        throw new IOException("Máy chủ Gmail từ chối yêu cầu (mã SMTP " + responseCode + ").");
    }

    private static String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean isEmail(String value) {
        return value != null && value.matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    }
}
