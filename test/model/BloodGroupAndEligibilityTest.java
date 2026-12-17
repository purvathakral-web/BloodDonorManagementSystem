package model;

import exception.InvalidBloodGroupException;
import org.junit.jupiter.api.Test;
import utility.BloodGroupValidator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BloodGroupAndEligibilityTest
{
    @Test
    void validatesAndNormalizesAllSupportedBloodGroups() throws Exception
    {
        BloodGroupValidator validator = new BloodGroupValidator();
        assertEquals("O-", validator.validateAndNormalize(" o- "));
        assertEquals("AB+", validator.validateAndNormalize("ab+"));
        assertThrows(InvalidBloodGroupException.class, () -> validator.validateAndNormalize("XYZ"));
    }

    @Test
    void checksMedicalBloodCompatibilityMatrix()
    {
        assertTrue(BloodGroupManager.canDonateTo("O-", "AB+"));
        assertTrue(BloodGroupManager.canDonateTo("O-", "O-"));
        assertTrue(BloodGroupManager.canDonateTo("A+", "AB+"));
        assertFalse(BloodGroupManager.canDonateTo("AB+", "O-"));
        assertFalse(BloodGroupManager.canDonateTo("B+", "A+"));
    }

    @Test
    void evaluatesDonorEligibilityBoundaries()
    {
        DonorEligibility eligible = new DonorEligibility(18, 50.0, true);
        assertTrue(eligible.isEligible());

        DonorEligibility underAge = new DonorEligibility(17, 60.0, true);
        assertFalse(underAge.isEligible());

        DonorEligibility overAge = new DonorEligibility(66, 60.0, true);
        assertFalse(overAge.isEligible());

        DonorEligibility underWeight = new DonorEligibility(25, 49.5, true);
        assertFalse(underWeight.isEligible());

        DonorEligibility unavailable = new DonorEligibility(25, 65.0, false);
        assertFalse(unavailable.isEligible());
    }
}
