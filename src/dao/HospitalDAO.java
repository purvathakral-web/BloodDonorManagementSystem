package dao;

import exception.DataAccessException;
import model.Hospital;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================================
 * CLASS: HospitalDAO
 * SYLLABUS TOPIC: Phase 3 - JDBC CRUD with PreparedStatement & ResultSet
 * ============================================================================
 */
public class HospitalDAO
{
    public boolean saveHospital(Hospital hospital)
    {
        String sql = "INSERT INTO hospitals (hospital_id, hospital_name, city, contact_number, emergency_ward_available) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, hospital.getHospitalId());
            ps.setString(2, hospital.getHospitalName());
            ps.setString(3, hospital.getCity());
            ps.setString(4, hospital.getContactNumber());
            ps.setBoolean(5, hospital.isEmergencyWardAvailable());
            return ps.executeUpdate() == 1;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to save hospital: " + ex.getMessage(), ex);
        }
    }

    public Hospital getHospitalById(String hospitalId)
    {
        String sql = "SELECT hospital_id, hospital_name, city, contact_number, emergency_ward_available "
                + "FROM hospitals WHERE hospital_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, hospitalId);
            try (ResultSet rs = ps.executeQuery())
            {
                if (rs.next())
                {
                    return mapRow(rs);
                }
                return null;
            }
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to fetch hospital: " + ex.getMessage(), ex);
        }
    }

    public List<Hospital> getAllHospitals()
    {
        String sql = "SELECT hospital_id, hospital_name, city, contact_number, emergency_ward_available "
                + "FROM hospitals ORDER BY hospital_id";
        List<Hospital> hospitals = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                hospitals.add(mapRow(rs));
            }
            return hospitals;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to fetch all hospitals: " + ex.getMessage(), ex);
        }
    }

    public boolean deleteHospital(String hospitalId)
    {
        String sql = "DELETE FROM hospitals WHERE hospital_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, hospitalId);
            return ps.executeUpdate() == 1;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to delete hospital: " + ex.getMessage(), ex);
        }
    }

    private Hospital mapRow(ResultSet rs) throws SQLException
    {
        return new Hospital(
                rs.getString("hospital_id"),
                rs.getString("hospital_name"),
                rs.getString("city"),
                rs.getString("contact_number"),
                rs.getBoolean("emergency_ward_available")
        );
    }
}
