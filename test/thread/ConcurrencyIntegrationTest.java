package thread;

import org.junit.jupiter.api.Test;
import thread.ConcurrentDonationDemo.DemoResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConcurrencyIntegrationTest
{
    @Test
    void preventsDoubleDonationRaceConditionAcrossConcurrentThreads()
    {
        DemoResult result = ConcurrentDonationDemo.runDemo();
        assertEquals(1, result.getSuccessfulDonations());
        assertEquals(1, result.getRejectedAttempts());
        assertEquals(1, result.getFinalDonorCount());
        assertFalse(result.isDonorAvailableAfter());
    }

    @Test
    void coordinatesEmergencyRequestWithWaitAndNotifyAll()
    {
        boolean fulfilled = InterThreadCommunicationDemo.runDemo();
        assertTrue(fulfilled);
    }
}
