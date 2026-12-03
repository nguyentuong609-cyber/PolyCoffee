package DAO;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import Entity.Users;


public class UserDAOLoginDbTest {
	private static final String TEST_PREFIX = "junit_log_";
	
	private UserDAO userDAO;
    private String seededUsername;
    
    @BeforeEach
    void setUp() {
        userDAO = new UserDAO();
        seededUsername = TEST_PREFIX + UUID.randomUUID().toString().substring(0, 8);

        Users user = new Users();
        user.setUserName(seededUsername);
        user.setUserPhone("0901234567");
        user.setEmail(seededUsername + "@test.local");
        user.setPassword("Pass@123");
        user.setRole("USER");
        userDAO.CreateUser(user);
    }

    @AfterEach
    void cleanUpTestData() {
        List<Users> allUsers = userDAO.findAll();
        for (Users u : allUsers) {
            if (u.getUserName() != null && u.getUserName().startsWith(TEST_PREFIX) && u.getUserId() != null) {
                userDAO.DeleteUser(u.getUserId());
            }
        }
    }
    
 // TC_LOG_01: Valid username lookup returns persisted user with expected password and role
    @Test
    void findById_existingUsername_returnsMatchingUserForLogin() {
        Users found = userDAO.FindByID(seededUsername);

        assertNotNull(found, "Seeded user should be found in DB");
        assertEquals(seededUsername, found.getUserName());
        assertEquals("Pass@123", found.getPassword());
        assertEquals("USER", found.getRole());
    }

    // TC_LOG_03: Unknown username lookup returns null and leaves DB unchanged
    @Test
    void findById_unknownUsername_returnsNull() {
        String unknown = TEST_PREFIX + "missing_" + UUID.randomUUID().toString().substring(0, 6);

        Users found = userDAO.FindByID(unknown);

        assertNull(found, "Non-existent username should return null");
        assertNotNull(userDAO.FindByID(seededUsername), "Existing seeded row should remain intact");
    }

    // TC_LOG_04: Null or empty username lookup returns null safely
    @Test
    void findById_nullOrEmptyUsername_returnsNullWithoutException() {
        assertNull(userDAO.FindByID(null));
        assertNull(userDAO.FindByID(""));
    }

    // TC_LOG_05: Case sensitivity check against DB collation / JPA query
    @Test
    void findById_uppercaseUsername_verifiesDbCollationBehavior() {
        Users found = userDAO.FindByID(seededUsername.toUpperCase());

        // Note: SQL Server default CI collation returns the row; CS collation returns null.
        // Verify consistency with actual DB row if returned.
        if (found != null) {
            assertEquals(seededUsername, found.getUserName());
        }
    }
}
