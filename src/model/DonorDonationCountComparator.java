package model;

import java.util.Comparator;

/**
 * ============================================================================
 * CLASS: DonorDonationCountComparator
 * SYLLABUS TOPIC: Unit 2 - Comparator Custom Sorting
 * ============================================================================
 *
 * Sorts donors by total donation count descending (top donors first),
 * breaking ties alphabetically by Donor ID.
 */
public class DonorDonationCountComparator implements Comparator<Donor>
{
    @Override
    public int compare(Donor d1, Donor d2)
    {
        int c1 = (d1.getDonationCount() != null) ? d1.getDonationCount().intValue() : 0;
        int c2 = (d2.getDonationCount() != null) ? d2.getDonationCount().intValue() : 0;
        int countCmp = Integer.compare(c2, c1);
        if (countCmp != 0)
        {
            return countCmp;
        }
        return d1.compareTo(d2);
    }
}
