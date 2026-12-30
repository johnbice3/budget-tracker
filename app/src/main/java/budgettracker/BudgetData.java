package budgettracker;

import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDate;

public class BudgetData {
    private List<CategoryData> categoryRecords;
    private List<TransactionData> transactionRecords;

    public record CategoryData(long id, String name, Long parentId){}

    public record TransactionData(String storeName, LocalDate date, BigDecimal amount, long categoryId, String notes){}

    public BudgetData(List<Category> categories, List<Transaction> transactions){
        categoryRecords = categories.stream()
            .map(category -> new CategoryData(
                category.getCategoryId(),
                category.getCategoryName(),
                (category.getParentCategory() == null 
                ? null 
                :category.getParentCategory().getCategoryId())
            ))
            .toList();
        transactionRecords = transactions.stream()
            .map(transaction -> new TransactionData(
                transaction.getStore(),
                transaction.getDate(), 
                transaction.getAmount(), 
                transaction.getCategory().getCategoryId(), 
                transaction.getNotes()
            ))
            .toList();
    }
    public BudgetData(){}

    public List<CategoryData> getCategoryRecords(){
        return categoryRecords;
    }
    public List<TransactionData> getTransactionRecords(){
        return transactionRecords;
    }
    public void setCategoryRecords(List<CategoryData> categories){
        this.categoryRecords = categories;
    }
    public void setTransactionRecords(List<TransactionData> transactions){
        this.transactionRecords = transactions;
    }
}
