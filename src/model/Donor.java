package model;

/**
 * ============================================================================
 * CLASS: Donor
 * SYLLABUS TOPIC: Unit 1A - Inheritance (extends Person), Constructor Overloading,
 *                           Method Overloading (Compile-time Polymorphism),
 *                           Method Overriding (Runtime Polymorphism),
 *                           super & this keywords, Composition
 *                 Unit 1B - Wrapper Classes (Double, Boolean, Integer)
 *                 Unit 2  - Comparable<Donor> Natural Ordering
 *                 Phase 3 - Thread-Safe Synchronized Mutations & Serialization
 * ============================================================================
 *
 * Represents a registered blood donor. Inherits common attributes from Person
 * and adds blood group, weight, availability, eligibility, and donation history.
 */
public class Donor extends Person implements Comparable<Donor>
{
    private static final long serialVersionUID = 1L;
    private String bloodGroup;
    private Double weightKg;              // Wrapper class
    private Boolean available;            // Wrapper class
    private String availabilityNote;
    private Integer donationCount;        // Wrapper class
    private DonorEligibility eligibility; // Composition
    private DonorHistory history;         // Composition

    // Overloaded Constructor 1 (minimal details - chains via this)
    public Donor(String id, String name, int age, String bloodGroup)
    {
        this(id, name, age, "Not Specified", new DonorContact(), new DonorAddress(),
                bloodGroup, Double.valueOf(60.0), Boolean.TRUE);
    }

    // Master Constructor using super(...) to initialize parent Person fields
    public Donor(String id, String name, int age, String gender,
                 DonorContact contact, DonorAddress address,
                 String bloodGroup, Double weightKg, Boolean available)
    {
        super(id, name, age, gender, contact, address);
        this.bloodGroup = (bloodGroup != null) ? bloodGroup.trim().toUpperCase() : "O+";
        this.weightKg = (weightKg != null) ? weightKg : Double.valueOf(55.0);
        this.available = (available != null) ? available : Boolean.TRUE;
        this.availabilityNote = Boolean.TRUE.equals(this.available)
                ? "Ready to donate"
                : "Temporarily unavailable";
        this.donationCount = Integer.valueOf(0);
        this.history = new DonorHistory();
        this.eligibility = new DonorEligibility(Integer.valueOf(age), this.weightKg, this.available);
    }

    // Method Overriding (Runtime Polymorphism)
    @Override
    public String getRole()
    {
        return "DONOR";
    }

    public String getBloodGroup()
    {
        return bloodGroup;
    }

    public void setBloodGroup(String bloodGroup)
    {
        if (bloodGroup != null)
        {
            this.bloodGroup = bloodGroup.trim().toUpperCase();
        }
    }

    public Double getWeightKg()
    {
        return weightKg;
    }

    public void setWeightKg(Double weightKg)
    {
        this.weightKg = weightKg;
        refreshEligibility();
    }

    @Override
    public void setAge(int age)
    {
        super.setAge(age);
        refreshEligibility();
    }

    public synchronized Boolean isAvailable()
    {
        return available;
    }

    public synchronized String getAvailabilityNote()
    {
        return availabilityNote;
    }

    // Method Overloading 1 (Compile-time Polymorphism)
    public synchronized void updateAvailability(boolean status)
    {
        this.available = Boolean.valueOf(status);
        this.availabilityNote = status ? "Ready to donate" : "Temporarily unavailable";
        refreshEligibility();
    }

    // Method Overloading 2 (Compile-time Polymorphism - extra reason parameter)
    public synchronized void updateAvailability(boolean status, String note)
    {
        this.available = Boolean.valueOf(status);
        this.availabilityNote = (note != null && !note.trim().isEmpty())
                ? note.trim()
                : (status ? "Ready to donate" : "Temporarily unavailable");
        refreshEligibility();
    }

    public synchronized Integer getDonationCount()
    {
        return donationCount;
    }

    public synchronized void setDonationCount(Integer donationCount)
    {
        this.donationCount = (donationCount != null && donationCount.intValue() >= 0)
                ? donationCount
                : Integer.valueOf(0);
    }

    public DonorEligibility getEligibility()
    {
        return eligibility;
    }

    public DonorHistory getHistory()
    {
        return history;
    }

    public synchronized void recordDonation(DonationRecord record)
    {
        history.addRecord(record);
        this.donationCount = Integer.valueOf(this.donationCount.intValue() + 1);
    }

    public synchronized void refreshEligibility()
    {
        if (this.eligibility == null)
        {
            this.eligibility = new DonorEligibility();
        }
        this.eligibility.evaluate(Integer.valueOf(getAge()), this.weightKg, this.available);
    }

    /**
     * Natural ordering of Donors by Donor ID (ascending).
     */
    @Override
    public int compareTo(Donor other)
    {
        if (other == null)
        {
            return 1;
        }
        String thisId = (getId() != null) ? getId() : "";
        String otherId = (other.getId() != null) ? other.getId() : "";
        return thisId.compareToIgnoreCase(otherId);
    }

    // Method Overriding (Runtime Polymorphism)
    @Override
    public String getDisplaySummary()
    {
        return String.format("%-8s | %-18s | Age: %-2d | Group: %-3s | City: %-12s | Status: %-11s | Donations: %d",
                getId(),
                getName(),
                getAge(),
                bloodGroup,
                getAddress().getCity(),
                Boolean.TRUE.equals(available) ? "Available" : "Unavailable",
                donationCount.intValue());
    }

    @Override
    public void displayDetails()
    {
        super.displayDetails();
        System.out.println("  Blood Group  : " + bloodGroup);
        System.out.println("  Weight       : " + String.format("%.1f kg", weightKg.doubleValue()));
        System.out.println("  Availability : " + (Boolean.TRUE.equals(available) ? "Available" : "Unavailable")
                + " (" + availabilityNote + ")");
        System.out.println("  Eligibility  : " + eligibility.toString());
        System.out.println("  Donations    : " + donationCount + " (Last: " + history.getLastDonationDate() + ")");
    }

    @Override
    public String toString()
    {
        return getDisplaySummary();
    }
}
