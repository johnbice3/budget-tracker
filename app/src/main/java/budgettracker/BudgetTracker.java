
package budgettracker;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.Month;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.stream.Collectors;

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
import javafx.scene.control.Tooltip;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ListCell;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class BudgetTracker extends Application {
    private ObservableList<Transaction> transactionsList = FXCollections.observableArrayList();
    private ObservableList<Category> categoriesList = FXCollections.observableArrayList();

    private VBox createMonthlyView(Month month, BorderPane layout){

        List<Transaction> monthlyTransactions = transactionsList.stream()
            .filter(transaction -> transaction.getDate().getMonth() == month)
            .toList();
        int monthlyTransactionCount = monthlyTransactions.size();
        BigDecimal monthlySpend = monthlyTransactions.stream()
            .map(transaction -> transaction.getAmount())
            .reduce(BigDecimal.ZERO, (currentAmount, transaction) -> currentAmount.add(transaction));

        Map<Category, BigDecimal> transactionMap = new HashMap<>(); 
        for (Category category: filterCategoriesForTransactions()){
            transactionMap.put(category, BigDecimal.ZERO);
        }
        for (Transaction transaction: monthlyTransactions){
            BigDecimal currentTotal = transactionMap.get(transaction.getCategory());
            BigDecimal updatedTotal = currentTotal.add(transaction.getAmount());
            transactionMap.replace(transaction.getCategory(), updatedTotal);
        }
        Map<Category, BigDecimal> parentCategoryMap = new HashMap<>();
        for (Category each: categoriesList){
            if (each.getParentCategory() == null){
                parentCategoryMap.put(each, BigDecimal.ZERO);
            }
        }
        for (Transaction each: monthlyTransactions){
            Category destinationCategory;

            if (each.getCategory().getParentCategory() == null){
                destinationCategory = each.getCategory();
            } else {
                destinationCategory = each.getCategory().getParentCategory();
            }
            BigDecimal currentTotal = parentCategoryMap.get(destinationCategory);
            BigDecimal updatedTotal = currentTotal.add(each.getAmount());
            parentCategoryMap.replace(destinationCategory, updatedTotal);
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
        transactionTable.setEditable(true);
        transactionTable.setPrefWidth(450);
        transactionTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        TableColumn<Transaction, String> store = new TableColumn<>("Store");
        TableColumn<Transaction, LocalDate> date = new TableColumn<>("Date");
        TableColumn<Transaction, BigDecimal> transactionAmount = new TableColumn<>("Amount");
        TableColumn<Transaction, Category> transactionCategory = new TableColumn<>("Category");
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
        transactionCategory.setEditable(true);
        
        transactionTable.getColumns().addAll(store, date, transactionAmount, transactionCategory, transactionNote);
        
        ObservableList<PieChart.Data> chartData = FXCollections.observableArrayList();
        for (Map.Entry<Category, BigDecimal> entry: parentCategoryMap.entrySet()){
            if (entry.getValue().compareTo(BigDecimal.ZERO) > 0){
                String entryPercentage = String.format("%.2f%%", entry.getValue().divide(monthlySpend, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")).doubleValue());
                String formattedAmount = currencyFormatter.format(entry.getValue());
                String entryCategory = entry.getKey().getCategoryName();
                String label = entryCategory + " - " + formattedAmount + " (" + entryPercentage + ")";
                chartData.add(new PieChart.Data(label, entry.getValue().doubleValue()));
            }
        }
        ObservableList<CategorySummary> categorySummaryData = FXCollections.observableArrayList();
        for (Category eachCategory: filterCategoriesForTransactions()){
            BigDecimal categoryAmount = transactionMap.get(eachCategory);
            long categoryTransactionCount = monthlyTransactions.stream()
                .filter(transaction -> transaction.getCategory().equals(eachCategory))
                .count();
            BigDecimal categoryPercentage = BigDecimal.ZERO;
            if (monthlySpend.compareTo(BigDecimal.ZERO) > 0) {
                categoryPercentage = categoryAmount.divide(monthlySpend, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"));
            } 
            categorySummaryData.add(new CategorySummary(eachCategory.getCategoryName(), categoryAmount, categoryPercentage.doubleValue(), categoryTransactionCount));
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
        transactionCategory.setCellFactory(column -> 
            new CategoryEditingCell(FXCollections.observableArrayList(buildTransactionCategoryOptions()))
        );

        transactionCategory.setOnEditCommit(event -> {
            event.getRowValue().setCategory(event.getNewValue());
            layout.setCenter(createMonthlyView(month, layout));
        });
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
        Label transactionCategory = new Label("Category");
        ComboBox<Category> transactionDropDown = new ComboBox<>();
        Label transactionNote = new Label("Notes");
        TextField transactionNotes = new TextField();
        Button submitButton = new Button("Submit");
        Label errorLabel = new Label("");
        
        transactionDropDown.getItems().addAll(buildTransactionCategoryOptions());
        transactionDropDown.setCellFactory(param -> new ListCell<Category>() {

            @Override
            protected void updateItem(Category item, boolean empty){
                super.updateItem(item, empty);

                if (empty || item == null){
                    setText(null);
                    setDisable(false);
                } else {
                    if (item.getParentCategory() != null){
                        setText("    " + item.getCategoryName());
                        setStyle("-fx-font-weight:normal;");
                    } else {
                        setText(item.getCategoryName());
                        setStyle("-fx-font-weight: bold;");
                    }
                    if (!filterListBasedOnParent(item).isEmpty()){
                        setDisable(true);
                    } else {
                        setDisable(false);
                    }
                }
            }
        });
        transactionDropDown.setButtonCell(new ListCell<Category>(){
            @Override
            protected void updateItem(Category item, boolean empty){
                super.updateItem(item, empty);
                if (empty || item == null){
                    setText(null);
                } else {
                    setText(item.getCategoryName());
                }
                
            }
        });

        inputLayout.getChildren().addAll(
            storeName, 
            storeNameInput, 
            dateOfTransaction, 
            transactionDatePicker, 
            transactionAmount, 
            transactionAmountInput, 
            transactionCategory, 
            transactionDropDown, 
            transactionNote, 
            transactionNotes, 
            submitButton,
            errorLabel
        );

        submitButton.setOnAction(event -> {
                boolean validTransaction = true;
                if (storeNameInput.getText().isBlank()){
                    errorLabel.setText("Please enter a store name for this transaction.");
                    validTransaction = false;
                }
                else if (transactionDatePicker.getValue() == null){
                    errorLabel.setText("Please select a date for this transaction.");
                    validTransaction = false;
                }
                else if (transactionAmountInput.getText().isBlank()){
                    errorLabel.setText("Please enter an amount for this transaction.");
                    validTransaction = false;
                }
                else if (transactionDropDown.getValue() == null){
                    errorLabel.setText("Please enter select a category for this transaction.");
                    validTransaction = false;
                }
                else {
                    try {
                        BigDecimal transactionBigDecimal = new BigDecimal(transactionAmountInput.getText());
                        if (transactionBigDecimal.compareTo(BigDecimal.ZERO) <= 0){
                            errorLabel.setText("Transaction amount must be greater than zero.");
                            validTransaction = false;
                        }
                    } 
                    catch (NumberFormatException e) {
                        errorLabel.setText("That isn't a valid number.");
                    }
                }
                if (validTransaction){
                    errorLabel.setText("");
                    Transaction transaction = 
                    new Transaction(
                        storeNameInput.getText(),
                        transactionDatePicker.getValue(), 
                        new BigDecimal(transactionAmountInput.getText()),
                        transactionDropDown.getValue(),
                        transactionNotes.getText()
                    );
                    transactionsList.add(transaction);
                    storeNameInput.clear();
                    transactionDatePicker.setValue(null);
                    transactionAmountInput.clear();
                    transactionDropDown.setValue(null);
                    transactionNotes.clear();
                }
            }
        );

        return inputLayout;
    }
    private List<Category> filterListBasedOnParent(Category category){
        List<Category> childCategories = 
        categoriesList.stream()
            .filter(child -> child.getParentCategory() != null && child.getParentCategory().equals(category))
            .collect(Collectors.toList());

        return childCategories;
    }
    private List<Category> filterCategoriesForTransactions(){
        List<Category> categoriesForTransactions = new ArrayList<>();

        for (Category each: categoriesList){
            if (each.getParentCategory() == null && filterListBasedOnParent(each).isEmpty()){
                categoriesForTransactions.add(each);
            }
            if (each.getParentCategory() != null){
                categoriesForTransactions.add(each);
            }
        }
        
        return categoriesForTransactions;
    }
    private VBox manageCategoriesView(BorderPane layout){
        VBox categoryManager = new VBox();
        HBox newCategoryItems = new HBox();
        HBox optionalParentsItems = new HBox();
        Label newCategoryLabel = new Label("Input new category name: ");
        TextField newCategoryInput = new TextField();
        Label optionalParentLabel = new Label("Optional Parent Category: ");
        ComboBox<Category> optionalParentCombo = new ComboBox<>();
        optionalParentCombo.getItems().addAll(filterCategoriesForParentSelection());
        optionalParentCombo.setPromptText("Optional Parent Category");
        Button submitNewCategoryButton = new Button("Submit");
        Button clearParentDropDown = new Button("Clear Parent Selection");
        ComboBox<Category> categoriesForModification = new ComboBox<>();
        categoriesForModification.getItems().addAll(buildTransactionCategoryOptions());
        Label renameCategory = new Label("Category to rename: ");
        HBox renamingItems = new HBox();
        TextField newNameForRenaming = new TextField();
        Button confirmRenameButton = new Button("Confirm Rename");
        renamingItems.getChildren().addAll(renameCategory, categoriesForModification, newNameForRenaming, confirmRenameButton);

        newCategoryItems.getChildren().addAll(newCategoryLabel, newCategoryInput);
        newCategoryItems.setSpacing(10);
        optionalParentsItems.getChildren().addAll(optionalParentLabel, optionalParentCombo, clearParentDropDown);
        optionalParentsItems.setSpacing(10);
        categoryManager.getChildren().addAll(newCategoryItems, optionalParentsItems, submitNewCategoryButton, renamingItems);
        categoryManager.setSpacing(10);
        categoryManager.setPadding(new Insets(20));

        for (Category each:buildTransactionCategoryOptions()){
            HBox fullCategoryBox = new HBox();
            Label categories = new Label(each.getCategoryName());
            Button deleteCategoryButton = new Button("x");
            Label deleteErrorNotice = new Label("");
            deleteCategoryButton.setTooltip(new Tooltip("Delete category"));
            deleteCategoryButton.setOnAction(event -> {
                if (categoryHasTransactions(each) || !filterListBasedOnParent(each).isEmpty()){
                    if (categoryHasTransactions(each)){
                        deleteErrorNotice.setText("Must reassign transactions before you can delete this category.");
                    } else if (!filterListBasedOnParent(each).isEmpty()){
                        deleteErrorNotice.setText("Must delete child categories before you can delete this category.");
                    }
                } else {
                    categoriesList.remove(each);
                    layout.setCenter(manageCategoriesView(layout));
                }
            });
            fullCategoryBox.getChildren().addAll(categories, deleteCategoryButton, deleteErrorNotice);
            fullCategoryBox.setSpacing(10);
            categoryManager.getChildren().add(fullCategoryBox);
            if (each.getParentCategory() != null){
                categories.setText("    " + each.getCategoryName());
            } else {
                categories.setStyle("-fx-font-weight: bold;");
            }
        }
        Label categoryInputError = new Label();
        optionalParentsItems.getChildren().add(categoryInputError);
        Label renamingInputError = new Label();
        renamingItems.getChildren().add(renamingInputError);

        clearParentDropDown.setOnAction(event -> optionalParentCombo.setValue(null));
        submitNewCategoryButton.setOnAction(event -> {
            categoryInputError.setText("");
            if (newCategoryInput.getText().isBlank()) {
                categoryInputError.setText("Category name cannot be blank.");
            } 
            else if (optionalParentCombo.getValue() != null && categoryHasTransactions(optionalParentCombo.getValue())){
                categoryInputError.setText("Transactions must be reassigned before this category can be made a parent category.");
            }
            else {
                if (optionalParentCombo.getValue() == null){
                    Category newStandAloneCategory = new Category(newCategoryInput.getText(), null);
                    categoriesList.add(newStandAloneCategory);
                } else {
                    Category newChildCategory = new Category(newCategoryInput.getText(), optionalParentCombo.getValue());
                    categoriesList.add(newChildCategory);

                }
                newCategoryInput.clear();
                optionalParentCombo.setValue(null);
                layout.setCenter(manageCategoriesView(layout));
            }
        });
        confirmRenameButton.setOnAction(event -> {
            renamingInputError.setText("");
            if (!(newNameForRenaming.getText().isBlank()) && categoriesForModification.getValue() != null){
                categoriesForModification.getValue().setCategoryName(newNameForRenaming.getText().trim());
                newNameForRenaming.clear();
                categoriesForModification.setValue(null);
                layout.setCenter(manageCategoriesView(layout));
            } else {
                if (categoriesForModification.getValue() == null){
                    renamingInputError.setText("You must select a category to rename.");
                } else if (newNameForRenaming.getText().isBlank()) {
                    renamingInputError.setText("You must provide a valid name for renaming.");
                }
            }
            
        });
        return categoryManager;
    }
    private List<Category> buildTransactionCategoryOptions(){
        List<Category> parentCategoryList = new ArrayList<>();
        for (Category each: categoriesList){
            if (each.getParentCategory() == null){
                parentCategoryList.add(each);
            }
        }
        parentCategoryList.sort(Comparator.comparing(Category::getCategoryName));

        List<Category> finalDropDownList = new ArrayList<>();
        for (Category category: parentCategoryList){
            finalDropDownList.add(category);
            List<Category> listOfChildren = filterListBasedOnParent(category);
            listOfChildren.sort(Comparator.comparing(Category::getCategoryName));
            for (Category childCategory: listOfChildren){
                finalDropDownList.add(childCategory);
            }
        }

        return finalDropDownList;
    }
    private List<Category> filterCategoriesForParentSelection(){
        List<Category> listOfParentCategories = new ArrayList<>();

        for (Category each: categoriesList){
            if (each.getParentCategory() == null){
                listOfParentCategories.add(each);
            }
        }
        return listOfParentCategories;
    }
    private boolean categoryHasTransactions(Category category){
        return transactionsList.stream()
            .anyMatch(transaction -> transaction.getCategory().equals(category));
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
        additionalViews.getChildren().addAll(yearToDate, transactionInputs, transactionCategoryOptions);

        firstRowOfMonths.getChildren().stream()
            .map(node -> (Button) node)
            .forEach(button -> button.setPrefWidth(80));

        firstRowOfMonths.setSpacing(20);
        additionalViews.setSpacing(20);

        tabViews.getChildren().addAll(firstRowOfMonths, additionalViews);
        layout.setTop(tabViews);

        januaryView.setOnAction(event -> 
            layout.setCenter(createMonthlyView(Month.JANUARY, layout))
        );
        februaryView.setOnAction(event ->
            layout.setCenter(createMonthlyView(Month.FEBRUARY, layout))
        );
        transactionInputs.setOnAction(event ->
            layout.setCenter(transactionInputView())
        );
        transactionCategoryOptions.setOnAction(event ->
            layout.setCenter(manageCategoriesView(layout))
        );

        Category car = new Category("Car", null);
        Category house = new Category("House", null);
        Category gas = new Category("Gas", car);
        Category maintenance = new Category("Maintenance", car);
        Category mortgage = new Category("Mortgage", house);
        Category utilities = new Category("Utilities", null);
        categoriesList.addAll(car, house, gas, maintenance, mortgage, utilities);

        transactionsList.add(new Transaction("Shell", LocalDate.of(2026, 1, 10), new BigDecimal(150), gas));
        transactionsList.add(new Transaction("Auto Shop", LocalDate.of(2026, 1, 12), new BigDecimal(200), maintenance));
        transactionsList.add(new Transaction("Mortgage Company", LocalDate.of(2026, 1, 5), new BigDecimal(1200), mortgage));
        transactionsList.add(new Transaction("National Grid", LocalDate.of(2026, 1, 5), new BigDecimal(180), utilities));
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