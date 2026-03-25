
import java.sql.*;
import java.util.Scanner;

public class TransferMoney {
    private static final String CONNECTION_STRING = "jdbc:mysql://localhost:3306/thucHanh_ss14_advanced";
    private static final String USERNAME = "root";
    private static final String PASSWORD = "123456789";

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("Nhập AccountId người gửi: ");
        String sendUser = scanner.nextLine().trim();
        System.out.print("Nhập AccountId người nhận: ");
        String receiveUser = scanner.nextLine().trim();
        System.out.print("Nhập số tiền chuyển: ");
        double amount = scanner.nextDouble();

        transferMoney(sendUser, receiveUser, amount);
    }

    public static void transferMoney(String sendId, String receiveId, double amount) {
        if (amount <= 0) {
            System.out.println("Số tiền chuyển phải lớn hơn 0");
            return;
        }

        try (Connection conn = DriverManager.getConnection(CONNECTION_STRING, USERNAME, PASSWORD)) {
            conn.setAutoCommit(false);

            try {
                String checkSql = "SELECT Balance FROM Accounts WHERE AccountId = ?";
                try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                    ps.setString(1, sendId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Tài khoản gửi không tồn tại");
                        }
                        double currentBalance = rs.getDouble("Balance");
                        if (currentBalance < amount) {
                            throw new SQLException("Số dư không đủ");
                        }
                    }
                }
                String callSql = "{call sp_UpdateBalance(?, ?)}";

                //phía người gửi
                try (CallableStatement cs1 = conn.prepareCall(callSql)) {
                    cs1.setString(1, sendId);
                    cs1.setDouble(2, -amount);
                    cs1.executeUpdate();
                }

                // phía người nhận
                try (CallableStatement cs2 = conn.prepareCall(callSql)) {
                    cs2.setString(1, receiveId);
                    cs2.setDouble(2, amount);
                    cs2.executeUpdate();
                }
                conn.commit();
                System.out.println("Chuyển khoản thành công");

                displayAccounts(conn, sendId, receiveId);

            } catch (SQLException e) {
                conn.rollback();
                System.out.println("Chuyển khoản thất bại");
            }

        } catch (SQLException e) {
            System.out.println("Lỗi kết nối");
        }
    }

    private static void displayAccounts(Connection conn, String sendId, String receiveId) throws SQLException {
        String query = "SELECT AccountId, FullName, Balance FROM Accounts WHERE AccountId IN (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, sendId);
            ps.setString(2, receiveId);

            try (ResultSet rs = ps.executeQuery()) {
                System.out.printf("%-10s %-20s %15s%n", "AccountId", "FullName", "Balance");
                while (rs.next()) {
                    System.out.printf("%-10s %-20s %15.2f%n",
                            rs.getString("AccountId"),
                            rs.getString("FullName"),
                            rs.getDouble("Balance"));
                }
            }
        }
    }
}