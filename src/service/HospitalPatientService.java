package service;

import collection.HospitalPatientManager;
import dao.HospitalDAO;
import dao.PatientDAO;
import exception.InvalidBloodGroupException;
import exception.InvalidDonorDetailsException;
import model.DonorAddress;
import model.DonorContact;
import model.Hospital;
import model.Patient;
import utility.BloodGroupValidator;
import utility.IDGenerator;
import utility.InputValidator;
import utility.PhoneValidator;

import java.util.ArrayList;

/**
 * ============================================================================
 * CLASS: HospitalPatientService
 * SYLLABUS TOPIC: Unit 1A - Object Collaboration & Service Layer
 *                 Phase 3 - Dual Persistence (MySQL DAO + In-Memory Collections)
 * ============================================================================
 *
 * Manages explicit registration and lookup of Hospitals and Patients,
 * persisting to MySQL when online and keeping HospitalPatientManager updated.
 */
public class HospitalPatientService
{
    private final HospitalPatientManager manager;
    private final InputValidator inputValidator;
    private final PhoneValidator phoneValidator;
    private final BloodGroupValidator bloodGroupValidator;

    private HospitalDAO hospitalDAO;
    private PatientDAO patientDAO;
    private boolean onlineMode;

    public HospitalPatientService(HospitalPatientManager manager)
    {
        this.manager = manager;
        this.inputValidator = new InputValidator();
        this.phoneValidator = new PhoneValidator();
        this.bloodGroupValidator = new BloodGroupValidator();
        this.onlineMode = false;
    }

    public void configurePersistence(HospitalDAO hospitalDAO, PatientDAO patientDAO, boolean onlineMode)
    {
        this.hospitalDAO = hospitalDAO;
        this.patientDAO = patientDAO;
        this.onlineMode = onlineMode;
    }

    public synchronized Hospital registerHospital(String hospitalName, String city,
                                                  String contactNumber, boolean emergencyWardAvailable)
    {
        String cleanName = inputValidator.sanitizeText(hospitalName);
        String cleanCity = inputValidator.sanitizeText(city);
        inputValidator.requireNonEmpty(cleanName, "Hospital Name");
        inputValidator.requireNonEmpty(cleanCity, "Hospital City");
        phoneValidator.validateOrThrow(contactNumber);

        Hospital hospital = new Hospital(
                IDGenerator.nextHospitalId(),
                cleanName,
                cleanCity,
                contactNumber.trim(),
                emergencyWardAvailable);

        if (onlineMode && hospitalDAO != null)
        {
            hospitalDAO.saveHospital(hospital);
        }
        manager.addHospital(hospital);
        return hospital;
    }

    public synchronized Patient registerPatient(String name, int age, String gender,
                                                String phone, String email, String city,
                                                String requiredBloodGroup, String medicalReason,
                                                String hospitalId)
            throws InvalidBloodGroupException
    {
        String cleanName = inputValidator.sanitizeText(name);
        inputValidator.requireValidName(cleanName);
        if (age < 1 || age > 120)
        {
            throw new InvalidDonorDetailsException("Patient age must be between 1 and 120.");
        }
        phoneValidator.validateOrThrow(phone);
        inputValidator.requireNonEmpty(city, "Patient City");
        String normalizedGroup = bloodGroupValidator.validateAndNormalize(requiredBloodGroup);

        Hospital hospital = manager.getHospitalById(hospitalId);
        if (hospital == null)
        {
            throw new InvalidDonorDetailsException("Hospital not found with ID: " + hospitalId);
        }

        String safeEmail = (email != null && inputValidator.isValidEmail(email))
                ? email.trim().toLowerCase()
                : "patient@hospital.org";

        Patient patient = new Patient(
                IDGenerator.nextPatientId(),
                cleanName,
                age,
                gender,
                new DonorContact(phone.trim(), safeEmail, phone.trim()),
                new DonorAddress("Hospital Ward", city.trim(), "India", "000000"),
                normalizedGroup,
                medicalReason,
                hospital);

        if (onlineMode && patientDAO != null)
        {
            patientDAO.savePatient(patient);
        }
        manager.addPatient(patient);
        return patient;
    }

    public synchronized void ensureHospitalPersisted(Hospital hospital)
    {
        if (hospital == null)
        {
            return;
        }
        if (manager.getHospitalById(hospital.getHospitalId()) == null)
        {
            if (onlineMode && hospitalDAO != null)
            {
                hospitalDAO.saveHospital(hospital);
            }
            manager.addHospital(hospital);
        }
    }

    public synchronized void ensurePatientPersisted(Patient patient)
    {
        if (patient == null)
        {
            return;
        }
        if (manager.getPatientById(patient.getId()) == null)
        {
            if (onlineMode && patientDAO != null)
            {
                patientDAO.savePatient(patient);
            }
            manager.addPatient(patient);
        }
    }

    public void loadExistingHospital(Hospital hospital)
    {
        if (hospital != null)
        {
            manager.addHospital(hospital);
            IDGenerator.syncHospitalCounter(hospital.getHospitalId());
        }
    }

    public void loadExistingPatient(Patient patient)
    {
        if (patient != null)
        {
            if (patient.getHospital() != null)
            {
                loadExistingHospital(patient.getHospital());
            }
            manager.addPatient(patient);
            IDGenerator.syncPatientCounter(patient.getId());
        }
    }

    public Hospital getHospitalById(String hospitalId)
    {
        return manager.getHospitalById(hospitalId);
    }

    public Patient getPatientById(String patientId)
    {
        return manager.getPatientById(patientId);
    }

    public ArrayList<Hospital> getAllHospitals()
    {
        return manager.getAllHospitals();
    }

    public ArrayList<Patient> getAllPatients()
    {
        return manager.getAllPatients();
    }
}
