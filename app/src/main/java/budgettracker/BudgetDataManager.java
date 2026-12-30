package budgettracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.nio.file.Files;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;

public class BudgetDataManager {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String localAppData = System.getenv("LOCALAPPDATA");
    private final Path appDataPath = Paths.get(localAppData);
    private final Path resolvedAppDataPath = appDataPath.resolve("Budget Tracker");
    private final Path dataFilePath = resolvedAppDataPath.resolve("budget-data.json");

    public BudgetDataManager() {
        objectMapper.registerModule(new JavaTimeModule());
        try {
            Files.createDirectories(dataFilePath.getParent());
        } catch (IOException e){
            System.err.println("Failed to create directory: " + e.getMessage());
        }
    }
    public void saveData(BudgetData budgetData){
        try {
            objectMapper.writeValue(dataFilePath.toFile(), budgetData);
        } catch (IOException e){
            System.err.println("Failed to save budget data: " + e.getMessage());
        }
    }
    public BudgetData loadData(){
        if (Files.exists(dataFilePath)){
            try {
                return objectMapper.readValue(dataFilePath.toFile(), BudgetData.class);
            } catch (IOException e) {
                System.err.println("Failed to load budget data: " + e.getMessage());
            }
        }
        return null;
        
    }
    public List<Category> rebuildCategories(BudgetData budgetData, Map<Long, Category> categoryIds){
        List<Category> categoryList = new ArrayList<>();

        for (BudgetData.CategoryData categoryData : budgetData.getCategoryRecords()){
            Category newCategory = new Category(categoryData.id(), categoryData.name(), null);
            categoryIds.put(newCategory.getCategoryId(), newCategory);
            categoryList.add(newCategory);
        }
        for (BudgetData.CategoryData categoryData : budgetData.getCategoryRecords()){
            if (categoryData.parentId() != null){
                Category currentCategory = categoryIds.get(categoryData.id());
                Category parentCategory = categoryIds.get(categoryData.parentId());
                currentCategory.setParentCategory(parentCategory);
            }
        }
        return categoryList;
    }
    public List<Transaction> rebuildTransactions(BudgetData budgetData, Map<Long, Category> categoryIds){
        List<Transaction> transactionList = new ArrayList<>();
        for (BudgetData.TransactionData transactionData : budgetData.getTransactionRecords()){
            String storeName = transactionData.storeName();
            LocalDate date = transactionData.date();
            BigDecimal amount = transactionData.amount();
            Category category = categoryIds.get(transactionData.categoryId());
            String notes = transactionData.notes();

            transactionList.add(new Transaction(storeName, date, amount, category, notes));
        }

        return transactionList;
    }
    public record LoadedBudgetData(List<Category> categories, List<Transaction> transactions){}

    public LoadedBudgetData loadBudgetData(){
        List<Category> categoryList = new ArrayList<>();
        List<Transaction> transactionList = new ArrayList<>();
        BudgetData budgetData = loadData();
        Map<Long, Category> categoryIds = new HashMap<>();

        if (budgetData == null){
            return new LoadedBudgetData(categoryList, transactionList);
        } else {
            categoryList = rebuildCategories(budgetData, categoryIds);
            transactionList = rebuildTransactions(budgetData, categoryIds);

            return new LoadedBudgetData(categoryList, transactionList);
        }
    }
}
