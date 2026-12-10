
package budgettracker;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javafx.application.Application;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;



public class BudgetTracker extends Application {
    private ObservableList<Transaction> transactionsList = FXCollections.observableArrayList();
    private ObservableList<Category> categoriesList = FXCollections.observableArrayList();
    private List<String> categoryList = new ArrayList<>(List.of("Groceries", "Mortgage", "Utilities", "Dining"));

    private VBox createMonthlyView(Month month){

        List<Transaction> monthlyTransactions = transactionsList.stream()
            .filter(transaction -> transaction.getDate().getMonth() == month)
            .toList();
        int monthlyTransactionCount = monthlyTransactions.size();
        BigDecimal monthlySpend = monthlyTransactions.stream()
            .map(transaction -> transaction.getAmount())
            .reduce(BigDecimal.ZERO, (currentAmount, transaction) -> currentAmount.add(transaction));

        Map<String, BigDecimal> transactionMap = new HashMap<>(); 
        for (String category: categoryList){
            transactionMap.put(category, BigDecimal.ZERO);
        }
        for (Transaction transaction: monthlyTransactions){
            BigDecimal currentTotal = transactionMap.get(transaction.getCategory());
            BigDecimal updatedTotal = currentTotal.add(transaction.getAmount());
            transactionMap.replace(transaction.getCategory(), updatedTotal);
        }
        VBox monthlyLayout = new VBox();
        HBox header = new HBox();
        NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(Locale.US);
        String stringMonthlySpend = currencyFormatter.format(monthlySpend);
        Label monthInfo = new Label(month + " - Total Spend: " + stringMonthlySpend);
        Label transactionCount = new Label("Transactions: " + monthlyTransactionCount);
        HBox chartArea = new HBox();
        PieChart transactionSummary = new PieChart();
        TableView<CategorySummary> dataTable = new TableView<>();
        dataTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        dataTable.setPrefWidth(300);
        TableColumn<CategorySummary, String> category = new TableColumn<>("Category");
        TableColumn<CategorySummary, BigDecimal> amount = new TableColumn<>("Amount");
        TableColumn<CategorySummary, Double> percentage = new TableColumn<>("Percentage");
        TableColumn<CategorySummary, Long> transactions = new TableColumn<>("Transactions");

        category.setStyle("-fx-alignment: CENTER;");
        amount.setStyle("-fx-alignment: CENTER;");
        percentage.setStyle("-fx-alignment: CENTER;");
        transactions.setStyle("-fx-alignment: CENTER;");
        category.setPrefWidth(80);
        amount.setPrefWidth(70);
        percentage.setPrefWidth(70);
        transactions.setPrefWidth(80);

        dataTable.getColumns().addAll(category, amount, percentage, transactions);

        TableView<Transaction> transactionTable = new TableView<>();
        transactionTable.setPrefWidth(450);
        transactionTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        TableColumn<Transaction, String> store = new TableColumn<>("Store");
        TableColumn<Transaction, LocalDate> date = new TableColumn<>("Date");
        TableColumn<Transaction, BigDecimal> transactionAmount = new TableColumn<>("Amount");
        TableColumn<Transaction, String> transactionCategory = new TableColumn<>("Category");
        TableColumn<Transaction, String> transactionNote = new TableColumn<>("Notes");

        store.setStyle("-fx-alignment: CENTER;");
        date.setStyle("-fx-alignment: CENTER;");
        transactionAmount.setStyle("-fx-alignment: CENTER;");
        transactionCategory.setStyle("-fx-alignment: CENTER;");
        transactionNote.setStyle("-fx-alignment: CENTER;");
        store.setPrefWidth(100);
        date.setPrefWidth(80);
        transactionAmount.setPrefWidth(100);
        transactionCategory.setPrefWidth(80);
        transactionNote.setPrefWidth(100);

        transactionTable.getColumns().addAll(store, date, transactionAmount, transactionCategory, transactionNote);
        
        ObservableList<PieChart.Data> chartData = FXCollections.observableArrayList();
        for (Map.Entry<String, BigDecimal> entry: transactionMap.entrySet()){
            if (entry.getValue().compareTo(BigDecimal.ZERO) > 0){
                chartData.add(new PieChart.Data(entry.getKey(), entry.getValue().doubleValue()));
            }
        }
        ObservableList<CategorySummary> categorySummaryData = FXCollections.observableArrayList();
        for (String categoryName: categoryList){
            BigDecimal categoryAmount = transactionMap.get(categoryName);
            long categoryTransactionCount = monthlyTransactions.stream()
                .filter(transaction -> transaction.getCategory().equals(categoryName))
                .count();
            BigDecimal categoryPercentage = BigDecimal.ZERO;
            if (monthlySpend.compareTo(BigDecimal.ZERO) > 0) {
                categoryPercentage = categoryAmount.divide(monthlySpend, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"));
            } 
            categorySummaryData.add(new CategorySummary(categoryName, categoryAmount, categoryPercentage.doubleValue(), categoryTransactionCount));
        }

        category.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getCategory())   
        );
        amount.setCellValueFactory(cellData -> 
            new ReadOnlyObjectWrapper<>(cellData.getValue().getAmount())
        );
        amount.setCellFactory(column -> new TableCell<CategorySummary, BigDecimal>(){
            @Override 
            protected void updateItem(BigDecimal item, boolean empty){
                super.updateItem(item, empty);

                if (empty){
                    setText(null);
                } else {
                    NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(Locale.US);
                    setText(currencyFormatter.format(item));
                }
                
            }
        });
        percentage.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getPercentage())
        );
        transactions.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getTransactionCount())
        );
        store.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getStore())
        );
        date.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getDate())
        );
        transactionAmount.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getAmount())
        );
        transactionAmount.setCellFactory(column -> new TableCell<Transaction, BigDecimal>(){
            @Override 
            protected void updateItem(BigDecimal item, boolean empty){
                super.updateItem(item, empty);

                if (empty){
                    setText(null);
                } else {
                    NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(Locale.US);
                    setText(currencyFormatter.format(item));
                }
            }
        });
        transactionCategory.setCellValueFactory(cellData -> 
            new ReadOnlyObjectWrapper<>(cellData.getValue().getCategory())
        );
        transactionNote.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getNotes())
        );

        transactionSummary.setData(chartData);
        transactionSummary.setLabelsVisible(true);
        dataTable.setItems(categorySummaryData);
        transactionTable.setItems(FXCollections.observableArrayList(monthlyTransactions));
        chartArea.getChildren().addAll(transactionSummary, dataTable, transactionTable);
        chartArea.setSpacing(10);
        header.getChildren().addAll(monthInfo, transactionCount);
        monthlyLayout.getChildren().addAll(header, chartArea);
        monthlyLayout.setSpacing(10);
        header.setSpacing(15);

        return monthlyLayout;
    }
    private VBox transactionInputView(){
        VBox inputLayout = new VBox();
        Label storeName = new Label("Store");
        TextField storeNameInput = new TextField();
        Label dateOfTransaction = new Label("Date");
        DatePicker transactionDatePicker = new DatePicker();
        Label transactionAmount = new Label("Transaction Amount");
        TextField transactionAmountInput = new TextField();

        inputLayout.getChildren().addAll(storeName, storeNameInput, dateOfTransaction, transactionDatePicker, transactionAmount, transactionAmountInput);
        return inputLayout;
    }
    private List<Category> filterListBasedOnParent(Category category){
        List<Category> childCategories = 
        categoriesList.stream()
            .filter(child -> child.getParentCategory() != null && child.getParentCategory().equals(category))
            .toList();

        return childCategories;
    }

    @Override 
    public void start(Stage window) {
        BorderPane layout = new BorderPane();
        layout.setPadding(new Insets(10));
        VBox tabViews = new VBox();
        tabViews.setSpacing(20);
        HBox firstRowOfMonths = new HBox();
        HBox additionalViews = new HBox();
        window.setTitle("Budget Tracker");

        Button januaryView = new Button("January");
        Button februaryView = new Button("February");
        Button marchView = new Button("March");
        Button aprilView = new Button("April");
        Button mayView = new Button("May");
        Button juneView = new Button("June");
        Button julyView = new Button("July");
        Button augustView = new Button("August");
        Button septemberView = new Button("September");
        Button octoberView = new Button("October");
        Button novemberView = new Button("November");
        Button decemberView = new Button("December");
        Button yearToDate = new Button("Year to Date");
        Button transactionInputs = new Button("Transaction Inputs");
        Button transactionCategoryOptions = new Button("Manage Categories");

        firstRowOfMonths.getChildren().addAll(januaryView, februaryView, marchView, aprilView, mayView, juneView, julyView, augustView, septemberView, octoberView, novemberView, decemberView);
        additionalViews.getChildren().addAll(yearToDate, transactionInputs);

        firstRowOfMonths.getChildren().stream()
            .map(node -> (Button) node)
            .forEach(button -> button.setPrefWidth(80));

        firstRowOfMonths.setSpacing(20);
        additionalViews.setSpacing(20);

        tabViews.getChildren().addAll(firstRowOfMonths, additionalViews);
        layout.setTop(tabViews);

        januaryView.setOnAction(event -> 
            layout.setCenter(createMonthlyView(Month.JANUARY))
        );
        februaryView.setOnAction(event ->
            layout.setCenter(createMonthlyView(Month.FEBRUARY))
        );
        transactionCategoryOptions.setOnAction(event ->
            layout.setCenter(transactionInputView())
        );
        transactionsList.add(new Transaction("Walmart", LocalDate.of(2026, 01, 23), new BigDecimal("450.00"),"Groceries"));
        transactionsList.add(new Transaction("Texas Roadhouse", LocalDate.of(2026, 01, 23), new BigDecimal("300.00"), "Dining"));
        transactionsList.add(new Transaction("NewRez", LocalDate.of(2026, 01, 05), new BigDecimal("1200.00"), "Mortgage"));

        Category car = new Category("Car", null);
        Category house = new Category("House", null);
        Category gas = new Category("Gas", car);
        Category maintenance = new Category("Maintenance", car);
        Category mortgage = new Category("Mortgage", house);
        categoriesList.addAll(car, house, gas, maintenance, mortgage);
        for (Category each: filterListBasedOnParent(car)){
            System.out.println(each.getCategoryName());
        }
        

        Scene scene = new Scene(layout);

        window.setWidth(1400);
        window.setHeight(800);
        window.setScene(scene);
        window.show();
    }

    public static void main(String[] args) throws Exception{
        launch(BudgetTracker.class);
    }
}
