package service;

import collection.BloodGroupSetManager;
import collection.DonorHistoryManager;
import collection.DonorListManager;
import collection.DonorMapManager;
import collection.RequestListManager;
import interfaces.Reportable;
import model.BloodGroupManager;
import model.BloodRequest;
import model.DonationRecord;
import model.Donor;
import model.DonorDonationCountComparator;
import model.Person;
import utility.DataUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * ============================================================================
 * CLASS: ReportService
 * SYLLABUS TOPIC: Unit 1A - Interfaces (Reportable), Runtime Polymorphism
 *                 Unit 1B - 2D Array Traversal (int[][]), StringBuilder, StringBuffer
 *                 Unit 2  - All 8 Collections + Comparable & Comparator
 *                 Phase 3 - Stream API, Lambda Expressions, Method References, Generics
 * ============================================================================
 */
public class ReportService implements Reportable
{
    private final DonorListManager listManager;
    private final DonorMapManager mapManager;
    private final BloodGroupSetManager setManager;
    private final RequestListManager requestListManager;
    private final DonorHistoryManager historyManager;
    private final DonorAvailabilityService availabilityService;

    public ReportService(DonorListManager listManager,
                         DonorMapManager mapManager,
                         BloodGroupSetManager setManager,
                         RequestListManager requestListManager,
                         DonorHistoryManager historyManager,
                         DonorAvailabilityService availabilityService)
    {
        this.listManager = listManager;
        this.mapManager = mapManager;
        this.setManager = setManager;
        this.requestListManager = requestListManager;
        this.historyManager = historyManager;
        this.availabilityService = availabilityService;
    }

    @Override
    public String generateSummaryReport()
    {
        List<Donor> allDonors = listManager.getAllDonors();
        int totalDonors = allDonors.size();
        int availableDonors = availabilityService.getAvailableDonors().size();
        int unavailableDonors = totalDonors - availableDonors;
        long eligibleCount = getEligibleDonors().size();
        int totalUnits = getTotalBloodUnitsDonated();
        double avgAge = DataUtils.calculateAverageAge(allDonors);

        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("             SYSTEM SUMMARY & STATISTICS REPORT             \n");
        sb.append("============================================================\n");
        sb.append(String.format("  Organization              : %s\n", Person.SYSTEM_ORGANIZATION));
        sb.append(String.format("  Total Person Objects      : %d\n", Person.getTotalPersonsCreated()));
        sb.append(String.format("  Registered Donors         : %d (Eligible: %d)\n", totalDonors, eligibleCount));
        sb.append(String.format("  Average Donor Age         : %.2f yrs\n", avgAge));
        sb.append(String.format("  Available / Unavailable   : %d / %d\n", availableDonors, unavailableDonors));
        sb.append(String.format("  Active Blood Groups       : %d / %d\n",
                setManager.getActiveBloodGroups().size(),
                setManager.getSupportedBloodGroups().size()));
        sb.append(String.format("  Total Blood Requests      : %d (Pending: %d, Critical Pending: %d)\n",
                requestListManager.getTotalRequestCount(),
                requestListManager.getPendingRequestCount(),
                getCriticalBloodRequests().size()));
        sb.append(String.format("  Total Donations Recorded  : %d (Units Collected: %d)\n",
                historyManager.getTotalDonationsCount(),
                totalUnits));
        sb.append("============================================================");
        return sb.toString();
    }

    @Override
    public String generateBloodGroupReport()
    {
        TreeMap<String, Integer> sortedCounts = mapManager.getBloodGroupCountMap();
        StringBuilder sb = new StringBuilder();
        sb.append("------------------------------------------------------------\n");
        sb.append("     BLOOD GROUP COUNTS (Stored in Sorted TreeMap)          \n");
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("  %-15s | %-15s\n", "Blood Group", "Donor Count"));
        sb.append("------------------------------------------------------------\n");
        for (Map.Entry<String, Integer> entry : sortedCounts.entrySet())
        {
            sb.append(String.format("  %-15s | %-15d\n", entry.getKey(), entry.getValue().intValue()));
        }
        sb.append("------------------------------------------------------------");
        return sb.toString();
    }

    @Override
    public String generateAvailabilityMatrixReport()
    {
        int[][] matrix = availabilityService.buildBloodGroupAvailabilityMatrix();
        String[] groups = BloodGroupManager.SUPPORTED_BLOOD_GROUPS;

        StringBuffer sb = new StringBuffer();
        sb.append("------------------------------------------------------------\n");
        sb.append("   BLOOD GROUP AVAILABILITY MATRIX (2D int[][] Array)       \n");
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("  %-12s | %-10s | %-12s | %-12s\n",
                "Blood Group", "Total", "Available", "Unavailable"));
        sb.append("------------------------------------------------------------\n");
        for (int row = 0; row < groups.length; row++)
        {
            sb.append(String.format("  %-12s | %-10d | %-12d | %-12d\n",
                    groups[row], matrix[row][0], matrix[row][1], matrix[row][2]));
        }
        sb.append("------------------------------------------------------------");
        return sb.toString();
    }

    // ========================================================================
    // STREAM API, LAMBDA EXPRESSIONS & METHOD REFERENCES (Phase 3)
    // ========================================================================

    public List<Donor> getEligibleDonors()
    {
        return listManager.getAllDonors().stream()
                .filter(donor -> {
                    donor.refreshEligibility();
                    return Boolean.TRUE.equals(donor.getEligibility().isEligible());
                })
                .collect(Collectors.toList());
    }

    public List<Donor> getAvailableDonorsByBloodGroup(String bloodGroup)
    {
        String target = BloodGroupManager.normalizeBloodGroup(bloodGroup);
        return listManager.getAllDonors().stream()
                .filter(d -> Boolean.TRUE.equals(d.isAvailable()))
                .filter(d -> d.getBloodGroup().equalsIgnoreCase(target))
                .collect(Collectors.toList());
    }

    public List<Donor> getTopDonorsByDonationCount(int limit)
    {
        return listManager.getAllDonors().stream()
                .sorted(new DonorDonationCountComparator())
                .limit(Math.max(1, limit))
                .collect(Collectors.toList());
    }

    public List<Donor> getDonorsSkippingFirst(int skipCount)
    {
        return listManager.getAllDonors().stream()
                .sorted()
                .skip(Math.max(0, skipCount))
                .collect(Collectors.toList());
    }

    public int getTotalBloodUnitsDonated()
    {
        return historyManager.getAllDonationRecords().stream()
                .mapToInt(DonationRecord::getUnitsDonated)
                .sum();
    }

    public List<String> getDistinctDonorCities()
    {
        return listManager.getAllDonors().stream()
                .map(d -> d.getAddress().getCity())
                .filter(city -> city != null && !city.isEmpty())
                .distinct()
                .sorted(String::compareToIgnoreCase)
                .collect(Collectors.toList());
    }

    public List<Donor> getDonorsByCity(String city)
    {
        return DataUtils.filterPersonsByCity(listManager.getAllDonors(), city);
    }

    public List<BloodRequest> getCriticalBloodRequests()
    {
        return requestListManager.getAllRequests().stream()
                .filter(r -> "CRITICAL".equalsIgnoreCase(r.getUrgencyLevel())
                        || "HIGH".equalsIgnoreCase(r.getUrgencyLevel()))
                .collect(Collectors.toList());
    }

    public Map<String, Integer> getHospitalWiseDonationUnits()
    {
        return historyManager.getAllDonationRecords().stream()
                .collect(Collectors.groupingBy(
                        DonationRecord::getHospitalName,
                        TreeMap::new,
                        Collectors.summingInt(DonationRecord::getUnitsDonated)
                ));
    }

    public Map<String, Long> getBloodGroupStreamCounts()
    {
        return listManager.getAllDonors().stream()
                .collect(Collectors.groupingBy(
                        Donor::getBloodGroup,
                        TreeMap::new,
                        Collectors.counting()
                ));
    }

    public List<Donor> getSortedDonorsByNaturalId()
    {
        ArrayList<Donor> copy = listManager.getAllDonors();
        Collections.sort(copy);
        return copy;
    }

    public List<Donor> getSortedDonorsByDonationCount()
    {
        ArrayList<Donor> copy = listManager.getAllDonors();
        copy.sort(new DonorDonationCountComparator());
        return copy;
    }

    /**
     * Combines Stream API pipelines into a comprehensive analytics report.
     */
    public String generateStreamAnalyticsReport()
    {
        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("        STREAM API & LAMBDA ANALYTICS REPORT                \n");
        sb.append("============================================================\n");
        sb.append("1. Eligible & Available Donors (filter)   : ")
                .append(getEligibleDonors().size()).append("\n");
        sb.append("2. Total Units Donated (mapToInt + sum)   : ")
                .append(getTotalBloodUnitsDonated()).append(" unit(s)\n");
        sb.append("3. Distinct Donor Cities (map + distinct) : ")
                .append(getDistinctDonorCities()).append("\n");
        sb.append("4. Critical/High Requests (filter + count): ")
                .append(getCriticalBloodRequests().stream().count()).append("\n");

        sb.append("5. Top 3 Donors by Donation Count (sorted + limit):\n");
        for (Donor d : getTopDonorsByDonationCount(3))
        {
            sb.append("   - ").append(d.getId()).append(" | ").append(d.getName())
                    .append(" (").append(d.getBloodGroup()).append(") -> ")
                    .append(d.getDonationCount()).append(" donation(s)\n");
        }

        sb.append("6. Hospital-Wise Units Collected (groupingBy + summingInt):\n");
        Map<String, Integer> hospitalStats = getHospitalWiseDonationUnits();
        if (hospitalStats.isEmpty())
        {
            sb.append("   - No donations recorded yet.\n");
        }
        else
        {
            hospitalStats.forEach((hospital, units) ->
                    sb.append("   - ").append(hospital).append(": ").append(units).append(" unit(s)\n"));
        }

        sb.append("7. Blood Group Stream Counts (groupingBy + counting):\n");
        getBloodGroupStreamCounts().forEach((group, count) ->
                sb.append("   - ").append(group).append(": ").append(count).append(" donor(s)\n"));
        sb.append("============================================================");
        return sb.toString();
    }

    public String generateCollectionsInspectionReport()
    {
        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("       UNIT 2 COLLECTIONS FRAMEWORK INSPECTION REPORT       \n");
        sb.append("============================================================\n");

        sb.append("1. ArrayList<Donor> (Registered Donors Count): ")
                .append(listManager.getDonorCount()).append("\n");
        sb.append("2. LinkedList<BloodRequest> (Request Queue Order): ")
                .append(requestListManager.getTotalRequestCount()).append(" request(s)\n");
        sb.append("3. PriorityQueue<BloodRequest> (Urgency Heap Size): ")
                .append(requestListManager.getPrioritizedQueue().size()).append(" request(s)\n");
        sb.append("4. HashSet<String> (Unique Donor IDs): ")
                .append(listManager.getUniqueDonorIds()).append("\n");

        LinkedHashSet<String> supported = setManager.getSupportedBloodGroups();
        sb.append("5. LinkedHashSet<String> (8 Blood Groups in Insertion Order): ")
                .append(supported).append("\n");

        TreeSet<String> sortedIds = listManager.getSortedDonorIds();
        sb.append("6. TreeSet<String> (Sorted Donor IDs): ")
                .append(sortedIds).append("\n");

        sb.append("7. HashMap<String, Donor> (O(1) Lookup Keys Count): ")
                .append(mapManager.getDonorHashMap().size()).append("\n");

        LinkedHashMap<String, Donor> insertionMap = mapManager.getDonorInsertionMap();
        sb.append("8. LinkedHashMap<String, Donor> (Registration Order): ")
                .append(insertionMap.keySet()).append("\n");

        TreeMap<String, Integer> groupCounts = mapManager.getBloodGroupCountMap();
        sb.append("9. TreeMap<String, Integer> (Sorted Blood Group Counts): ")
                .append(groupCounts).append("\n");
        sb.append("============================================================");
        return sb.toString();
    }

    public String generatePolymorphicPeopleDirectory()
    {
        ArrayList<Person> people = new ArrayList<>();
        for (Donor donor : listManager.getAllDonors())
        {
            people.add(donor);
        }
        for (BloodRequest request : requestListManager.getAllRequests())
        {
            if (request.getPatient() != null)
            {
                people.add(request.getPatient());
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("    POLYMORPHIC PERSON DIRECTORY (Donor & Patient as Person)\n");
        sb.append("============================================================\n");
        for (Person person : people)
        {
            sb.append("  ").append(person.getDisplaySummary()).append("\n");
        }
        sb.append("  Average Age (Wildcard ? extends Person): ")
                .append(DataUtils.calculateAverageAge(people)).append(" yrs\n");
        sb.append("============================================================");
        return sb.toString();
    }
}
