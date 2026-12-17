package runner;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight console runner for executing JUnit 5 @Test classes directly
 * without requiring Maven Central network access.
 */
public class JUnit5ConsoleRunner
{
    public static void main(String[] args) throws Exception
    {
        String[] testClasses = {
                "model.BloodGroupAndEligibilityTest",
                "service.DonorServicesTest",
                "service.RequestAndDonationServiceTest",
                "utility.FileHandlerAndPersistenceTest",
                "thread.ConcurrencyIntegrationTest"
        };

        int total = 0;
        int passed = 0;
        List<String> failures = new ArrayList<>();

        for (String className : testClasses)
        {
            Class<?> clazz = Class.forName(className);
            Constructor<?> ctor = clazz.getDeclaredConstructor();
            ctor.setAccessible(true);

            List<Method> beforeEachMethods = new ArrayList<>();
            List<Method> testMethods = new ArrayList<>();
            for (Method m : clazz.getDeclaredMethods())
            {
                if (m.isAnnotationPresent(BeforeEach.class))
                {
                    m.setAccessible(true);
                    beforeEachMethods.add(m);
                }
                if (m.isAnnotationPresent(Test.class))
                {
                    m.setAccessible(true);
                    testMethods.add(m);
                }
            }

            System.out.println("=== Running " + className + " (" + testMethods.size() + " tests) ===");
            for (Method testMethod : testMethods)
            {
                total++;
                Object instance = ctor.newInstance();
                try
                {
                    for (Method before : beforeEachMethods)
                    {
                        before.invoke(instance);
                    }
                    testMethod.invoke(instance);
                    passed++;
                    System.out.println("  [PASS] " + className + "." + testMethod.getName());
                }
                catch (InvocationTargetException ex)
                {
                    Throwable cause = ex.getTargetException();
                    failures.add(className + "." + testMethod.getName() + " -> " + cause);
                    System.out.println("  [FAIL] " + className + "." + testMethod.getName() + " : " + cause.getMessage());
                    cause.printStackTrace(System.out);
                }
            }
        }

        System.out.println("\n============================================================");
        System.out.println("JUNIT 5 TEST SUMMARY: Passed " + passed + " / " + total + " tests.");
        System.out.println("============================================================");

        if (!failures.isEmpty())
        {
            System.exit(1);
        }
    }
}
