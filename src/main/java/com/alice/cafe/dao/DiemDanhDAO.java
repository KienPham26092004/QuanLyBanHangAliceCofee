package com.alice.cafe.dao;

import com.alice.cafe.database.DBConnection;
import com.alice.cafe.model.DiemDanh;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class DiemDanhDAO {

    public boolean deleteDiemDanh(String maNV, java.sql.Timestamp gioVao) {
        String sql = "DELETE FROM DIEM_DANH WHERE ma_nhan_vien = ? AND gio_vao = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, maNV);
            ps.setTimestamp(2, gioVao);

            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }


    public List<DiemDanh> getDiemDanhTheoKhoangNgay(java.sql.Date tuNgay, java.sql.Date denNgay) {
        List<DiemDanh> list = new ArrayList<>();
        String sql = "SELECT dd.*, nv.ho_ten FROM DIEM_DANH dd " +
                "JOIN NHAN_VIEN nv ON dd.ma_nhan_vien = nv.ma_nhan_vien " +
                "WHERE dd.ngay_lam_viec BETWEEN ? AND ? " +
                "ORDER BY dd.ngay_lam_viec DESC, dd.gio_vao DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, tuNgay);
            ps.setDate(2, denNgay);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                DiemDanh dd = new DiemDanh();
                dd.setMaDiemDanh(rs.getString("ma_diem_danh"));
                dd.setMaNhanVien(rs.getString("ma_nhan_vien"));
                dd.setHoTenNV(rs.getString("ho_ten"));
                dd.setNgayLamViec(rs.getDate("ngay_lam_viec"));
                dd.setGioVao(rs.getTimestamp("gio_vao"));
                dd.setGioRa(rs.getTimestamp("gio_ra"));
                dd.setGhiChu(rs.getString("ghi_chu"));
                dd.setHinhAnhCheckin(rs.getString("hinh_anh_checkin"));
                dd.setHinhAnhCheckout(rs.getString("hinh_anh_checkout"));
                list.add(dd);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }
}