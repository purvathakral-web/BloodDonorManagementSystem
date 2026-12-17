package menu;

import exception.BloodRequestNotFoundException;
import exception.DonorNotFoundException;
import exception.InvalidBloodGroupException;
import exception.InvalidDonorDetailsException;
import model.BloodRequest;
import model.DonationRecord;
import model.Donor;
import model.Hospital;
import model.Patient;
import service.BloodMatchingService;
import service.BloodRequestService;
import service.DonationService;
import service.HospitalPatientService;
import utility.ConsoleInput;
import utility.DisplayFormatter;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.PriorityQueue;

/**
 * ============================================================================
 * CLASS: BloodRequestMenu
 * SYLLABUS TOPIC: Unit 1C - Multi-Catch & Exception Propagation Handling
 *                 Unit 2  - LinkedList, PriorityQueue, ListIterator
 *                 Phase 4 - Patient, Hospital, Request Lifecycle & Donations
 * ============================================================================
 */
public class BloodRequestMenu
{
    private final ConsoleInput input;
    private final BloodRequestService requestService;
    private final BloodMatchingService matchingService;
    private final DonationService donationService;
    private final HospitalPatientService hospitalPatientService;

    public BloodRequestMenu(ConsoleInput input,
                            BloodRequestService requestService,
                            BloodMatchingService matchingService,
                            DonationService donationService,
                            HospitalPatientService hospitalPatientService)
    {
        this.input = input;
        this.requestService = requestService;
        this.matchingService = matchingService;
        this.donationService = donationService;
        this.hospitalPatientService = hospitalPatientService;
    }

    public void handlePatientManagement()
    {
        System.out.println(DisplayFormatter.createSubHeader("Patient Registration & Directory"));
        System.out.println("  1. Register New Patient");
        System.out.println("  2. View All Registered Patients");
        int choice = input.readIntInRange("  Choose option (1-2): ", 1, 2);

        if (choice == 1)
        {
            ArrayList<Hospital> hospitals = hospitalPatientService.getAllHospitals();
            if (hospitals.isEmpty())
            {
                System.out.println("  No hospitals registered yet. Please register a hospital first.");
                return;
            }
            System.out.println("  Registered Hospitals:");
            for (Hospital h : hospitals)
            {
                System.out.println("   - " + h.getDisplaySummary());
            }
            try
            {
                String hospitalId = input.readNonEmptyLine("  Hospital ID (e.g., HSP-3001) : ");
                String name = input.readNonEmptyLine("  Patient Full Name              : ");
                int age = input.readIntInRange("  Patient Age (1-120)            : ", 1, 120);
                String gender = input.readNonEmptyLine("  Gender (Male/Female/Other)     : ");
                String phone = input.readNonEmptyLine("  10-Digit Contact Number        : ");
                String email = input.readLine("  Email (optional)               : ");
                String city = input.readNonEmptyLine("  City                           : ");
                String bloodGroup = input.readNonEmptyLine("  Required Blood Group           : ");
                String reason = input.readNonEmptyLine("  Medical Reason                 : ");

                Patient created = hospitalPatientService.registerPatient(
                        name, age, gender, phone, email, city, bloodGroup, reason, hospitalId);
                System.out.println("\n  [Success] Patient registered:");
                created.displayDetails();
            }
            catch (InvalidBloodGroupException | InvalidDonorDetailsException ex)
            {
                System.out.println("  [Patient Error] " + ex.getMessage());
            }
        }
        else
        {
            ArrayList<Patient> patients = hospitalPatientService.getAllPatients();
            if (patients.isEmpty())
            {
                System.out.println("  No patients registered.");
                return;
            }
            for (Patient p : patients)
            {
                System.out.println("  " + p.getDisplaySummary());
            }
            System.out.println("  Total Patients: " + patients.size());
        }
    }

    public void handleHospitalManagement()
    {
        System.out.println(DisplayFormatter.createSubHeader("Hospital Registration & Directory"));
        System.out.println("  1. Register New Hospital");
        System.out.println("  2. View All Registered Hospitals");
        int choice = input.readIntInRange("  Choose option (1-2): ", 1, 2);

        if (choice == 1)
        {
            try
            {
                String name = input.readNonEmptyLine("  Hospital Name                  : ");
                String city = input.readNonEmptyLine("  City                           : ");
                String phone = input.readNonEmptyLine("  10-Digit Contact Number        : ");
                boolean emergency = input.readYesNo("  Emergency Ward Available?");

                Hospital created = hospitalPatientService.registerHospital(name, city, phone, emergency);
                System.out.println("\n  [Success] Hospital registered:");
                created.displayDetails();
            }
            catch (InvalidDonorDetailsException ex)
            {
                System.out.println("  [Hospital Error] " + ex.getMessage());
            }
        }
        else
        {
            ArrayList<Hospital> hospitals = hospitalPatientService.getAllHospitals();
            if (hospitals.isEmpty())
            {
                System.out.println("  No hospitals registered.");
                return;
            }
            for (Hospital h : hospitals)
            {
                System.out.println("  " + h.getDisplaySummary());
            }
            System.out.println("  Total Hospitals: " + hospitals.size());
        }
    }

    public void handleRegisterBloodRequest()
    {
        System.out.println(DisplayFormatter.createSubHeader("Create Blood Request"));
        System.out.println("  1. Enter New Patient & Hospital Details");
        System.out.println("  2. Use Existing Registered Patient & Hospital IDs");
        int mode = input.readIntInRange("  Choose option (1-2): ", 1, 2);

        try
        {
            BloodRequest request;
            if (mode == 1)
            {
                String patientName = input.readNonEmptyLine("  Patient Name                    : ");
                int patientAge = input.readIntInRange("  Patient Age (1-120)             : ", 1, 120);
                String gender = input.readNonEmptyLine("  Patient Gender                  : ");
                String bloodGroup = input.readNonEmptyLine("  Required Blood Group            : ");
                String reason = input.readNonEmptyLine("  Medical Reason                  : ");
                String hospitalName = input.readNonEmptyLine("  Hospital Name                   : ");
                String hospitalCity = input.readNonEmptyLine("  Hospital City                   : ");
                String hospitalPhone = input.readNonEmptyLine("  Hospital Contact (10 digits)    : ");
                int units = input.readIntInRange("  Units Required (1-10)           : ", 1, 10);
                String urgency = input.readNonEmptyLine("  Urgency (NORMAL/HIGH/CRITICAL)  : ");
                String date = input.readNonEmptyLine("  Request Date (YYYY-MM-DD)       : ");

                request = requestService.registerRequest(
                        patientName, patientAge, gender, bloodGroup, reason,
                        hospitalName, hospitalCity, hospitalPhone, units, urgency, date);
            }
            else
            {
                String patientId = input.readNonEmptyLine("  Patient ID (e.g., PAT-2001)     : ");
                String hospitalId = input.readNonEmptyLine("  Hospital ID (e.g., HSP-3001)    : ");
                String bloodGroup = input.readNonEmptyLine("  Required Blood Group            : ");
                int units = input.readIntInRange("  Units Required (1-10)           : ", 1, 10);
                String urgency = input.readNonEmptyLine("  Urgency (NORMAL/HIGH/CRITICAL)  : ");
                String date = input.readNonEmptyLine("  Request Date (YYYY-MM-DD)       : ");

                request = requestService.registerRequestForExistingPatientAndHospital(
                        patientId, hospitalId, bloodGroup, units, urgency, date);
            }

            System.out.println("\n  [Success] Blood Request registered!");
            request.displayDetails();
            if (request.isUrgent())
            {
                System.out.println("  [Priority] Urgent request placed at the FRONT of the LinkedList queue.");
            }
        }
        catch (InvalidBloodGroupException | InvalidDonorDetailsException ex)
        {
            System.out.println("  [Request Error] " + ex.getMessage());
        }
    }

    public void handleViewBloodRequests()
    {
        System.out.println(DisplayFormatter.createSubHeader("Blood Requests & Prioritization"));
        System.out.println("  1. View Queue Order (LinkedList: Urgent at Front)");
        System.out.println("  2. Prioritize Critical Requests (PriorityQueue: CRITICAL > HIGH > NORMAL)");
        System.out.println("  3. View Pending Critical / High Requests Only (Stream API Filter)");
        int choice = input.readIntInRange("  Choose view (1-3): ", 1, 3);

        if (choice == 1)
        {
            LinkedList<BloodRequest> requests = requestService.getAllRequests();
            if (requests.isEmpty())
            {
                System.out.println("  No blood requests registered.");
                return;
            }
            int position = 1;
            for (BloodRequest request : requests)
            {
                System.out.println("  " + (position++) + ". " + request.getDisplaySummary());
            }
            System.out.println("  Total Requests: " + requests.size());
        }
        else if (choice == 2)
        {
            PriorityQueue<BloodRequest> pq = requestService.getPrioritizedRequests();
            if (pq.isEmpty())
            {
                System.out.println("  No blood requests in priority queue.");
                return;
            }
            int rank = 1;
            while (!pq.isEmpty())
            {
                System.out.println("  Priority #" + (rank++) + ": " + pq.poll().getDisplaySummary());
            }
        }
        else
        {
            List<BloodRequest> critical = requestService.getCriticalPendingRequests();
            if (critical.isEmpty())
            {
                System.out.println("  No pending CRITICAL or HIGH requests.");
                return;
            }
            for (BloodRequest r : critical)
            {
                System.out.println("  " + r.getDisplaySummary());
            }
        }
    }

    public void handleUpdateRequestStatus()
    {
        System.out.println(DisplayFormatter.createSubHeader("Update Blood Request Status"));
        String requestId = input.readNonEmptyLine("  Enter Blood Request ID (e.g., REQ-4001): ");
        System.out.println("  1. Mark as FULFILLED");
        System.out.println("  2. Mark as CANCELLED");
        System.out.println("  3. Reopen as PENDING");
        int choice = input.readIntInRange("  Choose new status (1-3): ", 1, 3);
        String newStatus = (choice == 1) ? "FULFILLED" : (choice == 2 ? "CANCELLED" : "PENDING");

        try
        {
            requestService.updateRequestStatus(requestId, newStatus);
            System.out.println("  [Success] Request " + requestId.trim().toUpperCase() + " updated to " + newStatus + ".");
        }
        catch (BloodRequestNotFoundException | InvalidDonorDetailsException ex)
        {
            System.out.println("  [Status Update Error] " + ex.getMessage());
        }
    }

    public void handleFindMatchingDonors()
    {
        System.out.println(DisplayFormatter.createSubHeader("Find Compatible Available Donors"));
        System.out.println("  1. Match by Blood Request ID");
        System.out.println("  2. Match by Blood Group (All Medically Compatible Donors)");
        System.out.println("  3. Match by Blood Group (Exact Group Match Only)");
        System.out.println("  4. Match by Blood Group & Preferred City");
        int choice = input.readIntInRange("  Choose option (1-4): ", 1, 4);

        try
        {
            if (choice == 1)
            {
                String requestId = input.readNonEmptyLine("  Enter Blood Request ID (e.g., REQ-4001): ");
                BloodRequest req = requestService.getRequestById(requestId);
                System.out.println("  Target Request: " + req.getDisplaySummary());
                ArrayList<Donor> matches = matchingService.findMatchingDonorsForRequest(requestId);
                System.out.println(DisplayFormatter.formatDonorTable(matches));
                System.out.println("  Compatible Eligible Donors Found: " + matches.size());
            }
            else if (choice == 2)
            {
                String group = input.readNonEmptyLine("  Enter Recipient Blood Group: ");
                ArrayList<Donor> matches = matchingService.findMatchingDonors(group, false);
                System.out.println(DisplayFormatter.formatDonorTable(matches));
                System.out.println("  Compatible Eligible Donors Found: " + matches.size());
            }
            else if (choice == 3)
            {
                String group = input.readNonEmptyLine("  Enter Exact Blood Group: ");
                ArrayList<Donor> matches = matchingService.findMatchingDonors(group, true);
                System.out.println(DisplayFormatter.formatDonorTable(matches));
                System.out.println("  Exact Match Eligible Donors Found: " + matches.size());
            }
            else
            {
                String group = input.readNonEmptyLine("  Enter Recipient Blood Group: ");
                String city = input.readNonEmptyLine("  Enter Preferred City: ");
                ArrayList<Donor> matches = matchingService.findMatchingDonors(group, city);
                System.out.println(DisplayFormatter.formatDonorTable(matches));
                System.out.println("  Compatible Eligible Donors in " + city + ": " + matches.size());
            }
        }
        catch (BloodRequestNotFoundException | InvalidBloodGroupException ex)
        {
            System.out.println("  [Matching Error] " + ex.getMessage());
        }
    }

    public void handleRecordDonation()
    {
        System.out.println(DisplayFormatter.createSubHeader("Record Blood Donation"));
        try
        {
            String donorId = input.readNonEmptyLine("  Donor ID (e.g., DNR-1001)         : ");
            int units = input.readIntInRange("  Units Donated (1-2)               : ", 1, 2);
            String date = input.readNonEmptyLine("  Donation Date (YYYY-MM-DD)        : ");
            String hospital = input.readNonEmptyLine("  Hospital / Blood Bank Name        : ");
            String remarks = input.readLine("  Remarks (optional)                : ");
            String reqId = input.readLine("  Blood Request ID to Fulfill (optional, Enter to skip): ");

            DonationRecord record = donationService.recordDonation(
                    donorId, units, date, hospital, remarks, reqId);

            System.out.println("\n  [Success] Donation recorded successfully!");
            record.displayDetails();
        }
        catch (DonorNotFoundException | BloodRequestNotFoundException ex)
        {
            System.out.println("  [Record Error] " + ex.getMessage());
        }
        catch (InvalidDonorDetailsException ex)
        {
            System.out.println("  [Eligibility / Compatibility Error] " + ex.getMessage());
        }
        catch (RuntimeException ex)
        {
            System.out.println("  [Persistence Error] " + ex.getMessage());
        }
    }

    public void handleViewDonationHistory()
    {
        System.out.println(DisplayFormatter.createSubHeader("View Donation History"));
        System.out.println("  1. View Specific Donor History (Reverse Order via ListIterator)");
        System.out.println("  2. View All System Donation Records");
        int choice = input.readIntInRange("  Choose option (1-2): ", 1, 2);

        if (choice == 1)
        {
            String donorId = input.readNonEmptyLine("  Enter Donor ID (e.g., DNR-1001): ");
            try
            {
                List<DonationRecord> reverseRecords = donationService.getDonationsForDonorReverse(donorId);
                if (reverseRecords.isEmpty())
                {
                    System.out.println("  No donations recorded for donor " + donorId + ".");
                    return;
                }
                System.out.println("  Donation History (Newest First via ListIterator.previous()):");
                for (DonationRecord r : reverseRecords)
                {
                    System.out.println("   - " + r.getDisplaySummary());
                }
            }
            catch (DonorNotFoundException ex)
            {
                System.out.println("  [Error] " + ex.getMessage());
            }
        }
        else
        {
            ArrayList<DonationRecord> all = donationService.getAllDonationRecords();
            if (all.isEmpty())
            {
                System.out.println("  No donation records found.");
                return;
            }
            for (DonationRecord r : all)
            {
                System.out.println("  - " + r.getDisplaySummary());
            }
        }
    }
}
