package thread;

import model.BloodGroupManager;

/**
 * ============================================================================
 * CLASS: InterThreadCommunicationDemo
 * SYLLABUS TOPIC: Phase 3 - Inter-Thread Communication (wait(), notifyAll(),
 *                           Guarded While-Loop Blocks, Daemon Threads)
 * ============================================================================
 *
 * REALISTIC BLOOD DONATION SCENARIO:
 * - An emergency hospital Blood Request thread needs 2 units compatible with O-.
 * - Currently 0 compatible units are ready in the dispatch queue.
 * - Instead of failing immediately, the request thread waits inside a guarded
 *   while-loop (calling wait() to release the monitor lock).
 * - A background daemon monitor thread tracks system heartbeats.
 * - A donor supply thread later registers compatible O- units and calls
 *   notifyAll(), waking the waiting request thread to recheck and complete fulfillment.
 */
public class InterThreadCommunicationDemo
{
    static class BloodDispatchMonitor
    {
        private String availableGroup;
        private int availableUnits;
        private boolean requestFulfilled = false;

        public BloodDispatchMonitor(String initialGroup, int initialUnits)
        {
            this.availableGroup = initialGroup;
            this.availableUnits = initialUnits;
        }

        public synchronized void waitAndFulfillRequest(String recipientGroup, int neededUnits, String threadName)
        {
            System.out.println("[" + threadName + "] Processing emergency request for "
                    + neededUnits + " unit(s) of " + recipientGroup
                    + " (Current Ready Supply: " + availableUnits + " unit(s) of " + availableGroup + ")");

            // Guarded while-loop protects against spurious wakeups and verifies compatibility
            while (availableUnits < neededUnits
                    || !BloodGroupManager.canDonateTo(availableGroup, recipientGroup))
            {
                System.out.println("-> [" + threadName + "] Compatible supply not ready. Calling wait() and releasing lock...");
                try
                {
                    wait();
                }
                catch (InterruptedException ex)
                {
                    Thread.currentThread().interrupt();
                    System.err.println("[" + threadName + "] Interrupted while waiting.");
                    return;
                }
                System.out.println("<- [" + threadName + "] Woke up from wait()! Re-checking supply and compatibility...");
            }

            availableUnits -= neededUnits;
            requestFulfilled = true;
            System.out.println("[" + threadName + "] FULFILLED " + neededUnits + " unit(s) for "
                    + recipientGroup + " using " + availableGroup
                    + "! Remaining ready units: " + availableUnits);
        }

        public synchronized void supplyCompatibleDonation(String donorGroup, int units, String threadName)
        {
            System.out.println("[" + threadName + "] Compatible donor arrived! Recording "
                    + units + " unit(s) of " + donorGroup + "...");
            this.availableGroup = donorGroup;
            this.availableUnits += units;
            System.out.println("[" + threadName + "] Supply updated -> "
                    + availableUnits + " unit(s) of " + availableGroup + " now ready.");
            System.out.println("-> [" + threadName + "] Calling notifyAll() to wake waiting request threads!");
            notifyAll();
        }

        public synchronized boolean isRequestFulfilled()
        {
            return requestFulfilled;
        }

        public synchronized int getAvailableUnits()
        {
            return availableUnits;
        }
    }

    public static boolean runDemo()
    {
        System.out.println("\n============================================================");
        System.out.println("  INTER-THREAD COMMUNICATION (wait / notifyAll / Daemon)    ");
        System.out.println("============================================================");

        BloodDispatchMonitor monitor = new BloodDispatchMonitor("O-", 0);
        System.out.println("Scenario: Emergency O- request needs 2 units (0 currently ready).");
        System.out.println("Request thread will wait() until Donor Supply thread adds 2 O- units and calls notifyAll().\n");

        Thread daemonMonitor = new Thread(() -> {
            try
            {
                while (!Thread.currentThread().isInterrupted())
                {
                    Thread.sleep(150);
                }
            }
            catch (InterruptedException ignored)
            {
                Thread.currentThread().interrupt();
            }
        }, "Daemon-BloodBank-Watchdog");
        daemonMonitor.setDaemon(true);
        daemonMonitor.start();

        Thread requestThread = new Thread(() ->
                monitor.waitAndFulfillRequest("O-", 2, "Emergency-Request-Thread"),
                "Emergency-Request-Thread");
        requestThread.setPriority(Thread.MAX_PRIORITY);

        Thread donorSupplyThread = new Thread(() -> {
            try
            {
                Thread.sleep(500); // Simulate donor arrival & screening time
                monitor.supplyCompatibleDonation("O-", 2, "Voluntary-Donor-Supply-Thread");
            }
            catch (InterruptedException ex)
            {
                Thread.currentThread().interrupt();
            }
        }, "Voluntary-Donor-Supply-Thread");
        donorSupplyThread.setPriority(Thread.NORM_PRIORITY);

        requestThread.start();
        donorSupplyThread.start();

        try
        {
            requestThread.join();
            donorSupplyThread.join();
        }
        catch (InterruptedException ex)
        {
            Thread.currentThread().interrupt();
            System.err.println("Main thread interrupted: " + ex.getMessage());
        }

        System.out.println("\nRequest Fulfilled Status : " + monitor.isRequestFulfilled());
        System.out.println("Daemon Thread Alive      : " + daemonMonitor.isAlive() + " (Daemon=" + daemonMonitor.isDaemon() + ")");
        System.out.println("Conclusion: Guarded wait()/notifyAll() coordinated request fulfillment safely.");
        System.out.println("============================================================\n");

        return monitor.isRequestFulfilled();
    }
}
