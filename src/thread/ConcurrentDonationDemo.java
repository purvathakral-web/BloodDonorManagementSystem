package thread;

import model.DonationRecord;
import model.Donor;
import model.DonorAddress;
import model.DonorContact;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * ============================================================================
 * CLASS: ConcurrentDonationDemo
 * SYLLABUS TOPIC: Phase 3 - Multithreading (Thread, Runnable, start(), run(),
 *                           sleep(), join(), synchronized, Race Condition Prevention,
 *                           Thread Lifecycle States & Priorities)
 * ============================================================================
 *
 * REALISTIC BLOOD DONATION SCENARIO:
 * - Donor DNR-9001 (Aarav Sharma, O-, Available) can donate only once per session.
 * - Two hospital coordinators (City-Care-Thread and Apollo-Bank-Thread) try to
 *   process a donation from the same donor simultaneously.
 * - A synchronized critical section ensures mutual exclusion: the first thread
 *   records the donation and marks the donor unavailable for rest; the second
 *   thread re-checks eligibility safely and rejects the duplicate concurrent attempt.
 */
public class ConcurrentDonationDemo
{
    public static class DemoResult
    {
        private final int successfulDonations;
        private final int rejectedAttempts;
        private final int finalDonorCount;
        private final boolean donorAvailableAfter;

        public DemoResult(int successfulDonations, int rejectedAttempts,
                          int finalDonorCount, boolean donorAvailableAfter)
        {
            this.successfulDonations = successfulDonations;
            this.rejectedAttempts = rejectedAttempts;
            this.finalDonorCount = finalDonorCount;
            this.donorAvailableAfter = donorAvailableAfter;
        }

        public int getSuccessfulDonations()
        {
            return successfulDonations;
        }

        public int getRejectedAttempts()
        {
            return rejectedAttempts;
        }

        public int getFinalDonorCount()
        {
            return finalDonorCount;
        }

        public boolean isDonorAvailableAfter()
        {
            return donorAvailableAfter;
        }
    }

    static class DonationCoordinator
    {
        private final Donor sharedDonor;
        private int sessionCounter = 0;

        public DonationCoordinator(Donor sharedDonor)
        {
            this.sharedDonor = sharedDonor;
        }

        /**
         * Synchronized critical section: checks eligibility, records donation,
         * and updates availability atomically on the shared Donor monitor lock.
         */
        public synchronized boolean tryProcessDonation(String hospitalName, int units)
        {
            sharedDonor.refreshEligibility();
            if (!Boolean.TRUE.equals(sharedDonor.getEligibility().isEligible()))
            {
                System.out.println("   [" + hospitalName + "] Rejected safely: Donor "
                        + sharedDonor.getId() + " is already unavailable ("
                        + sharedDonor.getEligibility().getReason() + ")");
                return false;
            }

            sessionCounter++;
            DonationRecord record = new DonationRecord(
                    "CONC-" + sessionCounter,
                    sharedDonor.getId(),
                    sharedDonor.getName(),
                    sharedDonor.getBloodGroup(),
                    Integer.valueOf(units),
                    "2026-12-14",
                    hospitalName,
                    "Concurrent Session Demo"
            );
            sharedDonor.recordDonation(record);
            sharedDonor.updateAvailability(false, "Post-donation rest period");

            System.out.println("   [" + hospitalName + "] Donation ACCEPTED! Record "
                    + record.getRecordId() + " | Donor Count: " + sharedDonor.getDonationCount());
            return true;
        }
    }

    static class DonationProcessingTask implements Runnable
    {
        private final DonationCoordinator coordinator;
        private final String hospitalName;
        private final int units;
        private final AtomicInteger successCounter;
        private final AtomicInteger rejectedCounter;

        public DonationProcessingTask(DonationCoordinator coordinator,
                                      String hospitalName,
                                      int units,
                                      AtomicInteger successCounter,
                                      AtomicInteger rejectedCounter)
        {
            this.coordinator = coordinator;
            this.hospitalName = hospitalName;
            this.units = units;
            this.successCounter = successCounter;
            this.rejectedCounter = rejectedCounter;
        }

        @Override
        public void run()
        {
            System.out.println("-> [" + hospitalName + "] Thread started | State: "
                    + Thread.currentThread().getState()
                    + " | Priority: " + Thread.currentThread().getPriority());
            try
            {
                Thread.sleep(120); // Simulate concurrent request arrival latency
                System.out.println("   [" + hospitalName + "] Attempting synchronized donation processing...");
                if (coordinator.tryProcessDonation(hospitalName, units))
                {
                    successCounter.incrementAndGet();
                }
                else
                {
                    rejectedCounter.incrementAndGet();
                }
            }
            catch (InterruptedException ex)
            {
                Thread.currentThread().interrupt();
                System.err.println("   [" + hospitalName + "] Interrupted: " + ex.getMessage());
            }
            System.out.println("<- [" + hospitalName + "] Thread completed.");
        }
    }

    public static DemoResult runDemo()
    {
        System.out.println("\n============================================================");
        System.out.println("  MULTITHREADING: CONCURRENT DONATION & RACE CONDITION DEMO   ");
        System.out.println("============================================================");

        Donor sharedDonor = new Donor(
                "DNR-9001", "Aarav Sharma", 25, "Male",
                new DonorContact("9876543210", "aarav@mail.com"),
                new DonorAddress("MG Road", "Mumbai", "Maharashtra", "400001"),
                "O-", Double.valueOf(68.0), Boolean.TRUE);

        System.out.println("Shared Donor: " + sharedDonor.getDisplaySummary());
        System.out.println("Scenario: Two hospitals try to record a donation from DNR-9001 simultaneously.");
        System.out.println("Synchronization ensures only ONE succeeds and prevents double-donation.\n");

        DonationCoordinator coordinator = new DonationCoordinator(sharedDonor);
        AtomicInteger successCounter = new AtomicInteger(0);
        AtomicInteger rejectedCounter = new AtomicInteger(0);

        Thread t1 = new Thread(
                new DonationProcessingTask(coordinator, "City-Care-Hospital", 1, successCounter, rejectedCounter),
                "CityCare-Donation-Thread");
        Thread t2 = new Thread(
                new DonationProcessingTask(coordinator, "Apollo-Blood-Bank", 1, successCounter, rejectedCounter),
                "Apollo-Donation-Thread");

        System.out.println("Before start() -> Thread 1 State: " + t1.getState()
                + ", Thread 2 State: " + t2.getState());

        t1.start();
        t2.start();

        try
        {
            t1.join();
            t2.join();
        }
        catch (InterruptedException ex)
        {
            Thread.currentThread().interrupt();
            System.err.println("Main thread interrupted while joining: " + ex.getMessage());
        }

        System.out.println("\nAfter join() -> Thread 1 State: " + t1.getState()
                + ", Thread 2 State: " + t2.getState());
        System.out.println("Final Donor Donation Count : " + sharedDonor.getDonationCount());
        System.out.println("Final Donor Availability   : "
                + (Boolean.TRUE.equals(sharedDonor.isAvailable()) ? "Available" : "Unavailable (" + sharedDonor.getAvailabilityNote() + ")"));
        System.out.println("Accepted: " + successCounter.get() + " | Safely Rejected: " + rejectedCounter.get());
        System.out.println("============================================================\n");

        return new DemoResult(
                successCounter.get(),
                rejectedCounter.get(),
                sharedDonor.getDonationCount(),
                Boolean.TRUE.equals(sharedDonor.isAvailable()));
    }
}
