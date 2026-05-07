package com.alice.cafe.dao;

import com.alice.cafe.database.DBConnection;
import com.alice.cafe.model.Topping;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ToppingDAO {

    // Tự sinh mã TP01, TP02...
    private String generateNextID() {
        String sql = "SELECT ma_topping FROM TOPPING ORDER BY ma_topping DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                String lastID = rs.getString("ma_topping");
                // Cắt chữ TP, lấy số rồi cộng 1
                int number = Integer.parseInt(lastID.substring(2)) + 1;
                return String.format("TP%02d", number);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return "TP01";
    }

    public List<Topping> getAll() {
        List<Topping> list = new ArrayList<>();
        String sql = "SELECT * FROM TOPPING";
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Topping(
                        rs.getString("ma_topping"),
                        rs.getString("ten_topping"),
                        rs.getDouble("gia_topping")
                ));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public boolean insert(Topping tp) {
        String sql = "INSERT INTO TOPPING (ma_topping, ten_topping, gia_topping) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, generateNextID());
            ps.setString(2, tp.getTenTopping());
            ps.setDouble(3, tp.getGiaTopping());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { return false; }
    }

    public boolean update(Topping tp) {
        String sql = "UPDATE TOPPING SET ten_topping=?, gia_topping=? WHERE ma_topping=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tp.getTenTopping());
            ps.setDouble(2, tp.getGiaTopping());
            ps.setString(3, tp.getMaTopping());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { return false; }
    }

    public boolean delete(String maTp) {
        String sql = "DELETE FROM TOPPING WHERE ma_topping=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maTp);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { return false; }
    }
}