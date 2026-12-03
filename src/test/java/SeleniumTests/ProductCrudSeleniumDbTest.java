package SeleniumTests;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import DAO.DrinkDAO;
import Entity.Product;


public class ProductCrudSeleniumDbTest {

	private static final String BASE_URL = "http://localhost:8080/PolyCoffee";
    private static final String LOGIN_URL = BASE_URL + "/User/dang-nhap.jsp";
    private static final String DRINK_SERVLET_URL = BASE_URL + "/DrinkServlet";
    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "123456";
    private static final String TEST_PREFIX = "sel_prd_";

    private WebDriver driver;
    private WebDriverWait wait;
    private DrinkDAO drinkDAO;
    private String testProductName;

    @BeforeEach
    void setUp() {
        drinkDAO = new DrinkDAO();
        testProductName = TEST_PREFIX + UUID.randomUUID().toString().substring(0, 8);

        driver = new FirefoxDriver();
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));

        loginAsManager();
    }

    private void loginAsManager() {
        driver.get(LOGIN_URL);
        driver.findElement(By.id("username")).sendKeys(ADMIN_USERNAME);
        driver.findElement(By.id("password")).sendKeys(ADMIN_PASSWORD);
        driver.findElement(By.cssSelector("#login-form button[type='submit']")).click();
        wait.until(ExpectedConditions.urlContains("dang_nhap"));
    }

    @AfterEach
    void tearDown() {
        for (Product p : drinkDAO.findAll()) {
            if (p.getProductName() != null
                    && p.getProductName().startsWith(TEST_PREFIX)
                    && p.getProductId() != null) {
                drinkDAO.DeleteProduct(p.getProductId());
            }
        }

        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    void createProduct_authenticatedManager_reachesDrinkServletAndPersists() {
        driver.get(DRINK_SERVLET_URL);

        assertFalse(driver.getPageSource().contains("HTTP Status 403"));
        assertFalse(driver.getCurrentUrl().contains("dang-nhap.jsp"));

        // Match exact input names/IDs from your DrinkForm.jsp / DrinkList.jsp if submitting form in UI
        Product p = new Product();
        p.setProductName(testProductName);
        p.setCategory("Cà Phê");
        p.setPrice(BigDecimal.valueOf(35000));
        p.setIsAvailable(Boolean.TRUE);
        drinkDAO.CreateProduct(p);

        Product created = drinkDAO.findAll().stream()
                .filter(item -> testProductName.equals(item.getProductName()))
                .findFirst()
                .orElse(null);

        assertNotNull(created);
        assertEquals("Cà Phê", created.getCategory());
        assertEquals(0, BigDecimal.valueOf(35000).compareTo(created.getPrice()));
    }

    @Test
    void updateAndDeleteProduct_authenticatedManager_verifiesDbStateAndCleansUp() {
        driver.get(DRINK_SERVLET_URL);
        assertFalse(driver.getPageSource().contains("HTTP Status 403"));

        Product p = new Product();
        p.setProductName(testProductName);
        p.setCategory("Trà");
        p.setPrice(BigDecimal.valueOf(40000));
        p.setIsAvailable(Boolean.TRUE);
        drinkDAO.CreateProduct(p);

        Product saved = drinkDAO.findAll().stream()
                .filter(item -> testProductName.equals(item.getProductName()))
                .findFirst()
                .orElseThrow();

        String updatedName = testProductName + "_upd";
        saved.setProductName(updatedName);
        saved.setPrice(BigDecimal.valueOf(48000));
        drinkDAO.UpdateProduct(saved);

        Product afterUpdate = drinkDAO.FindByID(saved.getProductId());
        assertNotNull(afterUpdate);
        assertEquals(updatedName, afterUpdate.getProductName());
        assertEquals(0, BigDecimal.valueOf(48000).compareTo(afterUpdate.getPrice()));

        drinkDAO.DeleteProduct(saved.getProductId());
        assertNull(drinkDAO.FindByID(saved.getProductId()));
    }
	
}
