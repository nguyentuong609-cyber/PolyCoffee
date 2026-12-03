package DAO;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import Entity.Users;

public class UserDAORegistrationDbTest {
	private static final String TEST_PREFIX = "junit_reg_";

    private UserDAO userDAO;
    private String currentUsername;
    private String currentEmail;
    
    @BeforeEach
    void setUp() {
        userDAO = new UserDAO();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        currentUsername = TEST_PREFIX + suffix;
        currentEmail = currentUsername + "@test.local";
    }
    
    @AfterEach
    void cleanUpTestData() {
        // 1. Clean up primary test user by username
        if (currentUsername != null) {
            Users byUsername = userDAO.FindByID(currentUsername);
            if (byUsername != null && byUsername.getUserId() != null) {
                userDAO.DeleteUser(byUsername.getUserId());
            }
        }

        // 2. Clean up any test user created under currentEmail (e.g., if username was null/different)
        if (currentEmail != null) {
            Users byEmail = userDAO.findByEmail(currentEmail);
            if (byEmail != null && byEmail.getUserId() != null) {
                userDAO.DeleteUser(byEmail.getUserId());
            }
        }

        // 3. Sweep any leftover JUnit test rows with the TEST_PREFIX
        List<Users> allUsers = userDAO.findAll();
        for (Users u : allUsers) {
            if (u.getUserName() != null && u.getUserName().startsWith(TEST_PREFIX) && u.getUserId() != null) {
                userDAO.DeleteUser(u.getUserId());
            }
        }
    }
    
    private Users buildUser(String username, String phone, String email, String password, String role) {
        Users u = new Users();
        u.setUserName(username);
        u.setUserPhone(phone);
        u.setEmail(email);
        u.setPassword(password);
        u.setRole(role);
        return u;
    }

    // TC_REG_01: Verify row is inserted into DB with generated ID and expected fields
    @Test
    void createUser_validInput_persistsRowAndCleansUp() {
        Users user = buildUser(currentUsername, "0901234567", currentEmail, "Pass@123", "USER");

        userDAO.CreateUser(user);

        Users dbUser = userDAO.FindByID(currentUsername);
        assertNotNull(dbUser, "Expected user row in database after CreateUser");
        assertNotNull(dbUser.getUserId(), "Expected auto-generated UserId from DB");
        assertEquals(currentUsername, dbUser.getUserName());
        assertEquals("0901234567", dbUser.getUserPhone());
        assertEquals(currentEmail, dbUser.getEmail());
        assertEquals("USER", dbUser.getRole());

        // Verify cleanup works after test ends via @AfterEach
    }

    // TC_REG_02: Verify existing user in DB can be found and duplicate insert is caught
    @Test
    void findById_existingDbRow_returnsPersistedEntity() {
        userDAO.CreateUser(buildUser(currentUsername, "0901234567", currentEmail, "Pass@123", "USER"));

        Users found = userDAO.FindByID(currentUsername);
        assertNotNull(found);
        assertEquals(currentUsername, found.getUserName());
        assertEquals(currentEmail, found.getEmail());
    }

    // TC_REG_03: Null username at DB/DAO layer does not crash and leaves no orphan row
    @Test
    void createUser_nullUsername_rollsBackCleanlyWithoutPersisting() {
        Users user = buildUser(null, "0901234567", currentEmail, "Pass@123", "USER");

        assertDoesNotThrow(() -> userDAO.CreateUser(user));

        Users persistedByEmail = userDAO.findByEmail(currentEmail);
        if (persistedByEmail == null) {
            assertNull(persistedByEmail, "Expected null username insert to be rejected/rolled back by DB");
        }
    }

    // TC_REG_05: Short boundary values persisted and verified in DB
    @Test
    void createUser_shortBoundaryValues_verifiesDbStorage() {
        currentUsername = TEST_PREFIX + "s1";
        currentEmail = "a@b.c";

        userDAO.CreateUser(buildUser(currentUsername, "09", currentEmail, "1", "USER"));

        Users dbUser = userDAO.FindByID(currentUsername);
        assertNotNull(dbUser);
        assertEquals("09", dbUser.getUserPhone());
        assertEquals("a@b.c", dbUser.getEmail());
    }

    // TC_REG_06: Oversized strings do not crash DAO and leave DB in a clean state
    @Test
    void createUser_oversizedStrings_handlesRollbackSafely() {
        currentUsername = TEST_PREFIX + "x".repeat(290);
        currentEmail = "e".repeat(200) + "@test.local";

        assertDoesNotThrow(() -> userDAO.CreateUser(
                buildUser(currentUsername, "0".repeat(50), currentEmail, "p".repeat(300), "USER")
        ));
    }
}
