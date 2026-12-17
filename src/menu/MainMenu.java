package menu;

import service.PersistenceService;
import utility.ConsoleInput;
import utility.DisplayFormatter;

/**
 * ============================================================================
 * CLASS: MainMenu
 * SYLLABUS TOPIC: Unit 1A - Modular Console UI Controller & Object Composition
 *                 Unit 1C - Defensive Menu Loop & finally Resource Cleanup
 *                 Phase 4 - Integrated End-to-End Application Menu
 * ============================================================================
 */
public class MainMenu
{
    private final ConsoleInput input;
    private final DonorMenu donorMenu;
    private final BloodRequestMenu bloodRequestMenu;
    private final ReportMenu reportMenu;
    private final AdvancedFeaturesMenu advancedMenu;
    private final PersistenceService persistenceService;

    public MainMenu(ConsoleInput input,
                    DonorMenu donorMenu,
                    BloodRequestMenu bloodRequestMenu,
                    ReportMenu reportMenu,
                    AdvancedFeaturesMenu advancedMenu,
                    PersistenceService persistenceService)
    {
        this.input = input;
        this.donorMenu = donorMenu;
        this.bloodRequestMenu = bloodRequestMenu;
        this.reportMenu = reportMenu;
        this.advancedMenu = advancedMenu;
        this.persistenceService = persistenceService;
    }

    public void start()
    {
        boolean running = true;
        try
        {
            while (running)
            {
                printMenuOptions();
                int choice = input.readIntInRange("Enter your choice (0-18): ", 0, 18);

                switch (choice)
                {
                    case 1:
                        donorMenu.handleRegisterDonor();
                        break;
                    case 2:
                        donorMenu.handleViewAllDonors();
                        break;
                    case 3:
                        donorMenu.handleSearchDonor();
                        break;
                    case 4:
                        donorMenu.handleUpdateDonor();
                        break;
                    case 5:
                        donorMenu.handleDeleteDonor();
                        break;
                    case 6:
                        donorMenu.handleManageAvailability();
                        break;
                    case 7:
                        bloodRequestMenu.handlePatientManagement();
                        break;
                    case 8:
                        bloodRequestMenu.handleHospitalManagement();
                        break;
                    case 9:
                        bloodRequestMenu.handleRegisterBloodRequest();
                        break;
                    case 10:
                        bloodRequestMenu.handleViewBloodRequests();
                        break;
                    case 11:
                        bloodRequestMenu.handleFindMatchingDonors();
                        break;
                    case 12:
                        bloodRequestMenu.handleRecordDonation();
                        break;
                    case 13:
                        bloodRequestMenu.handleViewDonationHistory();
                        break;
                    case 14:
                        bloodRequestMenu.handleUpdateRequestStatus();
                        break;
                    case 15:
                        reportMenu.showReportMenu();
                        break;
                    case 16:
                        advancedMenu.showBackupAndExportMenu();
                        break;
                    case 17:
                        advancedMenu.showPersistenceStatus();
                        break;
                    case 18:
                        advancedMenu.showAdvancedJavaDemosMenu();
                        break;
                    case 0:
                        running = false;
                        System.out.println("\nThank you for using the Blood Donor Management System. Goodbye!");
                        break;
                    default:
                        System.out.println("Invalid choice. Please select between 0 and 18.");
                }
            }
        }
        finally
        {
            input.close();
        }
    }

    private void printMenuOptions()
    {
        System.out.println(DisplayFormatter.createBanner("BLOOD DONOR MANAGEMENT SYSTEM"));
        System.out.println("  Mode: " + persistenceService.getActiveModeBadge());
        System.out.println("------------------------------------------------------------");
        System.out.println(" 1. Register Donor");
        System.out.println(" 2. View All Donors (Default / ID Sort / Donation Count)");
        System.out.println(" 3. Search Donor (ID / Name / City / Blood Group & City)");
        System.out.println(" 4. Update Donor Details");
        System.out.println(" 5. Delete Donor");
        System.out.println(" 6. Check Donor Eligibility & Manage Availability");
        System.out.println(" 7. Register / View Patients");
        System.out.println(" 8. Register / View Hospitals");
        System.out.println(" 9. Create Blood Request");
        System.out.println("10. View & Prioritize Blood Requests (LinkedList / PriorityQueue)");
        System.out.println("11. Find Compatible Donors");
        System.out.println("12. Record Blood Donation");
        System.out.println("13. View Donation History (Forward & Reverse ListIterator)");
        System.out.println("14. Update Blood Request Status (Fulfill / Cancel)");
        System.out.println("15. Reports & Stream API Analytics");
        System.out.println("16. Export Reports, Backup & Restore (CSV / TXT / DAT / SER)");
        System.out.println("17. Database / Persistence Status");
        System.out.println("18. Advanced Java Demos (Concurrency / wait-notifyAll / Generics)");
        System.out.println(" 0. Exit Application");
        System.out.println("------------------------------------------------------------");
    }
}
