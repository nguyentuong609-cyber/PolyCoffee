package DAO;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import Entity.Product;

public class DrinkDAOCrudDbTest {

	private static final String TEST_PREFIX = "junit_prd_";

    private DrinkDAO drinkDAO;
    private List<Integer> createdProductIds;

    @BeforeEach
    void setUp() {
        drinkDAO = new DrinkDAO();
        createdProductIds = new ArrayList<>();
    }

    @AfterEach
    void cleanUpTestData() {
        for (Integer id : createdProductIds) {
            if (id != null && drinkDAO.FindByID(id) != null) {
                drinkDAO.DeleteProduct(id);
            }
        }

        for (Product p : drinkDAO.findAll()) {
            if (p.getProductName() != null
                    && p.getProductName().startsWith(TEST_PREFIX)
                    && p.getProductId() != null) {
                drinkDAO.DeleteProduct(p.getProductId());
            }
        }
    }

    private Product buildTestProduct(String categoryLabel, BigDecimal price) {
        Product p = new Product();
        p.setProductName(TEST_PREFIX + UUID.randomUUID().toString().substring(0, 8));
        p.setCategory(categoryLabel);
        p.setIsAvailable(Boolean.TRUE);
        p.setProductIMG("junit_test.png");
        p.setPrice(price);
        p.setDrinkDescription("JUnit automated test product");
        return p;
    }

    private Integer persistAndTrack(Product p) {
        drinkDAO.CreateProduct(p);
        for (Product item : drinkDAO.findAll()) {
            if (p.getProductName() != null && p.getProductName().equals(item.getProductName())) {
                createdProductIds.add(item.getProductId());
                return item.getProductId();
            }
        }
        return null;
    }

    // TC_PRD_C_01
    @Test
    void createProduct_validProduct_persistsAllFieldsInDatabase() {
        Product product = buildTestProduct("Cà Phê", BigDecimal.valueOf(39000));

        Integer id = persistAndTrack(product);

        assertNotNull(id);
        Product dbProduct = drinkDAO.FindByID(id);
        assertNotNull(dbProduct);
        assertEquals(product.getProductName(), dbProduct.getProductName());
        assertEquals("Cà Phê", dbProduct.getCategory());
        assertEquals(Boolean.TRUE, dbProduct.getIsAvailable());
        assertEquals("junit_test.png", dbProduct.getProductIMG());
        assertEquals(0, BigDecimal.valueOf(39000).compareTo(dbProduct.getPrice()));
        assertEquals("JUnit automated test product", dbProduct.getDrinkDescription());
    }

    // TC_PRD_R_01a
    @Test
    void findById_existingAndMissingId_returnsExpectedProductOrNull() {
        Integer id = persistAndTrack(buildTestProduct("Trà", BigDecimal.valueOf(42000)));
        assertNotNull(id);

        Product found = drinkDAO.FindByID(id);
        assertNotNull(found);
        assertEquals(id, found.getProductId());

        assertNull(drinkDAO.FindByID(999_999_999));
    }

    // TC_PRD_R_01b
    @Test
    void findByCate_mappedKeysAndDefault_returnsExpectedCategoryMatches() {
        Integer coffeeId = persistAndTrack(buildTestProduct("Cà Phê", BigDecimal.valueOf(30000)));
        Integer teaId = persistAndTrack(buildTestProduct("Trà", BigDecimal.valueOf(32000)));
        Integer freezeId = persistAndTrack(buildTestProduct("Freeze", BigDecimal.valueOf(49000)));
        Integer cakeId = persistAndTrack(buildTestProduct("Bánh", BigDecimal.valueOf(29000)));

        assertNotNull(coffeeId);
        assertNotNull(teaId);
        assertNotNull(freezeId);
        assertNotNull(cakeId);

        assertTrue(drinkDAO.findByCate("caphe").stream().anyMatch(p -> p.getProductId().equals(coffeeId)));
        assertTrue(drinkDAO.findByCate("tra").stream().anyMatch(p -> p.getProductId().equals(teaId)));
        assertTrue(drinkDAO.findByCate("freeze").stream().anyMatch(p -> p.getProductId().equals(freezeId)));
        assertTrue(drinkDAO.findByCate("other_category").stream().anyMatch(p -> p.getProductId().equals(cakeId)));
    }

    // TC_PRD_U_01
    @Test
    void updateProduct_existingId_updatesFieldsInDatabase() {
        Integer id = persistAndTrack(buildTestProduct("Trà", BigDecimal.valueOf(35000)));
        assertNotNull(id);

        Product existing = drinkDAO.FindByID(id);
        assertNotNull(existing);
        String updatedName = TEST_PREFIX + "upd_" + UUID.randomUUID().toString().substring(0, 6);
        existing.setProductName(updatedName);
        existing.setCategory("Freeze");
        existing.setIsAvailable(Boolean.FALSE);
        existing.setPrice(BigDecimal.valueOf(55000));
        existing.setDrinkDescription("Updated description");

        drinkDAO.UpdateProduct(existing);

        Product dbUpdated = drinkDAO.FindByID(id);
        assertNotNull(dbUpdated);
        assertEquals(updatedName, dbUpdated.getProductName());
        assertEquals("Freeze", dbUpdated.getCategory());
        assertEquals(Boolean.FALSE, dbUpdated.getIsAvailable());
        assertEquals(0, BigDecimal.valueOf(55000).compareTo(dbUpdated.getPrice()));
        assertEquals("Updated description", dbUpdated.getDrinkDescription());
    }

    @Test
    void updateProduct_missingId_doesNotInsertNewProduct() {
        int countBefore = drinkDAO.findAll().size();

        Product missing = new Product();
        missing.setProductId(999_999_999);
        missing.setProductName(TEST_PREFIX + "missing");
        missing.setCategory("Bánh");
        missing.setIsAvailable(Boolean.TRUE);
        missing.setPrice(BigDecimal.valueOf(20000));

        drinkDAO.UpdateProduct(missing);

        assertNull(drinkDAO.FindByID(999_999_999));
        assertEquals(countBefore, drinkDAO.findAll().size());
    }

    // TC_PRD_D_01
    @Test
    void deleteProduct_existingStandaloneId_deletesRowFromDatabase() {
        Integer id = persistAndTrack(buildTestProduct("Bánh", BigDecimal.valueOf(25000)));
        assertNotNull(id);
        assertNotNull(drinkDAO.FindByID(id));

        drinkDAO.DeleteProduct(id);

        assertNull(drinkDAO.FindByID(id));
        createdProductIds.remove(id);
    }

    @Test
    void deleteProduct_missingId_doesNotThrow() {
        assertDoesNotThrow(() -> drinkDAO.DeleteProduct(999_999_999));
    }

}
