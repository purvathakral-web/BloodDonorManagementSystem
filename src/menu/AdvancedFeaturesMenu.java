package menu;

import model.BloodRequest;
import model.Donor;
import model.Person;
import service.BloodRequestService;
import service.DonorSearchService;
import service.HospitalPatientService;
import service.PersistenceService;
import thread.ConcurrentDonationDemo;
import thread.InterThreadCommunicationDemo;
import utility.ConsoleInput;
import utility.DataUtils;
import utility.DisplayFormatter;

import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.PriorityQueue;
import java.util.TreeSet;

/**
 * ============================================================================
 * CLASS: AdvancedFeaturesMenu
 * SYLLABUS TOPIC: Phase 3 & 4 - File I/O, Backup/Restore, Concurrency Demos,
 *                               Generics, Wildcards, & Collections Demos
 * ============================================================================
 */
public class AdvancedFeaturesMenu
{
    private final ConsoleInput input;
    private final PersistenceService persistenceService;
    private final DonorSearchService searchService;
    private final BloodRequestService requestService;
    private final HospitalPatientService hospitalPatientService;

    public AdvancedFeaturesMenu(ConsoleInput input,
                                PersistenceService persistenceService,
                                DonorSearchService searchService,
                                BloodRequestService requestService,
                                HospitalPatientService hospitalPatientService)
    {
        this.input = input;
        this.persistenceService = persistenceService;
        this.searchService = searchService;
        this.requestService = requestService;
        this.hospitalPatientService = hospitalPatientService;
    }

    public void showBackupAndExportMenu()
    {
        boolean back = false;
        while (!back)
        {
            System.out.println(DisplayFormatter.createSubHeader("Export Reports, Backup & Restore"));
            System.out.println("  Active Mode: " + persistenceService.getActiveModeBadge());
            System.out.println("  1. Export Donors to CSV (donors_export.csv - Phone Masked)");
            System.out.println("  2. Export Blood Requests to CSV (blood_requests_export.csv)");
            System.out.println("  3. Export Donation Records to CSV (donation_records_export.csv)");
            System.out.println("  4. Export Privacy-Safe Text Donation Report (donation_report.txt)");
            System.out.println("  5. Export Donors Binary File via DataOutputStream (donors_backup.dat)");
            System.out.println("  6. Export Full System Backup via ObjectOutputStream (bdms_backup.ser)");
            System.out.println("  7. Restore Donors from CSV (BufferedReader / FileReader)");
            System.out.println("  8. Restore Donors from Binary File (DataInputStream)");
            System.out.println("  9. Restore Full System Backup (ObjectInputStream)");
            System.out.println(" 10. Back to Main Menu");

            int choice = input.readIntInRange("  Choose file operation (1-10): ", 1, 10);
            switch (choice)
            {
                case 1:
                    if (persistenceService.exportDonorsCSV("exports/donors_export.csv"))
                    {
                        System.out.println("  [Success] Exported to exports/donors_export.csv");
                    }
                    break;
                case 2:
                    if (persistenceService.exportRequestsCSV("exports/blood_requests_export.csv"))
                    {
                        System.out.println("  [Success] Exported to exports/blood_requests_export.csv");
                    }
                    break;
                case 3:
                    if (persistenceService.exportDonationsCSV("exports/donation_records_export.csv"))
                    {
                        System.out.println("  [Success] Exported to exports/donation_records_export.csv");
                    }
                    break;
                case 4:
                    if (persistenceService.exportTextDonationReport("exports/donation_report.txt"))
                    {
                        System.out.println("  [Success] Exported text report to exports/donation_report.txt");
                    }
                    break;
                case 5:
                    if (persistenceService.exportDonorsBinary("exports/donors_backup.dat"))
                    {
                        System.out.println("  [Success] Binary backup saved to exports/donors_backup.dat");
                    }
                    break;
                case 6:
                    if (persistenceService.exportFullSerializedBackup("exports/bdms_backup.ser"))
                    {
                        System.out.println("  [Success] Serialized full backup saved to exports/bdms_backup.ser");
                    }
                    break;
                case 7:
                    String csvPath = input.readLine("  CSV path (Enter for exports/donors_export.csv): ");
                    if (csvPath.isEmpty()) csvPath = "exports/donors_export.csv";
                    int csvCount = persistenceService.restoreDonorsFromCSV(csvPath);
                    System.out.println("  [Result] Merged " + csvCount + " new donor(s) from CSV.");
                    break;
                case 8:
                    String datPath = input.readLine("  Binary path (Enter for exports/donors_backup.dat): ");
                    if (datPath.isEmpty()) datPath = "exports/donors_backup.dat";
                    int datCount = persistenceService.restoreDonorsFromBinary(datPath);
                    System.out.println("  [Result] Merged " + datCount + " new donor(s) from Binary DAT.");
                    break;
                case 9:
                    String serPath = input.readLine("  Backup path (Enter for exports/bdms_backup.ser): ");
                    if (serPath.isEmpty()) serPath = "exports/bdms_backup.ser";
                    System.out.println("  [Result] " + persistenceService.restoreFullSerializedBackup(serPath));
                    break;
                case 10:
                    back = true;
                    break;
                default:
                    System.out.println("  Invalid selection.");
            }
        }
    }

    public void showPersistenceStatus()
    {
        System.out.println(persistenceService.getPersistenceStatusReport());
        if (!persistenceService.isOnlineMode())
        {
            boolean connectNow = input.readYesNo("  Connect to MySQL database now?");
            if (connectNow)
            {
                String url = input.readLine("  JDBC URL (Enter for jdbc:mysql://localhost:3306/blood_donor_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC): ");
                if (url.isEmpty())
                {
                    url = "jdbc:mysql://localhost:3306/blood_donor_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
                }
                String user = input.readLine("  MySQL Username (Enter for root): ");
                if (user.isEmpty())
                {
                    user = "root";
                }
                String pass = input.readLine("  MySQL Password: ");
                boolean save = input.readYesNo("  Save credentials to config/database.properties (gitignored)?");
                if (persistenceService.connectToMySql(url, user, pass, save))
                {
                    System.out.println("  [Success] Connected to MySQL! Switched to ONLINE Mode.");
                }
                else
                {
                    System.out.println("  [Connection Failed] Staying in OFFLINE Mode. Reason: "
                            + dao.DBConnection.getLastConnectionError());
                }
            }
        }
    }

    public void showAdvancedJavaDemosMenu()
    {
        boolean back = false;
        while (!back)
        {
            System.out.println(DisplayFormatter.createSubHeader("Advanced Java Demonstrations (Phase 3)"));
            System.out.println("  1. Multithreading: Concurrent Donation & Race Condition Prevention");
            System.out.println("  2. Inter-Thread Communication: wait(), notifyAll() & Daemon Watchdog");
            System.out.println("  3. Generics & Bounded Wildcards (? extends Person)");
            System.out.println("  4. Advanced Collections (TreeSet<Donor>, PriorityQueue, Deque)");
            System.out.println("  5. Back to Main Menu");

            int choice = input.readIntInRange("  Choose demo (1-5): ", 1, 5);
            switch (choice)
            {
                case 1:
                    ConcurrentDonationDemo.runDemo();
                    break;
                case 2:
                    InterThreadCommunicationDemo.runDemo();
                    break;
                case 3:
                    runGenericsAndWildcardDemo();
                    break;
                case 4:
                    runAdvancedCollectionsDemo();
                    break;
                case 5:
                    back = true;
                    break;
                default:
                    System.out.println("  Invalid option.");
            }
        }
    }

    private void runGenericsAndWildcardDemo()
    {
        List<Donor> donors = searchService.getAllRegisteredDonors();
        List<Person> combined = new ArrayList<>(donors);
        combined.addAll(hospitalPatientService.getAllPatients());

        System.out.println("\n--- GENERICS & BOUNDED WILDCARDS DEMO ---");
        System.out.println("  Average Donor Age (? extends Person)   : "
                + DataUtils.calculateAverageAge(donors) + " yrs");
        System.out.println("  Average Combined Age (? extends Person): "
                + DataUtils.calculateAverageAge(combined) + " yrs");

        String city = input.readLine("  Enter city to filter via Generic <T extends Person> (e.g., Pune): ");
        if (!city.isEmpty())
        {
            List<Donor> cityDonors = DataUtils.filterPersonsByCity(donors, city);
            DataUtils.printCollection(cityDonors, "Donors in " + city + " (Generic <T> printCollection)");
        }
    }

    private void runAdvancedCollectionsDemo()
    {
        TreeSet<Donor> sortedSet = new TreeSet<>(searchService.getAllRegisteredDonors());
        DataUtils.printCollection(sortedSet, "TreeSet<Donor> (Natural Comparable Ordering by ID)");

        PriorityQueue<BloodRequest> pq = requestService.getPrioritizedRequests();
        System.out.println("\n--- PriorityQueue<BloodRequest> (BloodRequestPriorityComparator) ---");
        while (!pq.isEmpty())
        {
            System.out.println("  Polled: " + pq.poll().getDisplaySummary());
        }

        Deque<BloodRequest> deque = requestService.getRequestDeque();
        System.out.println("\n--- Deque<BloodRequest> Peek Ends ---");
        if (!deque.isEmpty())
        {
            System.out.println("  Front (peekFirst): " + deque.peekFirst().getDisplaySummary());
            System.out.println("  Back  (peekLast) : " + deque.peekLast().getDisplaySummary());
        }
    }
}
