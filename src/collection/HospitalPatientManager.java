package collection;

import model.Hospital;
import model.Patient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;

/**
 * ============================================================================
 * CLASS: HospitalPatientManager
 * SYLLABUS TOPIC: Unit 2 - Collections Framework (ArrayList, HashMap, LinkedHashMap)
 * ============================================================================
 *
 * Manages explicitly registered Hospital and Patient records in memory
 * alongside blood request associations.
 */
public class HospitalPatientManager
{
    private final ArrayList<Hospital> hospitalList;
    private final HashMap<String, Hospital> hospitalMap;
    private final ArrayList<Patient> patientList;
    private final LinkedHashMap<String, Patient> patientMap;

    public HospitalPatientManager()
    {
        this.hospitalList = new ArrayList<>();
        this.hospitalMap = new HashMap<>();
        this.patientList = new ArrayList<>();
        this.patientMap = new LinkedHashMap<>();
    }

    public void addHospital(Hospital hospital)
    {
        if (hospital == null || hospital.getHospitalId() == null)
        {
            return;
        }
        String key = hospital.getHospitalId().trim().toUpperCase();
        if (!hospitalMap.containsKey(key))
        {
            hospitalList.add(hospital);
        }
        hospitalMap.put(key, hospital);
    }

    public Hospital getHospitalById(String hospitalId)
    {
        if (hospitalId == null)
        {
            return null;
        }
        return hospitalMap.get(hospitalId.trim().toUpperCase());
    }

    public ArrayList<Hospital> getAllHospitals()
    {
        return new ArrayList<>(hospitalList);
    }

    public void addPatient(Patient patient)
    {
        if (patient == null || patient.getId() == null)
        {
            return;
        }
        String key = patient.getId().trim().toUpperCase();
        if (!patientMap.containsKey(key))
        {
            patientList.add(patient);
        }
        patientMap.put(key, patient);
    }

    public Patient getPatientById(String patientId)
    {
        if (patientId == null)
        {
            return null;
        }
        return patientMap.get(patientId.trim().toUpperCase());
    }

    public ArrayList<Patient> getAllPatients()
    {
        return new ArrayList<>(patientList);
    }

    public int getHospitalCount()
    {
        return hospitalList.size();
    }

    public int getPatientCount()
    {
        return patientList.size();
    }

    public void clearAll()
    {
        hospitalList.clear();
        hospitalMap.clear();
        patientList.clear();
        patientMap.clear();
    }
}
