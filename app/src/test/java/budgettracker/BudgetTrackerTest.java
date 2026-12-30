
package budgettracker;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class BudgetTrackerTest {
    @Test 
    void appLaunchesCleanly() {
        BudgetTracker classUnderTest = new BudgetTracker();
    }
    @Test
    void testSaveData(){
        Category testParentCategory = new Category("Test Parent Category", null);
        Category testChildCategory = new Category("Test Child Category", testParentCategory);
        Transaction testTransaction = new Transaction("Walmart", LocalDate.of(2026, 12, 28), new BigDecimal("100.00"), testChildCategory);

        List<Category> testCategories = List.of(testParentCategory, testChildCategory);
        List<Transaction> testTransactions = List.of(testTransaction);

        BudgetData testBudgetData = new BudgetData(testCategories, testTransactions);
        BudgetDataManager testBudgetDataManager = new BudgetDataManager();

        testBudgetDataManager.saveData(testBudgetData);

        BudgetDataManager.LoadedBudgetData loadedData = testBudgetDataManager.loadBudgetData();

        Category loadedCategoriesParent = loadedData.categories().get(0);
        Category loadedCategoriesChild = loadedData.categories().get(1);
        Transaction loadedTransaction = loadedData.transactions().get(0);

        assertEquals(2, loadedData.categories().size());
        assertSame(loadedCategoriesParent, loadedCategoriesChild.getParentCategory());
        assertSame(loadedTransaction.getCategory(), loadedCategoriesChild);
    }
}
