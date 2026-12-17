package model;

import java.util.Comparator;

/**
 * ============================================================================
 * CLASS: BloodRequestPriorityComparator
 * SYLLABUS TOPIC: Unit 2 - Comparator & PriorityQueue Scheduling
 * ============================================================================
 *
 * Orders BloodRequest objects by clinical urgency:
 *   CRITICAL (rank 1) -> HIGH (rank 2) -> NORMAL (rank 3),
 * breaking ties by PENDING status first and then Request ID ascending.
 */
public class BloodRequestPriorityComparator implements Comparator<BloodRequest>
{
    @Override
    public int compare(BloodRequest r1, BloodRequest r2)
    {
        int p1 = urgencyRank(r1.getUrgencyLevel());
        int p2 = urgencyRank(r2.getUrgencyLevel());
        if (p1 != p2)
        {
            return Integer.compare(p1, p2);
        }
        int s1 = "PENDING".equalsIgnoreCase(r1.getStatus()) ? 0 : 1;
        int s2 = "PENDING".equalsIgnoreCase(r2.getStatus()) ? 0 : 1;
        if (s1 != s2)
        {
            return Integer.compare(s1, s2);
        }
        String id1 = (r1.getRequestId() != null) ? r1.getRequestId() : "";
        String id2 = (r2.getRequestId() != null) ? r2.getRequestId() : "";
        return id1.compareToIgnoreCase(id2);
    }

    private int urgencyRank(String urgency)
    {
        if ("CRITICAL".equalsIgnoreCase(urgency))
        {
            return 1;
        }
        if ("HIGH".equalsIgnoreCase(urgency))
        {
            return 2;
        }
        return 3;
    }
}
