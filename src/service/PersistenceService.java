package service;

import collection.BloodGroupSetManager;
import collection.DonorHistoryManager;
import collection.DonorListManager;
import collection.DonorMapManager;
import collection.HospitalPatientManager;
import collection.RequestListManager;
import dao.BloodRequestDAO;
import dao.DBConnection;
import dao.DonationDAO;
import dao.DonorDAO;
import dao.HospitalDAO;
import dao.PatientDAO;
import model.BloodRequest;
import model.DonationRecord;
import model.Donor;
import model.Hospital;
import model.Patient;
import utility.BloodDonorFileHandler;
import utility.BloodDonorFileHandler.BackupSnapshot;

import java.util.List;

/**
 * ============================================================================
 * CLASS: PersistenceService
 * SYLLABUS TOPIC: Phase 3 - Dual Persistence Architecture (Online MySQL JDBC
 *                           vs Offline In-Memory Collections + File Streams)
 * ============================================================================
 *
 * Coordinates startup mode detection, database hydration, and CSV/Text/Binary/
 * Object-Serialized backup and restore workflows.
 */
public class PersistenceService
{
    private final DonorListManager donorListManager;
    private final DonorMapManager donorMapManager;
    private final BloodGroupSetManager bloodGroupSetManager;
    private final RequestListManager requestListManager;
    private final DonorHistoryManager donorHistoryManager;
    private final HospitalPatientManager hospitalPatientManager;

    private final DonorRegistrationService registrationService;
    private final DonorUpdateService updateService;
    private final DonorDeletionService deletionService;
    private final DonorAvailabilityService availabilityService;
    private final HospitalPatientService hospitalPatientService;
    private final BloodRequestService bloodRequestService;
    private final DonationService donationService;
    private final ReportService reportService;

    private final DonorDAO donorDAO;
    private final HospitalDAO hospitalDAO;
    private final PatientDAO patientDAO;
    private final BloodRequestDAO bloodRequestDAO;
    private final DonationDAO donationDAO;

    private boolean onlineMode;

    public PersistenceService(DonorListManager donorListManager,
                              DonorMapManager donorMapManager,
                              BloodGroupSetManager bloodGroupSetManager,
                              RequestListManager requestListManager,
                              DonorHistoryManager donorHistoryManager,
                              HospitalPatientManager hospitalPatientManager,
                              DonorRegistrationService registrationService,
                              DonorUpdateService updateService,
                              DonorDeletionService deletionService,
                              DonorAvailabilityService availabilityService,
                              HospitalPatientService hospitalPatientService,
                              BloodRequestService bloodRequestService,
                              DonationService donationService,
                              ReportService reportService)
    {
        this.donorListManager = donorListManager;
        this.donorMapManager = donorMapManager;
        this.bloodGroupSetManager = bloodGroupSetManager;
        this.requestListManager = requestListManager;
        this.donorHistoryManager = donorHistoryManager;
        this.hospitalPatientManager = hospitalPatientManager;

        this.registrationService = registrationService;
        this.updateService = updateService;
        this.deletionService = deletionService;
        this.availabilityService = availabilityService;
        this.hospitalPatientService = hospitalPatientService;
        this.bloodRequestService = bloodRequestService;
        this.donationService = donationService;
        this.reportService = reportService;

        this.donorDAO = new DonorDAO();
        this.hospitalDAO = new HospitalDAO();
        this.patientDAO = new PatientDAO();
        this.bloodRequestDAO = new BloodRequestDAO();
        this.donationDAO = new DonationDAO();
    }

    /**
     * Probes MySQL availability, configures all services for Online or Offline
     * mode, and loads existing records (or seeds sample data on first run).
     */
    public void initialize()
    {
        this.onlineMode = DBConnection.isDatabaseAvailable();

        registrationService.configurePersistence(donorDAO, onlineMode);
        updateService.configurePersistence(donorDAO, onlineMode);
        deletionService.configurePersistence(donorDAO, onlineMode);
        availabilityService.configurePersistence(donorDAO, onlineMode);
        hospitalPatientService.configurePersistence(hospitalDAO, patientDAO, onlineMode);
        bloodRequestService.configurePersistence(hospitalPatientService, bloodRequestDAO, onlineMode);
        donationService.configurePersistence(donationDAO, onlineMode);

        if (onlineMode)
        {
            System.out.println("[Persistence Mode] ONLINE -> Connected to MySQL (" + DBConnection.getConfiguredUrl() + ").");
            loadAllFromDatabase();
            if (donorListManager.getDonorCount() == 0
                    && requestListManager.getTotalRequestCount() == 0)
            {
                System.out.println("[Database Seed] Empty database detected. Seeding initial sample dataset...");
                registrationService.loadSampleDonors();
                bloodRequestService.loadSampleRequests();
                donationService.loadSampleDonations();
            }
        }
        else
        {
            System.out.println("[Persistence Mode] OFFLINE -> MySQL unavailable; using In-Memory Collections & File Storage.");
            registrationService.loadSampleDonors();
            bloodRequestService.loadSampleRequests();
            donationService.loadSampleDonations();
        }
    }

    public boolean isOnlineMode()
    {
        return onlineMode;
    }

    public String getActiveModeBadge()
    {
        return onlineMode
                ? "[ONLINE: MySQL JDBC + Collections]"
                : "[OFFLINE: In-Memory Collections + File Backup]";
    }

    /**
     * Allows connecting to MySQL at runtime from Option 17 without restarting the app.
     */
    public boolean connectToMySql(String jdbcUrl, String username, String password, boolean saveConfig)
    {
        boolean connected = DBConnection.configureAndConnect(jdbcUrl, username, password, saveConfig);
        if (!connected)
        {
            return false;
        }

        this.onlineMode = true;
        registrationService.configurePersistence(donorDAO, true);
        updateService.configurePersistence(donorDAO, true);
        deletionService.configurePersistence(donorDAO, true);
        availabilityService.configurePersistence(donorDAO, true);
        hospitalPatientService.configurePersistence(hospitalDAO, patientDAO, true);
        bloodRequestService.configurePersistence(hospitalPatientService, bloodRequestDAO, true);
        donationService.configurePersistence(donationDAO, true);

        clearInMemoryCollections();
        loadAllFromDatabase();
        if (donorListManager.getDonorCount() == 0 && requestListManager.getTotalRequestCount() == 0)
        {
            registrationService.loadSampleDonors();
            bloodRequestService.loadSampleRequests();
            donationService.loadSampleDonations();
        }
        return true;
    }

    public String getPersistenceStatusReport()
    {
        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("           DATABASE & PERSISTENCE STATUS REPORT             \n");
        sb.append("============================================================\n");
        sb.append("  Active Mode         : ").append(getActiveModeBadge()).append("\n");
        sb.append("  JDBC Driver Loaded  : ").append(DBConnection.isDriverLoaded() ? "Yes (MySQL Connector/J)" : "No").append("\n");
        sb.append("  DB Config Present   : ").append(DBConnection.isConfigPresent() ? "Yes" : "No (Using Offline Mode)").append("\n");
        sb.append("  Target JDBC URL     : ").append(DBConnection.getConfiguredUrl()).append("\n");
        if (!onlineMode && !DBConnection.getLastConnectionError().isEmpty())
        {
            sb.append("  Offline Reason      : ").append(DBConnection.getLastConnectionError()).append("\n");
        }
        sb.append("  In-Memory Counts    : ")
                .append(donorListManager.getDonorCount()).append(" Donors, ")
                .append(hospitalPatientManager.getHospitalCount()).append(" Hospitals, ")
                .append(hospitalPatientManager.getPatientCount()).append(" Patients, ")
                .append(requestListManager.getTotalRequestCount()).append(" Requests, ")
                .append(donorHistoryManager.getTotalDonationsCount()).append(" Donations\n");
        sb.append("  Sync Note           : Offline file exports/backups do not auto-sync\n");
        sb.append("                        with MySQL unless explicitly restored in Online mode.\n");
        sb.append("============================================================");
        return sb.toString();
    }

    // ========================================================================
    // FILE EXPORT & BACKUP / RESTORE OPERATIONS
    // ========================================================================

    public boolean exportDonorsCSV(String path)
    {
        return BloodDonorFileHandler.exportDonorsToCSV(donorListManager.getAllDonors(), path);
    }

    public boolean exportRequestsCSV(String path)
    {
        return BloodDonorFileHandler.exportBloodRequestsToCSV(requestListManager.getAllRequests(), path);
    }

    public boolean exportDonationsCSV(String path)
    {
        return BloodDonorFileHandler.exportDonationRecordsToCSV(donorHistoryManager.getAllDonationRecords(), path);
    }

    public boolean exportTextDonationReport(String path)
    {
        return BloodDonorFileHandler.exportTextReport(
                reportService.generateSummaryReport(),
                donorListManager.getAllDonors(),
                donorHistoryManager.getAllDonationRecords(),
                path);
    }

    public boolean exportDonorsBinary(String path)
    {
        return BloodDonorFileHandler.exportDonorsBinary(donorListManager.getAllDonors(), path);
    }

    public boolean exportFullSerializedBackup(String path)
    {
        BackupSnapshot snapshot = new BackupSnapshot(
                donorListManager.getAllDonors(),
                hospitalPatientManager.getAllHospitals(),
                hospitalPatientManager.getAllPatients(),
                requestListManager.getAllRequests(),
                donorHistoryManager.getAllDonationRecords());
        return BloodDonorFileHandler.exportBackupSerializable(snapshot, path);
    }

    public int restoreDonorsFromCSV(String path)
    {
        List<Donor> donors = BloodDonorFileHandler.importDonorsFromCSV(path);
        return mergeRestoredDonors(donors);
    }

    public int restoreDonorsFromBinary(String path)
    {
        List<Donor> donors = BloodDonorFileHandler.importDonorsBinary(path);
        return mergeRestoredDonors(donors);
    }

    public String restoreFullSerializedBackup(String path)
    {
        BackupSnapshot snapshot = BloodDonorFileHandler.importBackupSerializable(path);
        if (snapshot == null)
        {
            return "No records restored (file missing or unreadable).";
        }
        if (onlineMode)
        {
            // Persist any missing entities into MySQL safely while avoiding duplicate keys
            int hCount = 0;
            for (Hospital h : snapshot.getHospitals())
            {
                if (hospitalPatientManager.getHospitalById(h.getHospitalId()) == null)
                {
                    hospitalPatientService.ensureHospitalPersisted(h);
                    hCount++;
                }
            }
            int pCount = 0;
            for (Patient p : snapshot.getPatients())
            {
                if (hospitalPatientManager.getPatientById(p.getId()) == null)
                {
                    hospitalPatientService.ensurePatientPersisted(p);
                    pCount++;
                }
            }
            int dCount = mergeRestoredDonors(snapshot.getDonors());
            return "Merged backup into Online MySQL & Collections: +"
                    + dCount + " donor(s), +" + hCount + " hospital(s), +" + pCount + " patient(s).";
        }

        // Offline mode: cleanly replace in-memory collections from snapshot
        clearInMemoryCollections();
        for (Hospital h : snapshot.getHospitals())
        {
            hospitalPatientService.loadExistingHospital(h);
        }
        for (Patient p : snapshot.getPatients())
        {
            hospitalPatientService.loadExistingPatient(p);
        }
        for (Donor d : snapshot.getDonors())
        {
            // Reset donor history before replaying donation records cleanly
            registrationService.loadExistingDonor(d);
        }
        for (BloodRequest r : snapshot.getBloodRequests())
        {
            bloodRequestService.loadExistingRequest(r);
        }
        for (DonationRecord dr : snapshot.getDonationRecords())
        {
            donationService.loadExistingDonation(dr);
        }
        return String.format("Restored full offline backup: %d donor(s), %d hospital(s), %d patient(s), %d request(s), %d donation(s).",
                snapshot.getDonors().size(),
                snapshot.getHospitals().size(),
                snapshot.getPatients().size(),
                snapshot.getBloodRequests().size(),
                snapshot.getDonationRecords().size());
    }

    private int mergeRestoredDonors(List<Donor> donors)
    {
        int restored = 0;
        for (Donor donor : donors)
        {
            boolean added = registrationService.loadExistingDonor(donor);
            if (added)
            {
                if (onlineMode)
                {
                    try
                    {
                        donorDAO.saveDonor(donor);
                    }
                    catch (RuntimeException ex)
                    {
                        System.err.println("[Restore Warning] Could not persist donor "
                                + donor.getId() + " to MySQL: " + ex.getMessage());
                    }
                }
                restored++;
            }
        }
        return restored;
    }

    private void loadAllFromDatabase()
    {
        for (Hospital h : hospitalDAO.getAllHospitals())
        {
            hospitalPatientService.loadExistingHospital(h);
        }
        for (Patient p : patientDAO.getAllPatients())
        {
            hospitalPatientService.loadExistingPatient(p);
        }
        for (Donor d : donorDAO.getAllDonors())
        {
            registrationService.loadExistingDonor(d);
        }
        for (BloodRequest r : bloodRequestDAO.getAllBloodRequests())
        {
            bloodRequestService.loadExistingRequest(r);
        }
        for (DonationRecord dr : donationDAO.getAllDonations())
        {
            donationService.loadExistingDonation(dr);
        }
    }

    private void clearInMemoryCollections()
    {
        donorListManager.clearAll();
        donorMapManager.clearAll();
        bloodGroupSetManager.clearActiveBloodGroups();
        requestListManager.clearAll();
        donorHistoryManager.clearAll();
        hospitalPatientManager.clearAll();
        donationService.clearAuditLog();
        utility.IDGenerator.resetCounters();
    }
}
