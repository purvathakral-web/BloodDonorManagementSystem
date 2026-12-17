package dao;

import exception.DataAccessException;
import model.DonationRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================================
 * CLASS: DonationDAO
 * SYLLABUS TOPIC: Phase 3 - JDBC Transaction Management (setAutoCommit(false),
 *                           commit(), rollback()) & CRUD
 * ============================================================================
 *
 * Persists donation records and executes atomic multi-table transactions when
 * recording a donation, updating donor counts/dates, and fulfilling requests.
 */
public class DonationDAO
{
    private static final String INSERT_DONATION_SQL =
            "INSERT INTO donation_records (record_id, donor_id, donor_name, blood_group, "
                    + "units_donated, donation_date, hospital_name, remarks, request_id) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE_DONOR_STATS_SQL =
            "UPDATE donors SET donation_count = ?, last_donation_date = ? WHERE donor_id = ?";

    private static final String FULFILL_REQUEST_SQL =
            "UPDATE blood_requests SET status = 'FULFILLED' WHERE request_id = ? AND status = 'PENDING'";

    /**
     * Atomically records a donation, updates donor statistics, and (when provided)
     * marks the target PENDING blood request as FULFILLED in one JDBC transaction.
     */
    public boolean recordDonationTransaction(DonationRecord record,
                                             int updatedDonationCount,
                                             String lastDonationDate,
                                             String optionalRequestId)
    {
        try (Connection con = DBConnection.getConnection())
        {
            con.setAutoCommit(false);

            try (PreparedStatement insertStmt = con.prepareStatement(INSERT_DONATION_SQL);
                 PreparedStatement updateDonorStmt = con.prepareStatement(UPDATE_DONOR_STATS_SQL))
            {
                insertStmt.setString(1, record.getRecordId());
                insertStmt.setString(2, record.getDonorId());
                insertStmt.setString(3, record.getDonorName());
                insertStmt.setString(4, record.getBloodGroup());
                insertStmt.setInt(5, record.getUnitsDonated());
                insertStmt.setString(6, record.getDonationDate());
                insertStmt.setString(7, record.getHospitalName());
                insertStmt.setString(8, record.getRemarks());
                if (optionalRequestId != null && !optionalRequestId.trim().isEmpty())
                {
                    insertStmt.setString(9, optionalRequestId.trim().toUpperCase());
                }
                else
                {
                    insertStmt.setNull(9, Types.VARCHAR);
                }

                if (insertStmt.executeUpdate() != 1)
                {
                    con.rollback();
                    return false;
                }

                updateDonorStmt.setInt(1, updatedDonationCount);
                updateDonorStmt.setString(2, lastDonationDate);
                updateDonorStmt.setString(3, record.getDonorId());
                if (updateDonorStmt.executeUpdate() != 1)
                {
                    con.rollback();
                    return false;
                }

                if (optionalRequestId != null && !optionalRequestId.trim().isEmpty())
                {
                    try (PreparedStatement fulfillStmt = con.prepareStatement(FULFILL_REQUEST_SQL))
                    {
                        fulfillStmt.setString(1, optionalRequestId.trim().toUpperCase());
                        if (fulfillStmt.executeUpdate() != 1)
                        {
                            con.rollback();
                            throw new DataAccessException(
                                    "Request " + optionalRequestId + " is not in PENDING state or does not exist.");
                        }
                    }
                }

                con.commit();
                return true;
            }
            catch (SQLException | RuntimeException ex)
            {
                con.rollback();
                throw ex;
            }
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Atomic donation transaction failed: " + ex.getMessage(), ex);
        }
    }

    public List<DonationRecord> getDonationsByDonorId(String donorId)
    {
        String sql = "SELECT record_id, donor_id, donor_name, blood_group, units_donated, "
                + "donation_date, hospital_name, remarks, request_id "
                + "FROM donation_records WHERE donor_id = ? ORDER BY record_id";
        List<DonationRecord> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql))
        {
            ps.setString(1, donorId);
            try (ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    list.add(mapRow(rs));
                }
            }
            return list;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to fetch donor donation records: " + ex.getMessage(), ex);
        }
    }

    public List<DonationRecord> getAllDonations()
    {
        String sql = "SELECT record_id, donor_id, donor_name, blood_group, units_donated, "
                + "donation_date, hospital_name, remarks, request_id "
                + "FROM donation_records ORDER BY record_id";
        List<DonationRecord> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                list.add(mapRow(rs));
            }
            return list;
        }
        catch (SQLException ex)
        {
            throw new DataAccessException("Failed to fetch all donation records: " + ex.getMessage(), ex);
        }
    }

    private DonationRecord mapRow(ResultSet rs) throws SQLException
    {
        return new DonationRecord(
                rs.getString("record_id"),
                rs.getString("donor_id"),
                rs.getString("donor_name"),
                rs.getString("blood_group"),
                Integer.valueOf(rs.getInt("units_donated")),
                rs.getString("donation_date"),
                rs.getString("hospital_name"),
                rs.getString("remarks"),
                rs.getString("request_id")
        );
    }
}
