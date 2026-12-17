package utility;

/**
 * ============================================================================
 * CLASS: IDGenerator
 * SYLLABUS TOPIC: Unit 1A - static keyword (static fields, static methods,
 *                           static initialization block)
 *                 Unit 1B - String Formatting (String.format)
 *                 Phase 3 - Thread-Safe Synchronized ID Generation & Counter Sync
 * ============================================================================
 *
 * Generates unique prefixed identifiers for Donors, Patients, Hospitals,
 * Blood Requests, and Donation Records. Supports syncing counters when
 * records are loaded from MySQL or restored from backup files.
 */
public class IDGenerator
{
    private static int donorCounter;
    private static int patientCounter;
    private static int hospitalCounter;
    private static int requestCounter;
    private static int donationCounter;

    // Static initialization block
    static
    {
        resetCounters();
    }

    public static synchronized void resetCounters()
    {
        donorCounter = 1000;
        patientCounter = 2000;
        hospitalCounter = 3000;
        requestCounter = 4000;
        donationCounter = 5000;
    }

    public static synchronized String nextDonorId()
    {
        donorCounter++;
        return String.format("DNR-%d", donorCounter);
    }

    public static synchronized String nextPatientId()
    {
        patientCounter++;
        return String.format("PAT-%d", patientCounter);
    }

    public static synchronized String nextHospitalId()
    {
        hospitalCounter++;
        return String.format("HSP-%d", hospitalCounter);
    }

    public static synchronized String nextRequestId()
    {
        requestCounter++;
        return String.format("REQ-%d", requestCounter);
    }

    public static synchronized String nextDonationId()
    {
        donationCounter++;
        return String.format("DON-%d", donationCounter);
    }

    public static synchronized void syncDonorCounter(String existingId)
    {
        donorCounter = Math.max(donorCounter, extractNumericSuffix(existingId));
    }

    public static synchronized void syncPatientCounter(String existingId)
    {
        patientCounter = Math.max(patientCounter, extractNumericSuffix(existingId));
    }

    public static synchronized void syncHospitalCounter(String existingId)
    {
        hospitalCounter = Math.max(hospitalCounter, extractNumericSuffix(existingId));
    }

    public static synchronized void syncRequestCounter(String existingId)
    {
        requestCounter = Math.max(requestCounter, extractNumericSuffix(existingId));
    }

    public static synchronized void syncDonationCounter(String existingId)
    {
        donationCounter = Math.max(donationCounter, extractNumericSuffix(existingId));
    }

    private static int extractNumericSuffix(String id)
    {
        if (id == null)
        {
            return 0;
        }
        int dash = id.lastIndexOf('-');
        String part = (dash >= 0 && dash < id.length() - 1) ? id.substring(dash + 1) : id;
        try
        {
            return Integer.parseInt(part.trim());
        }
        catch (NumberFormatException ex)
        {
            return 0;
        }
    }
}
