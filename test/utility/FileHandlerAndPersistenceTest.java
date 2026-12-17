package utility;

import collection.BloodGroupSetManager;
import collection.DonorHistoryManager;
import collection.DonorListManager;
import collection.DonorMapManager;
import collection.HospitalPatientManager;
import collection.RequestListManager;
import dao.DBConnection;
import model.Donor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import service.BloodRequestService;
import service.DonationService;
import service.DonorAvailabilityService;
import service.DonorDeletionService;
import service.DonorRegistrationService;
import service.DonorUpdateService;
import service.HospitalPatientService;
import service.PersistenceService;
import service.ReportService;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileHandlerAndPersistenceTest
{
    private DonorListManager listManager;
    private PersistenceService persistenceService;
    private File tempDir;

    @BeforeEach
    void setUp() throws Exception
    {
        IDGenerator.resetCounters();
        tempDir = Files.createTempDirectory("bdms_test_").toFile();

        listManager = new DonorListManager();
        DonorMapManager mapManager = new DonorMapManager();
        BloodGroupSetManager setManager = new BloodGroupSetManager();
        RequestListManager requestListManager = new RequestListManager();
        DonorHistoryManager historyManager = new DonorHistoryManager();
        HospitalPatientManager hpManager = new HospitalPatientManager();

        DonorRegistrationService regService = new DonorRegistrationService(listManager, mapManager, setManager);
        DonorUpdateService updService = new DonorUpdateService(listManager, mapManager);
        DonorDeletionService delService = new DonorDeletionService(listManager, mapManager, setManager);
        DonorAvailabilityService availService = new DonorAvailabilityService(listManager, mapManager);
        HospitalPatientService hpService = new HospitalPatientService(hpManager);
        BloodRequestService reqService = new BloodRequestService(requestListManager);
        DonationService donService = new DonationService(mapManager, historyManager, reqService);
        ReportService repService = new ReportService(listManager, mapManager, setManager,
                requestListManager, historyManager, availService);

        persistenceService = new PersistenceService(
                listManager, mapManager, setManager, requestListManager,
                historyManager, hpManager, regService, updService, delService,
                availService, hpService, reqService, donService, repService);

        regService.loadSampleDonors();
        reqService.loadSampleRequests();
        donService.loadSampleDonations();
    }

    @Test
    void exportsAndImportsCsvBinaryAndSerializedBackupsSafely() throws Exception
    {
        String csvPath = new File(tempDir, "donors.csv").getAbsolutePath();
        String datPath = new File(tempDir, "donors.dat").getAbsolutePath();
        String serPath = new File(tempDir, "backup.ser").getAbsolutePath();
        String txtPath = new File(tempDir, "report.txt").getAbsolutePath();

        assertTrue(persistenceService.exportDonorsCSV(csvPath));
        assertTrue(persistenceService.exportDonorsBinary(datPath));
        assertTrue(persistenceService.exportFullSerializedBackup(serPath));
        assertTrue(persistenceService.exportTextDonationReport(txtPath));

        // Verify sensitive personal phone/email are masked/not exposed in exported text & CSV reports
        String csvText = Files.readString(new File(csvPath).toPath());
        assertFalse(csvText.contains("9876543210"));
        assertTrue(csvText.contains("98XXXXXX10"));
        assertFalse(csvText.contains("aarav.sharma@mail.com"));

        String reportText = BloodDonorFileHandler.readTextReport(txtPath);
        assertTrue(reportText.contains("98XXXXXX10"));
        assertFalse(reportText.contains("aarav.sharma@mail.com"));

        List<Donor> fromCsv = BloodDonorFileHandler.importDonorsFromCSV(csvPath);
        assertEquals(8, fromCsv.size());

        List<Donor> fromDat = BloodDonorFileHandler.importDonorsBinary(datPath);
        assertEquals(8, fromDat.size());

        String restoreMsg = persistenceService.restoreFullSerializedBackup(serPath);
        assertTrue(restoreMsg.contains("8 donor(s)"));
        assertEquals(8, listManager.getDonorCount());
    }

    @Test
    void calculatesGenericsAndBoundedWildcardsAccurately()
    {
        List<Donor> donors = listManager.getAllDonors();
        double avgAge = DataUtils.calculateAverageAge(donors);
        assertTrue(avgAge > 20.0 && avgAge < 40.0);
        assertEquals(2L, DataUtils.countPersonsInCity(donors, "Pune"));
        assertEquals(2, DataUtils.filterPersonsByCity(donors, "Pune").size());
    }

    @Test
    void detectsOfflineFallbackCleanlyWhenMysqlUnavailable()
    {
        // Ensures DBConnection probing never crashes even when MySQL is absent
        boolean driverLoaded = DBConnection.isDriverLoaded();
        assertTrue(driverLoaded);
        persistenceService.getPersistenceStatusReport();
    }
}
