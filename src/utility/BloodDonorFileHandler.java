package utility;

import model.BloodRequest;
import model.DonationRecord;
import model.Donor;
import model.DonorAddress;
import model.DonorContact;
import model.Hospital;
import model.Patient;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================================
 * CLASS: BloodDonorFileHandler
 * SYLLABUS TOPIC: Phase 3 - Character Streams (FileReader, FileWriter,
 *                           BufferedReader, BufferedWriter),
 *                           Byte Streams (DataInputStream, DataOutputStream),
 *                           Object Serialization (ObjectOutputStream, ObjectInputStream)
 * ============================================================================
 *
 * Handles CSV exports/imports, privacy-safe text donation reports,
 * binary .dat files, and full object-graph serialization (.ser) backups.
 * Sensitive personal information (emails, emergency contacts, full phone
 * numbers, street addresses) is masked or omitted in exported reports.
 */
public final class BloodDonorFileHandler
{
    private BloodDonorFileHandler()
    {
    }

    /**
     * Serializable snapshot container holding complete system collections
     * for ObjectOutputStream / ObjectInputStream backup and restore.
     */
    public static class BackupSnapshot implements Serializable
    {
        private static final long serialVersionUID = 1L;

        private final List<Donor> donors;
        private final List<Hospital> hospitals;
        private final List<Patient> patients;
        private final List<BloodRequest> bloodRequests;
        private final List<DonationRecord> donationRecords;

        public BackupSnapshot(List<Donor> donors,
                              List<Hospital> hospitals,
                              List<Patient> patients,
                              List<BloodRequest> bloodRequests,
                              List<DonationRecord> donationRecords)
        {
            this.donors = new ArrayList<>(donors);
            this.hospitals = new ArrayList<>(hospitals);
            this.patients = new ArrayList<>(patients);
            this.bloodRequests = new ArrayList<>(bloodRequests);
            this.donationRecords = new ArrayList<>(donationRecords);
        }

        public List<Donor> getDonors()
        {
            return donors;
        }

        public List<Hospital> getHospitals()
        {
            return hospitals;
        }

        public List<Patient> getPatients()
        {
            return patients;
        }

        public List<BloodRequest> getBloodRequests()
        {
            return bloodRequests;
        }

        public List<DonationRecord> getDonationRecords()
        {
            return donationRecords;
        }
    }

    // ========================================================================
    // 1. CHARACTER STREAMS: CSV EXPORT & IMPORT
    // ========================================================================

    /**
     * Exports donors to CSV using BufferedWriter & FileWriter.
     * Masks phone numbers and omits sensitive email/emergency/street fields.
     */
    public static boolean exportDonorsToCSV(List<Donor> donors, String filePath)
    {
        ensureParentDirectory(filePath);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath)))
        {
            writer.write("donor_id,name,age,gender,blood_group,weight_kg,city,state,available,donation_count,masked_phone\n");
            for (Donor donor : donors)
            {
                String line = String.format("%s,%s,%d,%s,%s,%.1f,%s,%s,%b,%d,%s\n",
                        sanitizeCsv(donor.getId()),
                        sanitizeCsv(donor.getName()),
                        donor.getAge(),
                        sanitizeCsv(donor.getGender()),
                        sanitizeCsv(donor.getBloodGroup()),
                        donor.getWeightKg(),
                        sanitizeCsv(donor.getAddress().getCity()),
                        sanitizeCsv(donor.getAddress().getState()),
                        Boolean.TRUE.equals(donor.isAvailable()),
                        donor.getDonationCount(),
                        sanitizeCsv(donor.getContact().getMaskedPhoneNumber()));
                writer.write(line);
            }
            return true;
        }
        catch (IOException ex)
        {
            System.err.println("[File Error] Failed to export donors CSV: " + ex.getMessage());
            return false;
        }
    }

    /**
     * Exports blood requests to CSV using BufferedWriter & FileWriter.
     */
    public static boolean exportBloodRequestsToCSV(List<BloodRequest> requests, String filePath)
    {
        ensureParentDirectory(filePath);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath)))
        {
            writer.write("request_id,patient_name,hospital_name,city,required_blood_group,units_required,urgency_level,status,request_date\n");
            for (BloodRequest req : requests)
            {
                String patientName = (req.getPatient() != null) ? req.getPatient().getName() : "Unknown";
                String hospitalName = (req.getHospital() != null) ? req.getHospital().getHospitalName() : "Unknown";
                String hospitalCity = (req.getHospital() != null) ? req.getHospital().getCity() : "Unknown";
                String line = String.format("%s,%s,%s,%s,%s,%d,%s,%s,%s\n",
                        sanitizeCsv(req.getRequestId()),
                        sanitizeCsv(patientName),
                        sanitizeCsv(hospitalName),
                        sanitizeCsv(hospitalCity),
                        sanitizeCsv(req.getRequiredBloodGroup()),
                        req.getUnitsRequired(),
                        sanitizeCsv(req.getUrgencyLevel()),
                        sanitizeCsv(req.getStatus()),
                        sanitizeCsv(req.getRequestDate()));
                writer.write(line);
            }
            return true;
        }
        catch (IOException ex)
        {
            System.err.println("[File Error] Failed to export blood requests CSV: " + ex.getMessage());
            return false;
        }
    }

    /**
     * Exports donation records to CSV using BufferedWriter & FileWriter.
     */
    public static boolean exportDonationRecordsToCSV(List<DonationRecord> records, String filePath)
    {
        ensureParentDirectory(filePath);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath)))
        {
            writer.write("record_id,donor_id,donor_name,blood_group,units_donated,donation_date,hospital_name,remarks\n");
            for (DonationRecord record : records)
            {
                String line = String.format("%s,%s,%s,%s,%d,%s,%s,%s\n",
                        sanitizeCsv(record.getRecordId()),
                        sanitizeCsv(record.getDonorId()),
                        sanitizeCsv(record.getDonorName()),
                        sanitizeCsv(record.getBloodGroup()),
                        record.getUnitsDonated(),
                        sanitizeCsv(record.getDonationDate()),
                        sanitizeCsv(record.getHospitalName()),
                        sanitizeCsv(record.getRemarks()));
                writer.write(line);
            }
            return true;
        }
        catch (IOException ex)
        {
            System.err.println("[File Error] Failed to export donation records CSV: " + ex.getMessage());
            return false;
        }
    }

    /**
     * Reads donors back from a CSV file using BufferedReader & FileReader.
     */
    public static List<Donor> importDonorsFromCSV(String filePath)
    {
        List<Donor> imported = new ArrayList<>();
        File file = new File(filePath);
        if (!file.exists())
        {
            System.out.println("  [File Info] CSV file not found: " + filePath);
            return imported;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file)))
        {
            reader.readLine(); // Skip header row
            String line;
            while ((line = reader.readLine()) != null)
            {
                if (line.trim().isEmpty())
                {
                    continue;
                }
                String[] tokens = line.split(",");
                if (tokens.length >= 10)
                {
                    String id = tokens[0].trim();
                    String name = tokens[1].trim();
                    int age = Integer.parseInt(tokens[2].trim());
                    String gender = tokens[3].trim();
                    String bloodGroup = tokens[4].trim();
                    double weightKg = Double.parseDouble(tokens[5].trim());
                    String city = tokens[6].trim();
                    String state = tokens[7].trim();
                    boolean available = Boolean.parseBoolean(tokens[8].trim());
                    int donationCount = Integer.parseInt(tokens[9].trim());

                    DonorContact contact = new DonorContact("", "restored@redacted.local", "Redacted");
                    DonorAddress address = new DonorAddress("Restored Record", city, state, "000000");
                    Donor donor = new Donor(id, name, age, gender, contact, address,
                            bloodGroup, Double.valueOf(weightKg), Boolean.valueOf(available));
                    donor.setDonationCount(Integer.valueOf(donationCount));
                    imported.add(donor);
                }
            }
        }
        catch (IOException | NumberFormatException ex)
        {
            System.err.println("[File Error] Failed to import donors CSV: " + ex.getMessage());
        }
        return imported;
    }

    // ========================================================================
    // 2. CHARACTER STREAMS: PRIVACY-SAFE TEXT DONATION REPORT
    // ========================================================================

    /**
     * Exports a formatted text report containing system analytics and donation
     * summaries without exposing personal emails, street addresses, or full phone numbers.
     */
    public static boolean exportTextReport(String summaryReport,
                                           List<Donor> donors,
                                           List<DonationRecord> records,
                                           String filePath)
    {
        ensureParentDirectory(filePath);
        StringBuilder sb = new StringBuilder();
        sb.append(summaryReport).append("\n\n");
        sb.append("--- PRIVACY-SAFE DONOR DIRECTORY (MASKED CONTACT) ---\n");
        for (Donor donor : donors)
        {
            sb.append(String.format("%-9s | %-18s | %-3s | City: %-12s | Phone: %s | Donations: %d\n",
                    donor.getId(),
                    donor.getName(),
                    donor.getBloodGroup(),
                    donor.getAddress().getCity(),
                    donor.getContact().getMaskedPhoneNumber(),
                    donor.getDonationCount()));
        }
        sb.append("\n--- DONATION RECORDS ---\n");
        if (records.isEmpty())
        {
            sb.append("No donation records recorded.\n");
        }
        else
        {
            for (DonationRecord record : records)
            {
                sb.append(" - ").append(record.getDisplaySummary()).append("\n");
            }
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath)))
        {
            writer.write(sb.toString());
            return true;
        }
        catch (IOException ex)
        {
            System.err.println("[File Error] Failed to export text report: " + ex.getMessage());
            return false;
        }
    }

    public static String readTextReport(String filePath)
    {
        File file = new File(filePath);
        if (!file.exists())
        {
            return "Report file not found: " + filePath;
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file)))
        {
            String line;
            while ((line = reader.readLine()) != null)
            {
                sb.append(line).append("\n");
            }
        }
        catch (IOException ex)
        {
            return "Error reading report file: " + ex.getMessage();
        }
        return sb.toString();
    }

    // ========================================================================
    // 3. BYTE STREAMS: BINARY FILE HANDLING (DataOutputStream / DataInputStream)
    // ========================================================================

    public static boolean exportDonorsBinary(List<Donor> donors, String filePath)
    {
        ensureParentDirectory(filePath);
        try (DataOutputStream dos = new DataOutputStream(new FileOutputStream(filePath)))
        {
            dos.writeInt(donors.size());
            for (Donor donor : donors)
            {
                dos.writeUTF(donor.getId());
                dos.writeUTF(donor.getName());
                dos.writeInt(donor.getAge());
                dos.writeUTF(donor.getGender());
                dos.writeUTF(donor.getBloodGroup());
                dos.writeDouble(donor.getWeightKg());
                dos.writeBoolean(Boolean.TRUE.equals(donor.isAvailable()));
                dos.writeUTF(donor.getAvailabilityNote());
                dos.writeInt(donor.getDonationCount());
                dos.writeUTF(donor.getContact().getPhoneNumber());
                dos.writeUTF(donor.getContact().getEmail());
                dos.writeUTF(donor.getAddress().getCity());
                dos.writeUTF(donor.getAddress().getState());
            }
            return true;
        }
        catch (IOException ex)
        {
            System.err.println("[File Error] Failed to export binary donors: " + ex.getMessage());
            return false;
        }
    }

    public static List<Donor> importDonorsBinary(String filePath)
    {
        List<Donor> donors = new ArrayList<>();
        File file = new File(filePath);
        if (!file.exists())
        {
            System.out.println("  [File Info] Binary file not found: " + filePath);
            return donors;
        }

        try (DataInputStream dis = new DataInputStream(new FileInputStream(file)))
        {
            int count = dis.readInt();
            for (int i = 0; i < count; i++)
            {
                String id = dis.readUTF();
                String name = dis.readUTF();
                int age = dis.readInt();
                String gender = dis.readUTF();
                String bloodGroup = dis.readUTF();
                double weightKg = dis.readDouble();
                boolean available = dis.readBoolean();
                String note = dis.readUTF();
                int donationCount = dis.readInt();
                String phone = dis.readUTF();
                String email = dis.readUTF();
                String city = dis.readUTF();
                String state = dis.readUTF();

                DonorContact contact = new DonorContact(phone, email);
                DonorAddress address = new DonorAddress(city, state);
                Donor donor = new Donor(id, name, age, gender, contact, address,
                        bloodGroup, Double.valueOf(weightKg), Boolean.valueOf(available));
                donor.updateAvailability(available, note);
                donor.setDonationCount(Integer.valueOf(donationCount));
                donors.add(donor);
            }
        }
        catch (IOException ex)
        {
            System.err.println("[File Error] Failed to import binary donors: " + ex.getMessage());
        }
        return donors;
    }

    // ========================================================================
    // 4. OBJECT SERIALIZATION (ObjectOutputStream / ObjectInputStream)
    // ========================================================================

    public static boolean exportBackupSerializable(BackupSnapshot snapshot, String filePath)
    {
        ensureParentDirectory(filePath);
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(filePath)))
        {
            oos.writeObject(snapshot);
            return true;
        }
        catch (IOException ex)
        {
            System.err.println("[File Error] Failed to serialize system backup: " + ex.getMessage());
            return false;
        }
    }

    public static BackupSnapshot importBackupSerializable(String filePath)
    {
        File file = new File(filePath);
        if (!file.exists())
        {
            System.out.println("  [File Info] Serialized backup file not found: " + filePath);
            return null;
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file)))
        {
            Object obj = ois.readObject();
            if (obj instanceof BackupSnapshot)
            {
                return (BackupSnapshot) obj;
            }
            System.err.println("[File Error] Unexpected object type in backup file.");
            return null;
        }
        catch (IOException | ClassNotFoundException ex)
        {
            System.err.println("[File Error] Failed to deserialize system backup: " + ex.getMessage());
            return null;
        }
    }

    private static void ensureParentDirectory(String filePath)
    {
        File file = new File(filePath);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists())
        {
            parent.mkdirs();
        }
    }

    private static String sanitizeCsv(String text)
    {
        if (text == null)
        {
            return "";
        }
        return text.replace(",", " ").replace("\n", " ").replace("\r", " ").trim();
    }
}
