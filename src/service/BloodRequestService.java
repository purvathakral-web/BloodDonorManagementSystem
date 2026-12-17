package service;

import collection.RequestListManager;
import dao.BloodRequestDAO;
import exception.BloodRequestNotFoundException;
import exception.InvalidBloodGroupException;
import exception.InvalidDonorDetailsException;
import model.BloodRequest;
import model.DonorAddress;
import model.DonorContact;
import model.Hospital;
import model.Patient;
import utility.BloodGroupValidator;
import utility.IDGenerator;
import utility.InputValidator;
import utility.PhoneValidator;

import java.util.Deque;
import java.util.LinkedList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.stream.Collectors;

/**
 * ============================================================================
 * CLASS: BloodRequestService
 * SYLLABUS TOPIC: Unit 1A - Object Collaboration (Patient, Hospital, BloodRequest)
 *                 Unit 1C - Custom Checked Exceptions & Propagation
 *                 Unit 2  - LinkedList, PriorityQueue, Deque Request Management
 *                 Phase 3 - Dual Persistence (MySQL DAO + Collections) & Streams
 * ============================================================================
 */
public class BloodRequestService
{
    private final RequestListManager requestListManager;
    private final BloodGroupValidator bloodGroupValidator;
    private final InputValidator inputValidator;
    private final PhoneValidator phoneValidator;

    private HospitalPatientService hospitalPatientService;
    private BloodRequestDAO bloodRequestDAO;
    private boolean onlineMode;

    public BloodRequestService(RequestListManager requestListManager)
    {
        this.requestListManager = requestListManager;
        this.bloodGroupValidator = new BloodGroupValidator();
        this.inputValidator = new InputValidator();
        this.phoneValidator = new PhoneValidator();
        this.onlineMode = false;
    }

    public void configurePersistence(HospitalPatientService hospitalPatientService,
                                     BloodRequestDAO bloodRequestDAO,
                                     boolean onlineMode)
    {
        this.hospitalPatientService = hospitalPatientService;
        this.bloodRequestDAO = bloodRequestDAO;
        this.onlineMode = onlineMode;
    }

    public synchronized BloodRequest registerRequest(String patientName, int patientAge, String gender,
                                                     String requiredBloodGroup, String medicalReason,
                                                     String hospitalName, String hospitalCity,
                                                     String hospitalPhone, int unitsRequired,
                                                     String urgencyLevel, String requestDate)
            throws InvalidBloodGroupException
    {
        String cleanPatientName = inputValidator.sanitizeText(patientName);
        inputValidator.requireValidName(cleanPatientName);
        if (patientAge < 1 || patientAge > 120)
        {
            throw new InvalidDonorDetailsException("Patient age must be between 1 and 120.");
        }
        inputValidator.requireNonEmpty(hospitalName, "Hospital Name");
        inputValidator.requireNonEmpty(hospitalCity, "Hospital City");
        phoneValidator.validateOrThrow(hospitalPhone);
        validateUnits(unitsRequired);
        String cleanUrgency = validateUrgency(urgencyLevel);
        inputValidator.requireNonEmpty(requestDate, "Request Date");

        String normalizedGroup = bloodGroupValidator.validateAndNormalize(requiredBloodGroup);

        Hospital hospital = new Hospital(
                IDGenerator.nextHospitalId(),
                hospitalName.trim(),
                hospitalCity.trim(),
                hospitalPhone.trim(),
                true);

        Patient patient = new Patient(
                IDGenerator.nextPatientId(),
                cleanPatientName,
                patientAge,
                gender,
                new DonorContact(hospitalPhone.trim(), "patient@hospital.org", hospitalPhone.trim()),
                new DonorAddress("Hospital Campus", hospitalCity.trim(), "India", "000000"),
                normalizedGroup,
                medicalReason,
                hospital);

        if (hospitalPatientService != null)
        {
            hospitalPatientService.ensureHospitalPersisted(hospital);
            hospitalPatientService.ensurePatientPersisted(patient);
        }

        BloodRequest request = new BloodRequest(
                IDGenerator.nextRequestId(),
                patient,
                hospital,
                normalizedGroup,
                Integer.valueOf(unitsRequired),
                cleanUrgency,
                requestDate.trim());

        if (onlineMode && bloodRequestDAO != null)
        {
            bloodRequestDAO.saveBloodRequest(request);
        }

        requestListManager.addRequest(request);
        return request;
    }

    public synchronized BloodRequest registerRequestForExistingPatientAndHospital(
            String patientId, String hospitalId, String requiredBloodGroup,
            int unitsRequired, String urgencyLevel, String requestDate)
            throws InvalidBloodGroupException
    {
        if (hospitalPatientService == null)
        {
            throw new IllegalStateException("HospitalPatientService is not configured.");
        }
        Patient patient = hospitalPatientService.getPatientById(patientId);
        if (patient == null)
        {
            throw new InvalidDonorDetailsException("Patient not found with ID: " + patientId);
        }
        Hospital hospital = hospitalPatientService.getHospitalById(hospitalId);
        if (hospital == null)
        {
            throw new InvalidDonorDetailsException("Hospital not found with ID: " + hospitalId);
        }
        String normalizedGroup = bloodGroupValidator.validateAndNormalize(requiredBloodGroup);
        validateUnits(unitsRequired);
        String cleanUrgency = validateUrgency(urgencyLevel);
        inputValidator.requireNonEmpty(requestDate, "Request Date");

        BloodRequest request = new BloodRequest(
                IDGenerator.nextRequestId(),
                patient,
                hospital,
                normalizedGroup,
                Integer.valueOf(unitsRequired),
                cleanUrgency,
                requestDate.trim());

        if (onlineMode && bloodRequestDAO != null)
        {
            bloodRequestDAO.saveBloodRequest(request);
        }

        requestListManager.addRequest(request);
        return request;
    }

    public LinkedList<BloodRequest> getAllRequests()
    {
        return requestListManager.getAllRequests();
    }

    public PriorityQueue<BloodRequest> getPrioritizedRequests()
    {
        return requestListManager.getPrioritizedQueue();
    }

    public Deque<BloodRequest> getRequestDeque()
    {
        return requestListManager.getRequestDeque();
    }

    public List<BloodRequest> getCriticalPendingRequests()
    {
        return requestListManager.getAllRequests().stream()
                .filter(r -> "PENDING".equalsIgnoreCase(r.getStatus())
                        && ("CRITICAL".equalsIgnoreCase(r.getUrgencyLevel())
                        || "HIGH".equalsIgnoreCase(r.getUrgencyLevel())))
                .collect(Collectors.toList());
    }

    public BloodRequest getRequestById(String requestId) throws BloodRequestNotFoundException
    {
        BloodRequest request = requestListManager.findByRequestId(requestId);
        if (request == null)
        {
            throw new BloodRequestNotFoundException("Blood request not found with ID: " + requestId);
        }
        return request;
    }

    public synchronized void markRequestFulfilled(String requestId) throws BloodRequestNotFoundException
    {
        updateRequestStatus(requestId, "FULFILLED");
    }

    public synchronized void updateRequestStatus(String requestId, String newStatus)
            throws BloodRequestNotFoundException
    {
        BloodRequest request = getRequestById(requestId);
        if (newStatus == null || newStatus.trim().isEmpty())
        {
            throw new InvalidDonorDetailsException("Status cannot be empty.");
        }
        String normalized = newStatus.trim().toUpperCase();
        if (!"PENDING".equals(normalized) && !"FULFILLED".equals(normalized) && !"CANCELLED".equals(normalized))
        {
            throw new InvalidDonorDetailsException(
                    "Invalid status '" + newStatus + "'. Allowed values: PENDING, FULFILLED, CANCELLED.");
        }
        if ("FULFILLED".equalsIgnoreCase(request.getStatus()) && "FULFILLED".equals(normalized))
        {
            throw new InvalidDonorDetailsException(
                    "Blood request " + request.getRequestId() + " is already FULFILLED.");
        }
        if ("CANCELLED".equalsIgnoreCase(request.getStatus()) && !"PENDING".equals(normalized))
        {
            throw new InvalidDonorDetailsException(
                    "Blood request " + request.getRequestId() + " is CANCELLED and cannot be fulfilled.");
        }

        if (onlineMode && bloodRequestDAO != null)
        {
            bloodRequestDAO.updateStatus(request.getRequestId(), normalized);
        }
        request.setStatus(normalized);
    }

    public synchronized boolean loadExistingRequest(BloodRequest request)
    {
        if (request == null || request.getRequestId() == null)
        {
            return false;
        }
        if (requestListManager.findByRequestId(request.getRequestId()) != null)
        {
            return false;
        }
        if (hospitalPatientService != null)
        {
            if (request.getHospital() != null)
            {
                hospitalPatientService.loadExistingHospital(request.getHospital());
            }
            if (request.getPatient() != null)
            {
                hospitalPatientService.loadExistingPatient(request.getPatient());
            }
        }
        requestListManager.addRequest(request);
        IDGenerator.syncRequestCounter(request.getRequestId());
        return true;
    }

    public void loadSampleRequests()
    {
        try
        {
            registerRequest("Suresh Patel", 45, "Male", "A+", "Surgery Requirement",
                    "City Care Hospital", "Pune", "9820011223", 2, "HIGH", "2026-11-22");
            registerRequest("Kavita Joshi", 34, "Female", "O-", "Emergency Trauma",
                    "Apollo Health Center", "Mumbai", "9820044556", 1, "CRITICAL", "2026-11-23");
            registerRequest("Deepak Mehta", 52, "Male", "AB+", "Anemia Treatment",
                    "Manipal Hospital", "Bengaluru", "9820077889", 2, "NORMAL", "2026-11-23");
        }
        catch (InvalidBloodGroupException ex)
        {
            System.out.println("Warning while loading sample blood requests: " + ex.getMessage());
        }
    }

    private void validateUnits(int unitsRequired)
    {
        if (unitsRequired < 1 || unitsRequired > 10)
        {
            throw new InvalidDonorDetailsException("Units required must be between 1 and 10.");
        }
    }

    private String validateUrgency(String urgencyLevel)
    {
        if (urgencyLevel == null)
        {
            throw new InvalidDonorDetailsException("Urgency level must be NORMAL, HIGH, or CRITICAL.");
        }
        String normalized = urgencyLevel.trim().toUpperCase();
        if (!"NORMAL".equals(normalized) && !"HIGH".equals(normalized) && !"CRITICAL".equals(normalized))
        {
            throw new InvalidDonorDetailsException(
                    "Invalid urgency '" + urgencyLevel + "'. Allowed: NORMAL, HIGH, CRITICAL.");
        }
        return normalized;
    }
}
