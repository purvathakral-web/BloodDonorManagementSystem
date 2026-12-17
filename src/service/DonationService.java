package service;

import collection.DonorHistoryManager;
import collection.DonorMapManager;
import dao.DonationDAO;
import exception.BloodRequestNotFoundException;
import exception.DonorNotFoundException;
import exception.InvalidDonorDetailsException;
import model.BloodGroupManager;
import model.BloodRequest;
import model.DonationRecord;
import model.Donor;
import utility.IDGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;

/**
 * ============================================================================
 * CLASS: DonationService
 * SYLLABUS TOPIC: Unit 1B - StringBuffer (Mutable Audit Log), Wrapper Classes
 *                 Unit 1C - Checked & Unchecked Exceptions
 *                 Unit 2  - ArrayList, HashMap, ListIterator Reverse Traversal
 *                 Phase 3 - Synchronized Donations & Atomic JDBC Transactions
 * ============================================================================
 */
public class DonationService
{
    private final DonorMapManager donorMapManager;
    private final DonorHistoryManager historyManager;
    private final BloodRequestService bloodRequestService;
    private final StringBuffer donationAuditLog;

    private DonationDAO donationDAO;
    private boolean onlineMode;

    public DonationService(DonorMapManager donorMapManager,
                           DonorHistoryManager historyManager,
                           BloodRequestService bloodRequestService)
    {
        this.donorMapManager = donorMapManager;
        this.historyManager = historyManager;
        this.bloodRequestService = bloodRequestService;
        this.donationAuditLog = new StringBuffer();
        this.onlineMode = false;
    }

    public void configurePersistence(DonationDAO donationDAO, boolean onlineMode)
    {
        this.donationDAO = donationDAO;
        this.onlineMode = onlineMode;
    }

    /**
     * Thread-safe, atomic blood donation recording across collections and MySQL.
     */
    public synchronized DonationRecord recordDonation(String donorId, int unitsDonated,
                                                      String donationDate, String hospitalName,
                                                      String remarks, String optionalRequestId)
            throws DonorNotFoundException, BloodRequestNotFoundException
    {
        Donor donor = donorMapManager.getDonorById(donorId);
        if (donor == null)
        {
            throw new DonorNotFoundException(donorId, "Donor not found with ID: " + donorId);
        }
        if (unitsDonated <= 0 || unitsDonated > 2)
        {
            throw new InvalidDonorDetailsException("Units donated in a single session must be 1 or 2.");
        }
        donor.refreshEligibility();
        if (!Boolean.TRUE.equals(donor.getEligibility().isEligible()))
        {
            throw new InvalidDonorDetailsException(
                    "Donor " + donor.getId() + " is not currently eligible: " + donor.getEligibility().getReason());
        }

        BloodRequest targetRequest = null;
        String cleanRequestId = (optionalRequestId != null && !optionalRequestId.trim().isEmpty())
                ? optionalRequestId.trim().toUpperCase()
                : null;

        if (cleanRequestId != null)
        {
            targetRequest = bloodRequestService.getRequestById(cleanRequestId);
            if (!"PENDING".equalsIgnoreCase(targetRequest.getStatus()))
            {
                throw new InvalidDonorDetailsException(
                        "Blood request " + targetRequest.getRequestId()
                                + " has status '" + targetRequest.getStatus()
                                + "' and cannot be fulfilled again.");
            }
            if (!BloodGroupManager.canDonateTo(donor.getBloodGroup(), targetRequest.getRequiredBloodGroup()))
            {
                throw new InvalidDonorDetailsException(
                        "Incompatible blood group! Donor (" + donor.getBloodGroup()
                                + ") cannot donate to Request " + targetRequest.getRequestId()
                                + " (" + targetRequest.getRequiredBloodGroup() + ").");
            }
        }

        String cleanDate = (donationDate != null && !donationDate.trim().isEmpty())
                ? donationDate.trim()
                : "2026-12-14";
        String cleanHospital = (hospitalName != null && !hospitalName.trim().isEmpty())
                ? hospitalName.trim()
                : "General Blood Bank";

        DonationRecord record = new DonationRecord(
                IDGenerator.nextDonationId(),
                donor.getId(),
                donor.getName(),
                donor.getBloodGroup(),
                Integer.valueOf(unitsDonated),
                cleanDate,
                cleanHospital,
                remarks,
                cleanRequestId);

        if (onlineMode && donationDAO != null)
        {
            int projectedCount = donor.getDonationCount().intValue() + 1;
            donationDAO.recordDonationTransaction(record, projectedCount, cleanDate, cleanRequestId);
        }

        donor.recordDonation(record);
        historyManager.addDonationRecord(record);
        if (targetRequest != null)
        {
            targetRequest.setStatus("FULFILLED");
        }
        appendAuditEntry(record);

        return record;
    }

    public synchronized void loadExistingDonation(DonationRecord record)
    {
        if (record == null || record.getRecordId() == null)
        {
            return;
        }
        historyManager.addDonationRecord(record);
        Donor donor = donorMapManager.getDonorById(record.getDonorId());
        if (donor != null)
        {
            donor.getHistory().addRecord(record);
            if (donor.getDonationCount().intValue() < donor.getHistory().getTotalDonations())
            {
                donor.setDonationCount(Integer.valueOf(donor.getHistory().getTotalDonations()));
            }
        }
        IDGenerator.syncDonationCounter(record.getRecordId());
        appendAuditEntry(record);
    }

    public ArrayList<DonationRecord> getDonationsForDonor(String donorId) throws DonorNotFoundException
    {
        Donor donor = donorMapManager.getDonorById(donorId);
        if (donor == null)
        {
            throw new DonorNotFoundException(donorId, "Donor not found with ID: " + donorId);
        }
        return historyManager.getRecordsForDonor(donor.getId());
    }

    /**
     * Uses ListIterator to traverse a donor's donation history in reverse (newest first).
     */
    public List<DonationRecord> getDonationsForDonorReverse(String donorId) throws DonorNotFoundException
    {
        ArrayList<DonationRecord> records = getDonationsForDonor(donorId);
        List<DonationRecord> reversed = new ArrayList<>();
        ListIterator<DonationRecord> listIterator = records.listIterator(records.size());
        while (listIterator.hasPrevious())
        {
            reversed.add(listIterator.previous());
        }
        return reversed;
    }

    public ArrayList<DonationRecord> getAllDonationRecords()
    {
        return historyManager.getAllDonationRecords();
    }

    public String getAuditLogText()
    {
        if (donationAuditLog.length() == 0)
        {
            return "  No donation audit log entries yet.";
        }
        return donationAuditLog.toString();
    }

    public void clearAuditLog()
    {
        donationAuditLog.setLength(0);
    }

    public void loadSampleDonations()
    {
        try
        {
            recordDonation("DNR-1001", 1, "2026-10-15", "Apollo Health Center",
                    "Voluntary Blood Camp", null);
            recordDonation("DNR-1002", 1, "2026-11-05", "Manipal Hospital",
                    "Regular Donor", null);
        }
        catch (DonorNotFoundException | BloodRequestNotFoundException ex)
        {
            System.out.println("Warning while loading sample donations: " + ex.getMessage());
        }
    }

    private void appendAuditEntry(DonationRecord record)
    {
        donationAuditLog.append("[LOG] ")
                .append(record.getRecordId())
                .append(" | ")
                .append(record.getDonationDate())
                .append(" | Donor: ")
                .append(record.getDonorId())
                .append(" (")
                .append(record.getBloodGroup())
                .append(") donated ")
                .append(record.getUnitsDonated())
                .append(" unit(s) at ")
                .append(record.getHospitalName());
        if (record.getRequestId() != null)
        {
            donationAuditLog.append(" [Fulfilled ").append(record.getRequestId()).append("]");
        }
        donationAuditLog.append("\n");
    }
}
