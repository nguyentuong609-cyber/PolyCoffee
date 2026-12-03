package SeleniumTests;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import DAO.UserDAO;
import Entity.Users;

public class AuthSeleniumDbTest {
	
	private static final String BASE_URL = "http://localhost:8080/PolyCoffee"; // Update context path if different
    private static final String TEST_PREFIX = "sel_auth_";

    private WebDriver driver;
    private WebDriverWait wait;
    private UserDAO userDAO;
    private String testUsername;
    

    @BeforeEach
    void setUp() {
        userDAO = new UserDAO();
        testUsername = TEST_PREFIX + UUID.randomUUID().toString().substring(0, 8);

        driver = new FirefoxDriver();
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    @AfterEach
    void tearDown() {
        String dupUsername = (testUsername != null) ? "dup_" + testUsername : null;
        String dupEmail = (testUsername != null) ? "other_" + testUsername + "@test.local" : null;
        String primaryEmail = (testUsername != null) ? testUsername + "@test.local" : null;

        if (testUsername != null || dupUsername != null || primaryEmail != null || dupEmail != null) {
            for (Users u : userDAO.findAll()) {
                boolean matchesUsername = testUsername != null && testUsername.equals(u.getUserName());
                boolean matchesDupUsername = dupUsername != null && dupUsername.equals(u.getUserName());
                boolean matchesEmail = (primaryEmail != null && primaryEmail.equals(u.getEmail()))
                        || (dupEmail != null && dupEmail.equals(u.getEmail()));

                if ((matchesUsername || matchesDupUsername || matchesEmail) && u.getUserId() != null) {
                    userDAO.DeleteUser(u.getUserId());
                }
            }
        }

        if (driver != null) {
            driver.quit();
        }
    }

    private void seedUser(String username, String password) {
        Users u = new Users();
        u.setUserName(username);
        u.setUserPhone("0901234567");
        u.setEmail(username + "@test.local");
        u.setPassword(password);
        u.setRole("USER");
        userDAO.CreateUser(u);
    }

    // TC_SEL_REG_01: Valid registration via UI + DB verification + cleanup
    @Test
    void register_validUser_persistsInDatabaseAndNavigatesToLogin() {
        driver.get(BASE_URL + "/dang-ky.jsp");

        driver.findElement(By.name("username")).sendKeys(testUsername);
        driver.findElement(By.name("phone")).sendKeys("0901234567");
        driver.findElement(By.name("email")).sendKeys(testUsername + "@test.local");
        driver.findElement(By.name("password")).sendKeys("Pass@123");
        driver.findElement(By.cssSelector("form button[type='submit']")).click();

        // Wait for login form or success/error text rather than relying solely on URL change
        wait.until(ExpectedConditions.or(
                ExpectedConditions.presenceOfElementLocated(By.id("login-form")),
                ExpectedConditions.textToBePresentInElementLocated(By.tagName("body"), "Đăng ký thành công"),
                ExpectedConditions.textToBePresentInElementLocated(By.tagName("body"), "Tên đăng nhập đã tồn tại!")
        ));
        

        Users dbUser = userDAO.findAll().stream()
                .filter(u -> testUsername.equals(u.getUserName()))
                .findFirst()
                .orElse(null);

        assertNotNull(dbUser, "Registered user should exist in Users table");
        assertNotNull(dbUser.getUserId(), "Expected generated Integer UserId");
        assertEquals("USER", dbUser.getRole());
        assertEquals(testUsername + "@test.local", dbUser.getEmail());
    }

    // TC_SEL_REG_02: Duplicate username displays error message in UI
    @Test
    void register_duplicateUsername_showsErrorMessageInUi() {
        seedUser(testUsername, "Pass@123");

        driver.get(BASE_URL + "/dang-ky.jsp");
        driver.findElement(By.name("username")).sendKeys(testUsername);
        driver.findElement(By.name("phone")).sendKeys("0909876543");
        driver.findElement(By.name("email")).sendKeys("other_" + testUsername + "@test.local");
        driver.findElement(By.name("password")).sendKeys("Pass@123");
        driver.findElement(By.cssSelector("form button[type='submit']")).click();

        WebElement pageSource = driver.findElement(By.tagName("body"));
        assertTrue(pageSource.getText().contains("Tên đăng nhập đã tồn tại!"));
    }

    // TC_SEL_LOG_01: Valid login via UI with DB user present
    @Test
    void login_validCredentials_authenticatesAndLeavesDbRowIntact() {
        seedUser(testUsername, "Pass@123");

        driver.get(BASE_URL + "/User/dang-nhap.jsp");
        driver.findElement(By.id("username")).sendKeys(testUsername);
        driver.findElement(By.id("password")).sendKeys("Pass@123");
        driver.findElement(By.cssSelector("#login-form button[type='submit']")).click();

        wait.until(ExpectedConditions.urlContains("dang_nhap"));

        Users dbUser = userDAO.FindByID(testUsername);
        assertNotNull(dbUser);
        assertEquals("Pass@123", dbUser.getPassword());
    }

    // TC_SEL_LOG_02 & TC_SEL_LOG_03: Invalid credentials show error and do not log in
    @Test
    void login_unknownUsername_showsErrorMessage() {
        String unknown = "unknown_" + testUsername;

        driver.get(BASE_URL + "/User/dang-nhap.jsp");
        driver.findElement(By.id("username")).sendKeys(unknown);
        driver.findElement(By.id("password")).sendKeys("Pass@123");
        driver.findElement(By.cssSelector("#login-form button[type='submit']")).click();

        WebElement body = driver.findElement(By.tagName("body"));
        assertTrue(body.getText().contains("Tên đăng nhập hoặc mật khẩu không đúng"));
        assertNull(userDAO.FindByID(unknown));
    }
    
}
