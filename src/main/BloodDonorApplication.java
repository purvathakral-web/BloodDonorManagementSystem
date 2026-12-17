package main;

import collection.BloodGroupSetManager;
import collection.DonorHistoryManager;
import collection.DonorListManager;
import collection.DonorMapManager;
import collection.HospitalPatientManager;
import collection.RequestListManager;
import menu.AdvancedFeaturesMenu;
import menu.BloodRequestMenu;
import menu.DonorMenu;
import menu.MainMenu;
import menu.ReportMenu;
import service.BloodGroupService;
import service.BloodMatchingService;
import service.BloodRequestService;
import service.DonationService;
import service.DonorAvailabilityService;
import service.DonorDeletionService;
import service.DonorRegistrationService;
import service.DonorSearchService;
import service.DonorUpdateService;
import service.HospitalPatientService;
import service.PersistenceService;
import service.ReportService;
import utility.ConsoleInput;

/**
 * ============================================================================
 * MAIN CLASS: BloodDonorApplication
 * SYLLABUS TOPIC: Unit 1-6 - Complete Integrated Application Entry Point
 * ============================================================================
 *
 * Entry point of the upgraded Blood Donor Management System.
 * Initializes Collection Managers, Service Layer, Dual Persistence (MySQL JDBC
 * with automatic Offline In-Memory + File Storage fallback), and Console Menus.
 */
public class BloodDonorApplication
{
    public static void main(String[] args)
    {
        // 1. Initialize Collection Managers
        DonorListManager donorListManager = new DonorListManager();
        DonorMapManager donorMapManager = new DonorMapManager();
        BloodGroupSetManager bloodGroupSetManager = new BloodGroupSetManager();
        RequestListManager requestListManager = new RequestListManager();
        DonorHistoryManager donorHistoryManager = new DonorHistoryManager();
        HospitalPatientManager hospitalPatientManager = new HospitalPatientManager();

        // 2. Initialize Service Layer
        DonorRegistrationService registrationService = new DonorRegistrationService(
                donorListManager, donorMapManager, bloodGroupSetManager);
        DonorSearchService searchService = new DonorSearchService(
                donorListManager, donorMapManager);
        DonorUpdateService updateService = new DonorUpdateService(
                donorListManager, donorMapManager);
        DonorDeletionService deletionService = new DonorDeletionService(
                donorListManager, donorMapManager, bloodGroupSetManager);
        DonorAvailabilityService availabilityService = new DonorAvailabilityService(
                donorListManager, donorMapManager);
        BloodGroupService bloodGroupService = new BloodGroupService(
                bloodGroupSetManager, donorMapManager);
        HospitalPatientService hospitalPatientService = new HospitalPatientService(
                hospitalPatientManager);
        BloodRequestService bloodRequestService = new BloodRequestService(
                requestListManager);
        BloodMatchingService matchingService = new BloodMatchingService(
                donorListManager, bloodRequestService);
        DonationService donationService = new DonationService(
                donorMapManager, donorHistoryManager, bloodRequestService);
        ReportService reportService = new ReportService(
                donorListManager, donorMapManager, bloodGroupSetManager,
                requestListManager, donorHistoryManager, availabilityService);

        // 3. Initialize Dual Persistence (Online MySQL JDBC or Offline Collections + File Storage)
        PersistenceService persistenceService = new PersistenceService(
                donorListManager, donorMapManager, bloodGroupSetManager,
                requestListManager, donorHistoryManager, hospitalPatientManager,
                registrationService, updateService, deletionService, availabilityService,
                hospitalPatientService, bloodRequestService, donationService, reportService);
        persistenceService.initialize();

        // 4. Initialize Console Menus & Start Interactive Application
        ConsoleInput consoleInput = new ConsoleInput();
        DonorMenu donorMenu = new DonorMenu(
                consoleInput, registrationService, searchService,
                updateService, deletionService, availabilityService);
        BloodRequestMenu bloodRequestMenu = new BloodRequestMenu(
                consoleInput, bloodRequestService, matchingService,
                donationService, hospitalPatientService);
        ReportMenu reportMenu = new ReportMenu(
                consoleInput, reportService, bloodGroupService, donationService);
        AdvancedFeaturesMenu advancedMenu = new AdvancedFeaturesMenu(
                consoleInput, persistenceService, searchService,
                bloodRequestService, hospitalPatientService);
        MainMenu mainMenu = new MainMenu(
                consoleInput, donorMenu, bloodRequestMenu,
                reportMenu, advancedMenu, persistenceService);

        mainMenu.start();
    }
}
