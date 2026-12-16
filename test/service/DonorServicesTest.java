package service;

import collection.BloodGroupSetManager;
import collection.DonorListManager;
import collection.DonorMapManager;
import exception.DonorNotFoundException;
import exception.DuplicateDonorException;
import exception.InvalidBloodGroupException;
import exception.InvalidDonorDetailsException;
import model.Donor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import utility.IDGenerator;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DonorServicesTest
{
    private DonorListManager listManager;
    private DonorMapManager mapManager;
    private BloodGroupSetManager setManager;
    private DonorRegistrationService registrationService;
    private DonorSearchService searchService;
    private DonorUpdateService updateService;
    private DonorDeletionService deletionService;
    private DonorAvailabilityService availabilityService;

    @BeforeEach
    void setUp()
    {
        IDGenerator.resetCounters();
        listManager = new DonorListManager();
        mapManager = new DonorMapManager();
        setManager = new BloodGroupSetManager();
        registrationService = new DonorRegistrationService(listManager, mapManager, setManager);
        searchService = new DonorSearchService(listManager, mapManager);
        updateService = new DonorUpdateService(listManager, mapManager);
        deletionService = new DonorDeletionService(listManager, mapManager, setManager);
        availabilityService = new DonorAvailabilityService(listManager, mapManager);
    }

    @Test
    void registersAndSearchesDonorSuccessfully() throws Exception
    {
        Donor donor = registrationService.registerDonor(
                "Neha Kulkarni", 25, "Female", "a+", 58.0,
                "9876543210", "neha@mail.com", "9876500000",
                "MG Road", "Pune", "Maharashtra", "411001", true);

        assertNotNull(donor);
        assertEquals("A+", donor.getBloodGroup());
        assertEquals(donor.getId(), searchService.searchById(donor.getId()).getId());

        ArrayList<Donor> byCity = searchService.searchByCity("Pune");
        assertEquals(1, byCity.size());

        ArrayList<Donor> byName = searchService.searchByName("neha");
        assertEquals(1, byName.size());
    }

    @Test
    void rejectsDuplicatePhoneRegistration() throws Exception
    {
        registrationService.registerDonor(
                "Donor One", 24, "Male", "O+", 65.0,
                "9811112222", "one@mail.com", "", "Street 1", "Delhi", "Delhi", "110001", true);

        assertThrows(DuplicateDonorException.class, () ->
                registrationService.registerDonor(
                        "Donor Two", 26, "Female", "B+", 55.0,
                        "9811112222", "two@mail.com", "", "Street 2", "Mumbai", "Maharashtra", "400001", true));
    }

    @Test
    void rejectsInvalidDonorDetailsAndBloodGroup()
    {
        assertThrows(InvalidDonorDetailsException.class, () ->
                registrationService.registerDonor(
                        "Young User", 16, "Male", "O+", 60.0,
                        "9811113333", "y@mail.com", "", "S1", "Pune", "MH", "411001", true));

        assertThrows(InvalidDonorDetailsException.class, () ->
                registrationService.registerDonor(
                        "Light User", 22, "Female", "O+", 45.0,
                        "9811114444", "l@mail.com", "", "S1", "Pune", "MH", "411001", true));

        assertThrows(InvalidDonorDetailsException.class, () ->
                registrationService.registerDonor(
                        "Bad Phone", 22, "Male", "O+", 60.0,
                        "12345", "p@mail.com", "", "S1", "Pune", "MH", "411001", true));

        assertThrows(InvalidBloodGroupException.class, () ->
                registrationService.registerDonor(
                        "Bad Group", 22, "Male", "C+", 60.0,
                        "9811115555", "g@mail.com", "", "S1", "Pune", "MH", "411001", true));
    }

    @Test
    void updatesAndDeletesDonorCleanlyAcrossCollections() throws Exception
    {
        Donor donor = registrationService.registerDonor(
                "Rahul Sen", 30, "Male", "B-", 70.0,
                "9822223333", "rahul@mail.com", "", "Park St", "Kolkata", "WB", "700001", true);

        updateService.updatePhone(donor.getId(), "9899998888");
        assertEquals("9899998888", searchService.searchById(donor.getId()).getContact().getPhoneNumber());

        availabilityService.setAvailability(donor.getId(), false, "Travelling");
        assertEquals(false, searchService.searchById(donor.getId()).isAvailable());

        deletionService.deleteDonor(donor.getId());
        assertEquals(0, listManager.getDonorCount());
        assertThrows(DonorNotFoundException.class, () -> searchService.searchById(donor.getId()));
    }
}
