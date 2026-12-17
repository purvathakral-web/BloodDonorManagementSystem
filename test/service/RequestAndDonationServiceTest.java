package service;

import collection.BloodGroupSetManager;
import collection.DonorHistoryManager;
import collection.DonorListManager;
import collection.DonorMapManager;
import collection.HospitalPatientManager;
import collection.RequestListManager;
import exception.BloodRequestNotFoundException;
import exception.DonorNotFoundException;
import exception.InvalidDonorDetailsException;
import model.BloodRequest;
import model.DonationRecord;
import model.Donor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import utility.IDGenerator;

import java.util.List;
import java.util.PriorityQueue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RequestAndDonationServiceTest
{
    private DonorRegistrationService registrationService;
    private BloodRequestService requestService;
    private BloodMatchingService matchingService;
    private DonationService donationService;
    private DonorAvailabilityService availabilityService;
    private ReportService reportService;

    @BeforeEach
    void setUp()
    {
        IDGenerator.resetCounters();
        DonorListManager listManager = new DonorListManager();
        DonorMapManager mapManager = new DonorMapManager();
        BloodGroupSetManager setManager = new BloodGroupSetManager();
        RequestListManager requestListManager = new RequestListManager();
        DonorHistoryManager historyManager = new DonorHistoryManager();
        HospitalPatientManager hpManager = new HospitalPatientManager();

        HospitalPatientService hpService = new HospitalPatientService(hpManager);
        registrationService = new DonorRegistrationService(listManager, mapManager, setManager);
        availabilityService = new DonorAvailabilityService(listManager, mapManager);
        requestService = new BloodRequestService(requestListManager);
        requestService.configurePersistence(hpService, null, false);
        matchingService = new BloodMatchingService(listManager, requestService);
        donationService = new DonationService(donorMapManager(mapManager), historyManager, requestService);
        reportService = new ReportService(listManager, mapManager, setManager,
                requestListManager, historyManager, availabilityService);
    }

    private DonorMapManager donorMapManager(DonorMapManager m)
    {
        return m;
    }

    @Test
    void prioritizesCriticalBloodRequestsInLinkedListAndPriorityQueue() throws Exception
    {
        BloodRequest normal = requestService.registerRequest(
                "Patient Normal", 40, "Male", "A+", "Elective",
                "City Hospital", "Pune", "9811111111", 1, "NORMAL", "2026-12-10");
        BloodRequest high = requestService.registerRequest(
                "Patient High", 35, "Female", "B+", "Surgery",
                "Care Hospital", "Mumbai", "9822222222", 2, "HIGH", "2026-12-11");
        BloodRequest critical = requestService.registerRequest(
                "Patient Critical", 28, "Male", "O-", "Trauma",
                "Apollo Hospital", "Delhi", "9833333333", 2, "CRITICAL", "2026-12-12");

        // LinkedList places urgent requests at front (most recent urgent first)
        assertEquals(critical.getRequestId(), requestService.getAllRequests().getFirst().getRequestId());
        assertEquals(normal.getRequestId(), requestService.getAllRequests().getLast().getRequestId());

        // PriorityQueue strictly orders CRITICAL > HIGH > NORMAL
        PriorityQueue<BloodRequest> pq = requestService.getPrioritizedRequests();
        assertEquals(critical.getRequestId(), pq.poll().getRequestId());
        assertEquals(high.getRequestId(), pq.poll().getRequestId());
        assertEquals(normal.getRequestId(), pq.poll().getRequestId());
    }

    @Test
    void recordsDonationUpdatesHistoryAndPreventsRepeatedFulfillment() throws Exception
    {
        Donor universalDonor = registrationService.registerDonor(
                "Aarav Universal", 26, "Male", "O-", 68.0,
                "9876543210", "aarav@mail.com", "", "MG Road", "Mumbai", "MH", "400001", true);

        BloodRequest request = requestService.registerRequest(
                "Suresh Patel", 45, "Male", "A+", "Surgery",
                "City Care", "Pune", "9820011223", 1, "HIGH", "2026-12-12");

        assertEquals(1, matchingService.findMatchingDonorsForRequest(request.getRequestId()).size());

        DonationRecord record = donationService.recordDonation(
                universalDonor.getId(), 1, "2026-12-14", "City Care", "Matched", request.getRequestId());

        assertNotNullRecord(record);
        assertEquals("FULFILLED", request.getStatus());
        assertEquals(1, universalDonor.getDonationCount().intValue());
        assertEquals(1, universalDonor.getHistory().getTotalDonations());
        assertEquals(1, reportService.getTotalBloodUnitsDonated());

        // Attempting to fulfill the same FULFILLED request again must fail
        assertThrows(InvalidDonorDetailsException.class, () ->
                donationService.recordDonation(
                        universalDonor.getId(), 1, "2026-12-14", "City Care", "Duplicate", request.getRequestId()));
    }

    @Test
    void rejectsInvalidUnitsIneligibleAndIncompatibleDonations() throws Exception
    {
        Donor abDonor = registrationService.registerDonor(
                "Sneha AB", 24, "Female", "AB+", 55.0,
                "9833445566", "sneha@mail.com", "", "Kothrud", "Pune", "MH", "411038", true);

        BloodRequest oNegReq = requestService.registerRequest(
                "Kavita", 30, "Female", "O-", "Trauma",
                "Apollo", "Mumbai", "9820044556", 1, "CRITICAL", "2026-12-12");

        // Invalid units (0 or 3)
        assertThrows(InvalidDonorDetailsException.class, () ->
                donationService.recordDonation(abDonor.getId(), 0, "2026-12-14", "Apollo", "", null));
        assertThrows(InvalidDonorDetailsException.class, () ->
                donationService.recordDonation(abDonor.getId(), 3, "2026-12-14", "Apollo", "", null));

        // Incompatible blood group (AB+ cannot donate to O-)
        assertThrows(InvalidDonorDetailsException.class, () ->
                donationService.recordDonation(abDonor.getId(), 1, "2026-12-14", "Apollo", "", oNegReq.getRequestId()));

        // Unavailable donor cannot donate
        availabilityService.setAvailability(abDonor.getId(), false, "Resting");
        assertThrows(InvalidDonorDetailsException.class, () ->
                donationService.recordDonation(abDonor.getId(), 1, "2026-12-14", "Apollo", "", null));

        // Missing donor / request exceptions
        assertThrows(DonorNotFoundException.class, () ->
                donationService.recordDonation("DNR-9999", 1, "2026-12-14", "Apollo", "", null));
        assertThrows(BloodRequestNotFoundException.class, () ->
                requestService.getRequestById("REQ-9999"));
    }

    @Test
    void returnsReverseDonationHistoryViaListIterator() throws Exception
    {
        Donor donor = registrationService.registerDonor(
                "Vikram", 30, "Male", "O+", 72.0,
                "9844556677", "vikram@mail.com", "", "CP", "Delhi", "Delhi", "110001", true);

        DonationRecord r1 = donationService.recordDonation(donor.getId(), 1, "2026-10-01", "H1", "First", null);
        DonationRecord r2 = donationService.recordDonation(donor.getId(), 1, "2026-12-01", "H2", "Second", null);

        List<DonationRecord> reversed = donationService.getDonationsForDonorReverse(donor.getId());
        assertEquals(2, reversed.size());
        assertEquals(r2.getRecordId(), reversed.get(0).getRecordId());
        assertEquals(r1.getRecordId(), reversed.get(1).getRecordId());
    }

    private void assertNotNullRecord(DonationRecord record)
    {
        org.junit.jupiter.api.Assertions.assertNotNull(record);
    }
}
