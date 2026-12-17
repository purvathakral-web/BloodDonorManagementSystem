package utility;

import model.Person;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * ============================================================================
 * CLASS: DataUtils
 * SYLLABUS TOPIC: Phase 3 - Generics, Type Safety, Generic Methods (<T>),
 *                           Bounded Type Parameters (<T extends Person>),
 *                           Bounded Wildcards (? extends Person)
 * ============================================================================
 *
 * Provides reusable type-safe generic collection and wildcard analytics helpers
 * across Donor, Patient, BloodRequest, and DonationRecord collections.
 */
public final class DataUtils
{
    private DataUtils()
    {
    }

    /**
     * Generic method <T>: prints any collection cleanly with numbered items.
     */
    public static <T> void printCollection(Collection<T> collection, String header)
    {
        System.out.println("\n--- " + header + " ---");
        if (collection == null || collection.isEmpty())
        {
            System.out.println("  Collection is empty.");
            return;
        }
        int index = 1;
        for (T item : collection)
        {
            System.out.println("  " + (index++) + ". " + item);
        }
        System.out.println("------------------------------------------------------------");
    }

    /**
     * Bounded wildcard (? extends Person): calculates average age across
     * List<Donor>, List<Patient>, or List<Person>.
     */
    public static double calculateAverageAge(List<? extends Person> people)
    {
        if (people == null || people.isEmpty())
        {
            return 0.0;
        }
        double avg = people.stream()
                .mapToInt(Person::getAge)
                .average()
                .orElse(0.0);
        return Math.round(avg * 100.0) / 100.0;
    }

    /**
     * Bounded wildcard (? extends Person): counts Person subtypes residing in a city.
     */
    public static long countPersonsInCity(List<? extends Person> people, String city)
    {
        if (people == null || city == null || city.trim().isEmpty())
        {
            return 0;
        }
        String target = city.trim();
        return people.stream()
                .filter(p -> p.getAddress() != null && target.equalsIgnoreCase(p.getAddress().getCity()))
                .count();
    }

    /**
     * Bounded generic type parameter <T extends Person>: filters any Person list by city.
     */
    public static <T extends Person> List<T> filterPersonsByCity(List<T> people, String city)
    {
        if (people == null || city == null || city.trim().isEmpty())
        {
            return List.of();
        }
        String target = city.trim();
        return people.stream()
                .filter(p -> p.getAddress() != null && target.equalsIgnoreCase(p.getAddress().getCity()))
                .collect(Collectors.toList());
    }
}
