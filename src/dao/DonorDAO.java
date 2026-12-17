package dao;

import exception.DataAccessException;
import model.Donor;
import model.DonorAddress;
import model.DonorContact;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================================
 * CLASS: DonorDAO
 * SYLLABUS TOPIC: Phase 3 - JDBC CRUD with PreparedStatement, ResultSet,
 *                           Typed Getters, Try-With-Resources
 * ============================================================================
 */
public class DonorDAO
{
    public boolean saveDonor(Donor donor)
    {
        String sql = "INSERT INTO donors (donor_id, name, age, gender, blood_group, weight_kg, "
                + "phone_number, email, emergency_contact, street, city, state, pincode, "
                + "available, availability_note, donation_count, last_donation_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, donor.getId());
            ps.setString(2, donor.getName());
            ps.setInt(3, donor.getAge());
            ps.setString(4, donor.getGender());
            ps.setString(5, donor.getBloodGroup());
            ps.setDouble(6, donor.getWeightKg());
            ps.setString(7, donor.getContact().getPhoneNumber());
            ps.setString(8, donor.getContact().getEmail());
            ps.setString(9, donor.getContact().getEmergencyContact());
            ps.setString(10, donor.getAddress().getStreet());
            ps.setString(11, donor.getAddress().getCity());
            ps.setString(12, donor.getAddress().getState());
            ps.setString(13, donor.getAddress().getPincode());
            ps.setBoolean(14, Boolean.TRUE.equals(donor.isAvailable()));
            ps.setString(15, donor.getAvailabilityNote());
            ps.setInt(16, donor.getDonationCount());
            ps.setString(17, donor.getHistory().getLastDonationDate());
            return ps.executeUpdate() == 1;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to insert donor into database: " + ex.getMessage(), ex);
        }
    }

    public Donor getDonorById(String donorId)
    {
        String sql = "SELECT * FROM donors WHERE donor_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, donorId);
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
            throw new DataAccessException("Failed to fetch donor from database: " + ex.getMessage(), ex);
        }
    }

    public List<Donor> getAllDonors()
    {
        String sql = "SELECT * FROM donors ORDER BY donor_id";
        List<Donor> donors = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                donors.add(mapRow(rs));
            }
            return donors;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to fetch donors from database: " + ex.getMessage(), ex);
        }
    }

    public boolean updateDonor(Donor donor)
    {
        String sql = "UPDATE donors SET age = ?, weight_kg = ?, phone_number = ?, email = ?, "
                + "street = ?, city = ?, state = ?, pincode = ?, available = ?, availability_note = ? "
                + "WHERE donor_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setInt(1, donor.getAge());
            ps.setDouble(2, donor.getWeightKg());
            ps.setString(3, donor.getContact().getPhoneNumber());
            ps.setString(4, donor.getContact().getEmail());
            ps.setString(5, donor.getAddress().getStreet());
            ps.setString(6, donor.getAddress().getCity());
            ps.setString(7, donor.getAddress().getState());
            ps.setString(8, donor.getAddress().getPincode());
            ps.setBoolean(9, Boolean.TRUE.equals(donor.isAvailable()));
            ps.setString(10, donor.getAvailabilityNote());
            ps.setString(11, donor.getId());
            return ps.executeUpdate() == 1;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to update donor in database: " + ex.getMessage(), ex);
        }
    }

    public boolean updateAvailability(String donorId, boolean available, String note)
    {
        String sql = "UPDATE donors SET available = ?, availability_note = ? WHERE donor_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setBoolean(1, available);
            ps.setString(2, note);
            ps.setString(3, donorId);
            return ps.executeUpdate() == 1;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to update donor availability: " + ex.getMessage(), ex);
        }
    }

    public boolean deleteDonor(String donorId)
    {
        String sql = "DELETE FROM donors WHERE donor_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, donorId);
            return ps.executeUpdate() == 1;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to delete donor from database: " + ex.getMessage(), ex);
        }
    }

    private Donor mapRow(ResultSet rs) throws SQLException
    {
        DonorContact contact = new DonorContact(
                rs.getString("phone_number"),
                rs.getString("email"),
                rs.getString("emergency_contact")
        );
        DonorAddress address = new DonorAddress(
                rs.getString("street"),
                rs.getString("city"),
                rs.getString("state"),
                rs.getString("pincode")
        );
        boolean available = rs.getBoolean("available");
        Donor donor = new Donor(
                rs.getString("donor_id"),
                rs.getString("name"),
                rs.getInt("age"),
                rs.getString("gender"),
                contact,
                address,
                rs.getString("blood_group"),
                Double.valueOf(rs.getDouble("weight_kg")),
                Boolean.valueOf(available)
        );
        donor.updateAvailability(available, rs.getString("availability_note"));
        donor.setDonationCount(Integer.valueOf(rs.getInt("donation_count")));
        donor.getHistory().setLastDonationDate(rs.getString("last_donation_date"));
        return donor;
    }
}
