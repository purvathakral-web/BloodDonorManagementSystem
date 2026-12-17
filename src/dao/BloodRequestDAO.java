package dao;

import exception.DataAccessException;
import model.BloodRequest;
import model.DonorAddress;
import model.DonorContact;
import model.Hospital;
import model.Patient;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================================
 * CLASS: BloodRequestDAO
 * SYLLABUS TOPIC: Phase 3 - JDBC CRUD with PreparedStatement & Multi-Table Joins
 * ============================================================================
 */
public class BloodRequestDAO
{
    public boolean saveBloodRequest(BloodRequest request)
    {
        String sql = "INSERT INTO blood_requests (request_id, patient_id, hospital_id, "
                + "required_blood_group, units_required, urgency_level, status, request_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, request.getRequestId());
            ps.setString(2, request.getPatient().getId());
            ps.setString(3, request.getHospital().getHospitalId());
            ps.setString(4, request.getRequiredBloodGroup());
            ps.setInt(5, request.getUnitsRequired());
            ps.setString(6, request.getUrgencyLevel());
            ps.setString(7, request.getStatus());
            ps.setString(8, request.getRequestDate());
            return ps.executeUpdate() == 1;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to save blood request: " + ex.getMessage(), ex);
        }
    }

    public BloodRequest getBloodRequestById(String requestId)
    {
        String sql = baseSelectSql() + " WHERE br.request_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, requestId);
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
            throw new DataAccessException("Failed to fetch blood request: " + ex.getMessage(), ex);
        }
    }

    public List<BloodRequest> getAllBloodRequests()
    {
        String sql = baseSelectSql() + " ORDER BY br.request_id";
        List<BloodRequest> requests = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                requests.add(mapRow(rs));
            }
            return requests;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to fetch all blood requests: " + ex.getMessage(), ex);
        }
    }

    public boolean updateStatus(String requestId, String status)
    {
        String sql = "UPDATE blood_requests SET status = ? WHERE request_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, status);
            ps.setString(2, requestId);
            return ps.executeUpdate() == 1;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to update blood request status: " + ex.getMessage(), ex);
        }
    }

    private String baseSelectSql()
    {
        return "SELECT br.request_id, br.required_blood_group, br.units_required, br.urgency_level, "
                + "br.status, br.request_date, "
                + "p.patient_id, p.name AS patient_name, p.age AS patient_age, p.gender AS patient_gender, "
                + "p.phone_number AS patient_phone, p.email AS patient_email, p.city AS patient_city, p.medical_reason, "
                + "h.hospital_id, h.hospital_name, h.city AS hospital_city, h.contact_number, h.emergency_ward_available "
                + "FROM blood_requests br "
                + "JOIN patients p ON br.patient_id = p.patient_id "
                + "JOIN hospitals h ON br.hospital_id = h.hospital_id";
    }

    private BloodRequest mapRow(ResultSet rs) throws SQLException
    {
        Hospital hospital = new Hospital(
                rs.getString("hospital_id"),
                rs.getString("hospital_name"),
                rs.getString("hospital_city"),
                rs.getString("contact_number"),
                rs.getBoolean("emergency_ward_available")
        );
        Patient patient = new Patient(
                rs.getString("patient_id"),
                rs.getString("patient_name"),
                rs.getInt("patient_age"),
                rs.getString("patient_gender"),
                new DonorContact(rs.getString("patient_phone"), rs.getString("patient_email"), rs.getString("patient_phone")),
                new DonorAddress("Hospital Campus", rs.getString("patient_city"), "India", "000000"),
                rs.getString("required_blood_group"),
                rs.getString("medical_reason"),
                hospital
        );
        BloodRequest request = new BloodRequest(
                rs.getString("request_id"),
                patient,
                hospital,
                rs.getString("required_blood_group"),
                Integer.valueOf(rs.getInt("units_required")),
                rs.getString("urgency_level"),
                rs.getString("request_date")
        );
        request.setStatus(rs.getString("status"));
        return request;
    }
}
