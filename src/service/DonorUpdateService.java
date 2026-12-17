package service;

import collection.DonorListManager;
import collection.DonorMapManager;
import dao.DonorDAO;
import exception.DonorNotFoundException;
import exception.DuplicateDonorException;
import exception.InvalidDonorDetailsException;
import model.Donor;
import utility.AgeValidator;
import utility.InputValidator;
import utility.PhoneValidator;

/**
 * ============================================================================
 * CLASS: DonorUpdateService
 * SYLLABUS TOPIC: Unit 1A - Encapsulation (Using Setters for Controlled Updates)
 *                 Unit 1C - Checked & Unchecked Exception Handling
 *                 Unit 2  - Keeping HashSet and HashMap Consistent on Update
 * ============================================================================
 *
 * Updates an existing donor's contact info, city/address, age, or weight.
 */
public class DonorUpdateService
{
    private final DonorListManager listManager;
    private final DonorMapManager mapManager;
    private final InputValidator inputValidator;
    private final PhoneValidator phoneValidator;
    private final AgeValidator ageValidator;

    private DonorDAO donorDAO;
    private boolean onlineMode;

    public DonorUpdateService(DonorListManager listManager, DonorMapManager mapManager)
    {
        this.listManager = listManager;
        this.mapManager = mapManager;
        this.inputValidator = new InputValidator();
        this.phoneValidator = new PhoneValidator();
        this.ageValidator = new AgeValidator();
        this.onlineMode = false;
    }

    public void configurePersistence(DonorDAO donorDAO, boolean onlineMode)
    {
        this.donorDAO = donorDAO;
        this.onlineMode = onlineMode;
    }

    public synchronized Donor updatePhone(String donorId, String newPhone)
            throws DonorNotFoundException, DuplicateDonorException
    {
        Donor donor = getDonorOrThrow(donorId);
        phoneValidator.validateOrThrow(newPhone);

        String oldPhone = donor.getContact().getPhoneNumber();
        String cleanedNewPhone = newPhone.trim();
        if (!oldPhone.equals(cleanedNewPhone) && listManager.containsPhoneNumber(cleanedNewPhone))
        {
            throw new DuplicateDonorException("Phone number " + cleanedNewPhone + " is already used by another donor.");
        }

        donor.getContact().setPhoneNumber(cleanedNewPhone);
        if (onlineMode && donorDAO != null)
        {
            try
            {
                donorDAO.updateDonor(donor);
            }
            catch (RuntimeException ex)
            {
                donor.getContact().setPhoneNumber(oldPhone);
                throw ex;
            }
        }
        listManager.updatePhoneNumber(oldPhone, cleanedNewPhone);
        return donor;
    }

    public synchronized Donor updateEmail(String donorId, String newEmail) throws DonorNotFoundException
    {
        Donor donor = getDonorOrThrow(donorId);
        inputValidator.requireNonEmpty(newEmail, "Email");
        if (!inputValidator.isValidEmail(newEmail))
        {
            throw new InvalidDonorDetailsException("Invalid email format: " + newEmail);
        }
        String oldEmail = donor.getContact().getEmail();
        donor.getContact().setEmail(newEmail);
        if (onlineMode && donorDAO != null)
        {
            try
            {
                donorDAO.updateDonor(donor);
            }
            catch (RuntimeException ex)
            {
                donor.getContact().setEmail(oldEmail);
                throw ex;
            }
        }
        return donor;
    }

    public synchronized Donor updateCityAndAddress(String donorId, String street, String city, String state, String pincode)
            throws DonorNotFoundException
    {
        Donor donor = getDonorOrThrow(donorId);
        inputValidator.requireNonEmpty(city, "City");
        String oldStreet = donor.getAddress().getStreet();
        String oldCity = donor.getAddress().getCity();
        String oldState = donor.getAddress().getState();
        String oldPin = donor.getAddress().getPincode();

        donor.getAddress().setStreet(street);
        donor.getAddress().setCity(city);
        donor.getAddress().setState(state);
        donor.getAddress().setPincode(pincode);
        if (onlineMode && donorDAO != null)
        {
            try
            {
                donorDAO.updateDonor(donor);
            }
            catch (RuntimeException ex)
            {
                donor.getAddress().setStreet(oldStreet);
                donor.getAddress().setCity(oldCity);
                donor.getAddress().setState(oldState);
                donor.getAddress().setPincode(oldPin);
                throw ex;
            }
        }
        return donor;
    }

    public synchronized Donor updateAgeAndWeight(String donorId, int newAge, double newWeightKg)
            throws DonorNotFoundException
    {
        Donor donor = getDonorOrThrow(donorId);
        ageValidator.validateAgeOrThrow(newAge);
        ageValidator.validateWeightOrThrow(Double.valueOf(newWeightKg));
        int oldAge = donor.getAge();
        Double oldWeight = donor.getWeightKg();

        donor.setAge(newAge);
        donor.setWeightKg(Double.valueOf(newWeightKg));
        if (onlineMode && donorDAO != null)
        {
            try
            {
                donorDAO.updateDonor(donor);
            }
            catch (RuntimeException ex)
            {
                donor.setAge(oldAge);
                donor.setWeightKg(oldWeight);
                throw ex;
            }
        }
        return donor;
    }

    private Donor getDonorOrThrow(String donorId) throws DonorNotFoundException
    {
        Donor donor = mapManager.getDonorById(donorId);
        if (donor == null)
        {
            throw new DonorNotFoundException(donorId, "Cannot update: Donor ID " + donorId + " not found.");
        }
        return donor;
    }
}
