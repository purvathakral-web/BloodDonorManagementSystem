package dao;

import exception.DataAccessException;
import model.DonorAddress;
import model.DonorContact;
import model.Hospital;
import model.Patient;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================================
 * CLASS: PatientDAO
 * SYLLABUS TOPIC: Phase 3 - JDBC CRUD with PreparedStatement & ResultSet Joins
 * ============================================================================
 */
public class PatientDAO
{
    public boolean savePatient(Patient patient)
    {
        String sql = "INSERT INTO patients (patient_id, name, age, gender, phone_number, email, city, "
                + "required_blood_group, medical_reason, hospital_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, patient.getId());
            ps.setString(2, patient.getName());
            ps.setInt(3, patient.getAge());
            ps.setString(4, patient.getGender());
            ps.setString(5, patient.getContact() != null ? patient.getContact().getPhoneNumber() : "");
            ps.setString(6, patient.getContact() != null ? patient.getContact().getEmail() : "");
            ps.setString(7, patient.getAddress() != null ? patient.getAddress().getCity() : "");
            ps.setString(8, patient.getRequiredBloodGroup());
            ps.setString(9, patient.getMedicalReason());
            if (patient.getHospital() != null && patient.getHospital().getHospitalId() != null)
            {
                ps.setString(10, patient.getHospital().getHospitalId());
            }
            else
            {
                ps.setNull(10, Types.VARCHAR);
            }
            return ps.executeUpdate() == 1;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to save patient: " + ex.getMessage(), ex);
        }
    }

    public Patient getPatientById(String patientId)
    {
        String sql = "SELECT p.patient_id, p.name, p.age, p.gender, p.phone_number, p.email, p.city, "
                + "p.required_blood_group, p.medical_reason, "
                + "h.hospital_id, h.hospital_name, h.city AS hospital_city, h.contact_number, h.emergency_ward_available "
                + "FROM patients p LEFT JOIN hospitals h ON p.hospital_id = h.hospital_id "
                + "WHERE p.patient_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, patientId);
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
            throw new DataAccessException("Failed to fetch patient: " + ex.getMessage(), ex);
        }
    }

    public List<Patient> getAllPatients()
    {
        String sql = "SELECT p.patient_id, p.name, p.age, p.gender, p.phone_number, p.email, p.city, "
                + "p.required_blood_group, p.medical_reason, "
                + "h.hospital_id, h.hospital_name, h.city AS hospital_city, h.contact_number, h.emergency_ward_available "
                + "FROM patients p LEFT JOIN hospitals h ON p.hospital_id = h.hospital_id "
                + "ORDER BY p.patient_id";
        List<Patient> patients = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                patients.add(mapRow(rs));
            }
            return patients;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to fetch all patients: " + ex.getMessage(), ex);
        }
    }

    public boolean deletePatient(String patientId)
    {
        String sql = "DELETE FROM patients WHERE patient_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, patientId);
            return ps.executeUpdate() == 1;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to delete patient: " + ex.getMessage(), ex);
        }
    }

    private Patient mapRow(ResultSet rs) throws SQLException
    {
        Hospital hospital = null;
        String hospitalId = rs.getString("hospital_id");
        if (hospitalId != null)
        {
            hospital = new Hospital(
                    hospitalId,
                    rs.getString("hospital_name"),
                    rs.getString("hospital_city"),
                    rs.getString("contact_number"),
                    rs.getBoolean("emergency_ward_available")
            );
        }
        String phone = rs.getString("phone_number");
        String email = rs.getString("email");
        String city = rs.getString("city");
        return new Patient(
                rs.getString("patient_id"),
                rs.getString("name"),
                rs.getInt("age"),
                rs.getString("gender"),
                new DonorContact(phone, email, phone),
                new DonorAddress("Hospital Ward", city, "India", "000000"),
                rs.getString("required_blood_group"),
                rs.getString("medical_reason"),
                hospital
        );
    }
}
