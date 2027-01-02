
package budgettracker;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import javafx.application.Application;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class BudgetTracker extends Application {
    private ObservableList<Transaction> transactionsList = FXCollections.observableArrayList();
    private ObservableList<Category> categoriesList = FXCollections.observableArrayList();
    private BudgetDataManager budgetDataManager = new BudgetDataManager();
    private int selectedMonthlyYear = LocalDate.now().getYear();

    private VBox createMonthlyView(Month month, BorderPane layout){

        List<Transaction> monthlyTransactions = transactionsList.stream()
            .filter(transaction -> transaction.getDate().getMonth() == month && transaction.getDate().getYear() == selectedMonthlyYear)
            .toList();
        int monthlyTransactionCount = monthlyTransactions.size();
        BigDecimal monthlySpend = monthlyTransactions.stream()
            .map(transaction -> transaction.getAmount())
            .reduce(BigDecimal.ZERO, (currentAmount, transaction) -> currentAmount.add(transaction));

        Map<Category, BigDecimal> transactionMap = helperToMapTransactions(monthlyTransactions);
        Map<Category, BigDecimal> parentCategoryMap = helperToMapParents(monthlyTransactions);

        VBox monthlyLayout = new VBox();
        HBox header = new HBox();
        NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(Locale.US);
        String stringMonthlySpend = currencyFormatter.format(monthlySpend);
        Label monthInfo = new Label(month.getDisplayName(TextStyle.FULL, Locale.US) + " - Total Spend: " + stringMonthlySpend);
        Label transactionCount = new Label("Transactions: " + monthlyTransactionCount);

        ComboBox<Integer> yearsForMonthly = new ComboBox<>();
        List<Integer> availableYears = yearsWithinTransactionRecords(transactionsList);
        if (!availableYears.contains(LocalDate.now().getYear())){
            availableYears.add(LocalDate.now().getYear());
           
        }
        availableYears.sort(Integer::compareTo);
        yearsForMonthly.getItems().addAll(availableYears);
        yearsForMonthly.setValue(selectedMonthlyYear);
        yearsForMonthly.getSelectionModel().selectedItemProperty().addListener(
            (observable, oldYear, newYear) -> {
                if (newYear != null){
                    selectedMonthlyYear = newYear;
                    layout.setCenter(createMonthlyView(month, layout));
                }
            }
        );

        VBox chartArea = new VBox();
        HBox tableArea = new HBox();
        PieChart transactionSummary = new PieChart();
        TableView<CategorySummary> dataTable = new TableView<>();
        dataTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        dataTable.setPrefWidth(500);
        TableColumn<CategorySummary, String> category = new TableColumn<>("Category");
        TableColumn<CategorySummary, String> parentCategoryColumn = new TableColumn<>("Parent Category");
        TableColumn<CategorySummary, BigDecimal> amount = new TableColumn<>("Amount");
        TableColumn<CategorySummary, Double> percentage = new TableColumn<>("Percentage");
        TableColumn<CategorySummary, Long> transactions = new TableColumn<>("Transactions");

        category.setStyle("-fx-alignment: CENTER;");
        parentCategoryColumn.setStyle("-fx-alignment: CENTER;");
        amount.setStyle("-fx-alignment: CENTER;");
        percentage.setStyle("-fx-alignment: CENTER;");
        transactions.setStyle("-fx-alignment: CENTER;");
        category.setPrefWidth(110);
        parentCategoryColumn.setPrefWidth(100);
        amount.setPrefWidth(90);
        percentage.setPrefWidth(90);
        transactions.setPrefWidth(110);
        monthInfo.setPadding(new Insets(10));
        transactionCount.setPadding(new Insets(10));

        dataTable.getColumns().addAll(category, parentCategoryColumn, amount, percentage, transactions);

        TableView<Transaction> transactionTable = new TableView<>();
        transactionTable.setEditable(true);
        transactionTable.setPrefWidth(550);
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
        store.setPrefWidth(140);
        date.setPrefWidth(80);
        transactionAmount.setPrefWidth(100);
        transactionCategory.setPrefWidth(90);
        transactionNote.setPrefWidth(140);
        transactionCategory.setEditable(true);
        
        transactionTable.getColumns().addAll(store, date, transactionAmount, transactionCategory, transactionNote);
        
        ObservableList<PieChart.Data> chartData = FXCollections.observableArrayList();
        Map<PieChart.Data, Category> drillDownCategoryMap = new HashMap<>(); ///Maps chart slices to their corresponding parent categories for drill-down
        for (Map.Entry<Category, BigDecimal> entry: parentCategoryMap.entrySet()){
            if (entry.getValue().compareTo(BigDecimal.ZERO) > 0){
                String entryPercentage = String.format("%.2f%%", entry.getValue().divide(monthlySpend, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")).doubleValue());
                String formattedAmount = currencyFormatter.format(entry.getValue());
                String entryCategory = entry.getKey().getCategoryName();
                String label = entryCategory + " - " + formattedAmount + " (" + entryPercentage + ")";
                PieChart.Data data = new PieChart.Data(label, entry.getValue().doubleValue());
                chartData.add(data);
                drillDownCategoryMap.put(data, entry.getKey());
            }
        }
        ObservableList<CategorySummary> categorySummaryData = FXCollections.observableArrayList();
        List<Category> monthlyCategoriesFromTransactions = monthlyTransactions.stream()
            .map(transaction -> transaction.getCategory())
            .distinct()
            .toList();
        for (Category eachCategory: monthlyCategoriesFromTransactions){
            BigDecimal categoryAmount = transactionMap.get(eachCategory);
            long categoryTransactionCount = monthlyTransactions.stream()
                .filter(transaction -> transaction.getCategory().equals(eachCategory))
                .count();
            BigDecimal categoryPercentage = BigDecimal.ZERO;
            if (monthlySpend.compareTo(BigDecimal.ZERO) > 0) {
                categoryPercentage = categoryAmount.divide(monthlySpend, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"));
            } 
            String parentCategoryName = "";
            if (eachCategory.getParentCategory() == null){
                parentCategoryName = " - ";
            } else {
                parentCategoryName = eachCategory.getParentCategory().getCategoryName();
            }
            categorySummaryData.add(new CategorySummary(eachCategory.getCategoryName(), parentCategoryName, categoryAmount, categoryPercentage.doubleValue(), categoryTransactionCount));
        }

        category.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getCategory())   
        );
        parentCategoryColumn.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getParentCategory())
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
        percentage.setCellFactory(column -> new TableCell<CategorySummary, Double>(){
            @Override
            protected void updateItem(Double item, boolean empty){
                super.updateItem(item, empty);
                if (empty){
                    setText(null);
                } 
                else {
                    setText(String.format("%.2f", item) + "%");
                }
            }
        });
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

        Button revertChartButton = new Button("Back to Overview");
        revertChartButton.setVisible(false);
        revertChartButton.setOnAction(event -> {
            transactionSummary.setData(chartData);
            revertChartButton.setVisible(false);
        });

        for (PieChart.Data data: chartData){
            data.nodeProperty().addListener((observable, oldNode, newNode) -> {
                if (newNode != null){
                    newNode.setOnMouseClicked(event -> {
                        Category selectedParent = drillDownCategoryMap.get(data);
                        List<Category> drillDownChildren = filterListBasedOnParent(selectedParent);
                        if (!drillDownChildren.isEmpty()){
                            ObservableList<PieChart.Data> childChartData = FXCollections.observableArrayList();
                            BigDecimal parentCategoryAmount = parentCategoryMap.get(selectedParent);
                            for (Category childCategory: drillDownChildren){
                                BigDecimal childAmount = transactionMap.get(childCategory);
                                if (childAmount.compareTo(BigDecimal.ZERO) > 0){
                                    String childPercentage = String.format("%.2f%%", childAmount.divide(parentCategoryAmount, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")).doubleValue());
                                    String formattedChildAmount = currencyFormatter.format(childAmount);
                                    String childCategoryName = childCategory.getCategoryName();
                                    String label = childCategoryName + " - " + formattedChildAmount + " (" + childPercentage + ")";
                                    PieChart.Data childChartDataItem = new PieChart.Data(label, childAmount.doubleValue());
                                    childChartData.add(childChartDataItem);
                                }
                            }
                            transactionSummary.setData(childChartData);
                            revertChartButton.setVisible(true);
                        }
                    });
                }
            });
        }
        
        transactionSummary.setData(chartData);
        transactionSummary.setLabelsVisible(true);
        dataTable.setItems(categorySummaryData);
        transactionTable.setItems(FXCollections.observableArrayList(monthlyTransactions));
        tableArea.getChildren().addAll(dataTable, transactionTable);
        tableArea.setSpacing(10);
        tableArea.setAlignment(Pos.CENTER);
        chartArea.getChildren().addAll(transactionSummary, tableArea);
        chartArea.setSpacing(40);
        chartArea.setAlignment(Pos.CENTER);
        transactionSummary.setLegendVisible(false);

        header.getChildren().addAll(monthInfo, transactionCount, yearsForMonthly);
        monthlyLayout.getChildren().addAll(header, revertChartButton, chartArea);
        monthlyLayout.setSpacing(10);
        header.setSpacing(5);
        monthlyLayout.setStyle(
            "-fx-border-color: gray; " +
            "-fx-border-width: 2; " +
            "-fx-border-radius: 5; " +
            "-fx-padding: 10;"
        );
        return monthlyLayout;
    }
    private Map<Category, BigDecimal> helperToMapTransactions(List<Transaction> transactionsList){
        Map<Category, BigDecimal> transactionMap = new HashMap<>(); 
        for (Category category: filterCategoriesForTransactions()){
            transactionMap.put(category, BigDecimal.ZERO);
        }
        for (Transaction transaction: transactionsList){
            BigDecimal currentTotal = transactionMap.get(transaction.getCategory());
            BigDecimal updatedTotal = currentTotal.add(transaction.getAmount());
            transactionMap.replace(transaction.getCategory(), updatedTotal);
        }
        return transactionMap;
    }
    private Map<Category, BigDecimal> helperToMapParents(List<Transaction> transactionsList){
        Map<Category, BigDecimal> parentCategoryMap = new HashMap<>();
        for (Category each: categoriesList){
            if (each.getParentCategory() == null){
                parentCategoryMap.put(each, BigDecimal.ZERO);
            }
        }
        for (Transaction each: transactionsList){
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
        return parentCategoryMap;
    }
    private HBox transactionInputView(){
        HBox fullTransactionView = new HBox();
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
        storeNameInput.setMaxWidth(200);
        transactionDatePicker.setMaxWidth(200);
        transactionAmountInput.setMaxWidth(200);
        transactionDropDown.setMaxWidth(200);
        transactionNotes.setMaxWidth(200);
        inputLayout.setPadding(new Insets(20));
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
        inputLayout.setMargin(submitButton, new Insets(10, 0, 0, 0));
        inputLayout.setStyle(
            "-fx-border-color: gray; " +
            "-fx-border-width: 2; " +
            "-fx-border-radius: 5; " +
            "-fx-padding: 10;"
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
                        validTransaction = false;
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
                    saveBudgetData();
                    storeNameInput.clear();
                    transactionDatePicker.setValue(null);
                    transactionAmountInput.clear();
                    transactionDropDown.setValue(null);
                    transactionNotes.clear();
                }
            }
        );
        TableView<Transaction> transactionTable = new TableView<>();
        transactionTable.setEditable(true);
        transactionTable.setPrefWidth(750);
        transactionTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        TableColumn<Transaction, String> store = new TableColumn<>("Store");
        TableColumn<Transaction, LocalDate> date = new TableColumn<>("Date");
        TableColumn<Transaction, BigDecimal> tableTransactionAmount = new TableColumn<>("Amount");
        TableColumn<Transaction, Category> tableTransactionCategory = new TableColumn<>("Category");
        TableColumn<Transaction, String> tableTransactionNote = new TableColumn<>("Notes");

        store.setStyle("-fx-alignment: CENTER;");
        date.setStyle("-fx-alignment: CENTER;");
        tableTransactionAmount.setStyle("-fx-alignment: CENTER;");
        tableTransactionCategory.setStyle("-fx-alignment: CENTER;");
        tableTransactionNote.setStyle("-fx-alignment: CENTER;");
        store.setPrefWidth(200);
        date.setPrefWidth(100);
        tableTransactionAmount.setPrefWidth(100);
        tableTransactionCategory.setPrefWidth(150);
        tableTransactionNote.setPrefWidth(200);
        tableTransactionCategory.setEditable(true);
        
        transactionTable.getColumns().addAll(store, date, tableTransactionAmount, tableTransactionCategory, tableTransactionNote);

        store.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getStore())
        );
        date.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getDate())
        );
        tableTransactionAmount.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getAmount())
        );
        tableTransactionAmount.setCellFactory(column -> new TableCell<Transaction, BigDecimal>(){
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
        tableTransactionCategory.setCellValueFactory(cellData -> 
            new ReadOnlyObjectWrapper<>(cellData.getValue().getCategory())
        );
        tableTransactionCategory.setCellFactory(column -> 
            new CategoryEditingCell(FXCollections.observableArrayList(buildTransactionCategoryOptions()))
        );
        tableTransactionCategory.setOnEditCommit(event -> {
            event.getRowValue().setCategory(event.getNewValue());
            saveBudgetData();
        });
        tableTransactionNote.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getNotes())
        );
        transactionTable.setItems(transactionsList);
        HBox deleteButtonItems = new HBox();
        Button deleteTransactionButton = new Button("Delete Transaction");
        Label deleteTransactionError = new Label("");
        deleteTransactionError.setVisible(false);
        deleteTransactionError.setManaged(false);
        deleteButtonItems.getChildren().addAll(deleteTransactionButton, deleteTransactionError);
        deleteButtonItems.setSpacing(20);

        deleteTransactionButton.setOnAction(event -> {
            Transaction tableTransactionItem = transactionTable.getSelectionModel().getSelectedItem();
            if (tableTransactionItem == null){
                deleteTransactionError.setVisible(true);
                deleteTransactionError.setManaged(true);
                deleteTransactionError.setText("Cannot delete - no transaction selected");
            } else {
                deleteTransactionError.setVisible(false);
                deleteTransactionError.setManaged(false);
                deleteTransactionError.setText("");
                Alert alert = new Alert(AlertType.CONFIRMATION);
                alert.setTitle("Delete transaction");
                alert.setHeaderText("Confirm Transaction Deletion");
                alert.setContentText("Are you sure you want to delete the transaction from " + 
                    tableTransactionItem.getStore() + 
                    " on " + 
                    tableTransactionItem.getDate()  +
                    " for the amount of $" +
                    tableTransactionItem.getAmount() +
                    "?"
                );
                Optional<ButtonType> alertButton = alert.showAndWait();
                if (alertButton.isPresent() && alertButton.get() == ButtonType.OK){
                    transactionsList.remove(tableTransactionItem);
                    saveBudgetData();
                }
            }
        });

        VBox transactionTableBox = new VBox();
        transactionTableBox.getChildren().addAll(transactionTable, deleteButtonItems);
        transactionTableBox.setSpacing(10);
        fullTransactionView.getChildren().addAll(inputLayout, transactionTableBox);
        fullTransactionView.setSpacing(225);

        return fullTransactionView;
    }
    private List<Category> filterListBasedOnParent(Category category){
        List<Category> childCategories = 
        categoriesList.stream()
            .filter(child -> child.getParentCategory() != null && child.getParentCategory().equals(category))
            .sorted(Comparator.comparing(
                Category::getCategoryName,
                String.CASE_INSENSITIVE_ORDER
            ))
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
        VBox createNewCategory = new VBox();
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
        VBox renamingItems = new VBox();
        HBox categoryInfoToRename = new HBox();
        HBox newCategoryInfoForRename = new HBox();
        categoryInfoToRename.getChildren().addAll(renameCategory, categoriesForModification);
        categoryInfoToRename.setSpacing(10);
        Label newCategoryName = new Label("New name for category: ");
        TextField newNameForRenaming = new TextField();
        Button confirmRenameButton = new Button("Confirm Rename");
        newCategoryInfoForRename.getChildren().addAll(newCategoryName, newNameForRenaming);
        newCategoryInfoForRename.setSpacing(10);
        renamingItems.getChildren().addAll(categoryInfoToRename, newCategoryInfoForRename, confirmRenameButton);
        renamingItems.setSpacing(10);

        newCategoryItems.getChildren().addAll(newCategoryLabel, newCategoryInput);
        newCategoryItems.setSpacing(10);
        optionalParentsItems.getChildren().addAll(optionalParentLabel, optionalParentCombo, clearParentDropDown);
        optionalParentsItems.setSpacing(10);
        optionalParentsItems.setPadding(new Insets(10, 0, 10, 0));
        createNewCategory.getChildren().addAll(newCategoryItems, optionalParentsItems, submitNewCategoryButton);
        categoryManager.getChildren().addAll(createNewCategory, renamingItems);
        createNewCategory.setStyle(
            "-fx-border-color: gray; " +
            "-fx-border-width: 2; " +
            "-fx-border-radius: 5; " +
            "-fx-padding: 10;"
        );
        renamingItems.setStyle(
            "-fx-border-color: gray; " +
            "-fx-border-width: 2; " +
            "-fx-border-radius: 5; " +
            "-fx-padding: 10;"
        );
        categoryManager.setSpacing(10);
        categoryManager.setPadding(new Insets(10));
        Label currentCategories = new Label("Current Categories");
        currentCategories.setStyle(
            "-fx-font-size: 18px;" +
            "-fx-font-weight: bold;"
        );
        VBox currentCategoriesBox = new VBox();
        VBox currentCategoriesInnerBox = new VBox();
        ScrollPane categoryScrollPane = new ScrollPane();
        categoryScrollPane.setContent(currentCategoriesInnerBox);
        categoryScrollPane.setFitToWidth(true);
        categoryScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        categoryScrollPane.setMaxHeight(300);
        categoryScrollPane.setStyle(
            "-fx-background-color: transparent; " +
            "-fx-background: transparents; " +
            "-fx-border-color: transparent; "
        );

        currentCategoriesBox.getChildren().addAll(
            currentCategories,
            categoryScrollPane
        );
        categoryManager.getChildren().add(currentCategoriesBox);
        currentCategoriesBox.setStyle(
            "-fx-border-color: gray; " +
            "-fx-border-width: 2; " +
            "-fx-border-radius: 5; " +
            "-fx-padding: 10;"
        );
        for (Category each:buildTransactionCategoryOptions()){
            HBox fullCategoryBox = new HBox();
            fullCategoryBox.setAlignment(Pos.CENTER_LEFT);
            Label categories = new Label(each.getCategoryName());
            Button deleteCategoryButton = new Button("x");
            Label deleteErrorNotice = new Label("");
            deleteCategoryButton.setTooltip(new Tooltip("Delete category"));
            deleteCategoryButton.setStyle(
                "-fx-background-color: transparent; " +
                "-fx-border-color: transparent; " +
                "-fx-text-fill: red; " +
                "-fx-font-weight: bold; "
            );
            deleteCategoryButton.setOnAction(event -> {
                if (categoryHasTransactions(each) || !filterListBasedOnParent(each).isEmpty()){
                    if (categoryHasTransactions(each)){
                        deleteErrorNotice.setText("Must reassign transactions before you can delete this category.");
                    } else if (!filterListBasedOnParent(each).isEmpty()){
                        deleteErrorNotice.setText("Must delete child categories before you can delete this category.");
                    }
                } else {
                    categoriesList.remove(each);
                    saveBudgetData();
                    layout.setCenter(manageCategoriesView(layout));
                }
            });
            fullCategoryBox.getChildren().addAll(categories, deleteCategoryButton, deleteErrorNotice);
            fullCategoryBox.setSpacing(10);
            currentCategoriesInnerBox.getChildren().add(fullCategoryBox);
            if (each.getParentCategory() != null){
                categories.setText("    " + each.getCategoryName());
            } else {
                categories.setStyle("-fx-font-weight: bold;");
            }
        }
        
        Label categoryInputError = new Label();
        optionalParentsItems.getChildren().add(categoryInputError);
        Label renamingInputError = new Label();
        HBox renameSubmitAndError = new HBox();
        renameSubmitAndError.getChildren().addAll(confirmRenameButton, renamingInputError);
        renamingItems.getChildren().add(renameSubmitAndError);
        renameSubmitAndError.setSpacing(10);

        clearParentDropDown.setOnAction(event -> optionalParentCombo.setValue(null));
        submitNewCategoryButton.setOnAction(event -> {
            categoryInputError.setText("");
            if (newCategoryInput.getText().isBlank()) {
                categoryInputError.setText("Category name cannot be blank.");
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
                saveBudgetData();
                optionalParentCombo.setValue(null);
                layout.setCenter(manageCategoriesView(layout));
            }
        });
        confirmRenameButton.setOnAction(event -> {
            renamingInputError.setText("");
            if (!(newNameForRenaming.getText().isBlank()) && categoriesForModification.getValue() != null){
                categoriesForModification.getValue().setCategoryName(newNameForRenaming.getText().trim());
                saveBudgetData();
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
        listOfParentCategories.sort(
            Comparator.comparing(Category::getCategoryName, String.CASE_INSENSITIVE_ORDER)
        );
        return listOfParentCategories;
    }
    private boolean categoryHasTransactions(Category category){
        return transactionsList.stream()
            .anyMatch(transaction -> transaction.getCategory().equals(category));
    }
    private VBox createYearToDateView(BorderPane layout){
        VBox yearToDateLayout = new VBox();
        ComboBox<Integer> yearsForYearToDate = new ComboBox<>();
        List<Integer> availableYears = yearsWithinTransactionRecords(transactionsList);
        yearsForYearToDate.getItems().addAll(availableYears);

        yearToDateLayout.getChildren().addAll(yearsForYearToDate);
        List<Transaction> yearlyTransactions = new ArrayList<>();
        Label yearlyTransactionCountLabel = new Label("Transactions: ");
        HBox yearToDateHeader = new HBox();
        Label yearInfo = new Label("Select a year");
        yearToDateHeader.setSpacing(15);
        yearToDateHeader.setPadding(new Insets(10,0,0,0));

        VBox chartArea = new VBox();
        HBox tableArea = new HBox();
        PieChart transactionSummary = new PieChart();
        TableView<CategorySummary> dataTable = new TableView<>();
        TableView<Transaction> transactionTable = new TableView<>();
        Button revertChartButton = new Button("Back to Overview");
        revertChartButton.setVisible(false);

        dataTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        dataTable.setPrefWidth(500);
        TableColumn<CategorySummary, String> category = new TableColumn<>("Category");
        TableColumn<CategorySummary, String> parentCategoryColumn = new TableColumn<>("Parent Category");
        TableColumn<CategorySummary, BigDecimal> amount = new TableColumn<>("Amount");
        TableColumn<CategorySummary, Double> percentage = new TableColumn<>("Percentage");
        TableColumn<CategorySummary, Long> transactions = new TableColumn<>("Transactions");

        category.setStyle("-fx-alignment: CENTER;");
        parentCategoryColumn.setStyle("-fx-alignment: CENTER;");
        amount.setStyle("-fx-alignment: CENTER;");
        percentage.setStyle("-fx-alignment: CENTER;");
        transactions.setStyle("-fx-alignment: CENTER;");
        category.setPrefWidth(110);
        parentCategoryColumn.setPrefWidth(100);
        amount.setPrefWidth(90);
        percentage.setPrefWidth(90);
        transactions.setPrefWidth(110);

        dataTable.getColumns().addAll(category, parentCategoryColumn, amount, percentage, transactions);

        transactionTable.setEditable(true);
        transactionTable.setPrefWidth(550);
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
        store.setPrefWidth(140);
        date.setPrefWidth(80);
        transactionAmount.setPrefWidth(100);
        transactionCategory.setPrefWidth(90);
        transactionNote.setPrefWidth(140);
        transactionCategory.setEditable(true);
        
        transactionTable.getColumns().addAll(store, date, transactionAmount, transactionCategory, transactionNote);
        
        yearsForYearToDate.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            yearlyTransactions.clear();
            if (newValue != null) {
                yearlyTransactions.addAll(transactionsList.stream()
                    .filter(transaction -> transaction.getDate().getYear() == newValue)
                    .toList());
                BigDecimal yearlySpend = yearlyTransactions.stream()
                    .map(transaction -> transaction.getAmount())
                    .reduce(BigDecimal.ZERO, (currentAmount, amountFromTransaction) -> currentAmount.add(amountFromTransaction));
                int yearlyTransactionCount = yearlyTransactions.size();
                yearlyTransactionCountLabel.setText("Transactions: " + yearlyTransactionCount);
                yearInfo.setText(newValue.toString() + " - Total Spend: " + NumberFormat.getCurrencyInstance(Locale.US).format(yearlySpend));
                Map<Category, BigDecimal> transactionMap = helperToMapTransactions(yearlyTransactions);
                Map<Category, BigDecimal> parentCategoryMap = helperToMapParents(yearlyTransactions);
                NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(Locale.US);
                ObservableList<PieChart.Data> chartData = FXCollections.observableArrayList();
                Map<PieChart.Data, Category> drillDownCategoryMap = new HashMap<>();

                for (Map.Entry<Category, BigDecimal> entry: parentCategoryMap.entrySet()){
                    if (entry.getValue().compareTo(BigDecimal.ZERO) > 0){
                        String entryPercentage = String.format("%.2f%%", entry.getValue().divide(yearlySpend, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")).doubleValue());
                        String formattedAmount = currencyFormatter.format(entry.getValue());
                        String entryCategory = entry.getKey().getCategoryName();
                        String label = entryCategory + " - " + formattedAmount + " (" + entryPercentage + ")";
                        PieChart.Data pieChartDataItem = new PieChart.Data(label, entry.getValue().doubleValue());
                        chartData.add(pieChartDataItem);
                        drillDownCategoryMap.put(pieChartDataItem, entry.getKey());
                    }
                }

                revertChartButton.setOnAction(event -> {
                    transactionSummary.setData(chartData);
                    revertChartButton.setVisible(false);
                });

                for (PieChart.Data data: chartData){
                    data.nodeProperty().addListener((annualObservable, oldNode, newNode) -> {
                        if (newNode != null){
                            newNode.setOnMouseClicked(event -> {
                                Category selectedParent = drillDownCategoryMap.get(data);
                                List<Category> drillDownChildren = filterListBasedOnParent(selectedParent);
                                if (!drillDownChildren.isEmpty()){
                                    ObservableList<PieChart.Data> childChartData = FXCollections.observableArrayList();
                                    BigDecimal parentCategoryAmount = parentCategoryMap.get(selectedParent);
                                    for (Category childCategory: drillDownChildren){
                                        BigDecimal childAmount = transactionMap.get(childCategory);
                                        if (childAmount.compareTo(BigDecimal.ZERO) > 0){
                                            String childPercentage = String.format("%.2f%%", childAmount.divide(parentCategoryAmount, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")).doubleValue());
                                            String formattedChildAmount = currencyFormatter.format(childAmount);
                                            String childCategoryName = childCategory.getCategoryName();
                                            String label = childCategoryName + " - " + formattedChildAmount + " (" + childPercentage + ")";
                                            PieChart.Data childChartDataItem = new PieChart.Data(label, childAmount.doubleValue());
                                            childChartData.add(childChartDataItem);
                                        }
                                    }
                                    transactionSummary.setData(childChartData);
                                    revertChartButton.setVisible(true);
                                }
                            });
                        }
                    });
                }

                ObservableList<CategorySummary> categorySummaryData = FXCollections.observableArrayList();
                List<Category> categoriesForYTDTable = yearlyTransactions.stream()
                    .map(transaction -> transaction.getCategory())
                    .distinct()
                    .toList();

                for (Category eachCategory: categoriesForYTDTable){
                    BigDecimal categoryAmount = transactionMap.get(eachCategory);
                    long categoryTransactionCount = yearlyTransactions.stream()
                        .filter(transaction -> transaction.getCategory().equals(eachCategory))
                        .count();
                    BigDecimal categoryPercentage = BigDecimal.ZERO;
                    if (yearlySpend.compareTo(BigDecimal.ZERO) > 0) {
                        categoryPercentage = categoryAmount.divide(yearlySpend, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"));
                    } 
                    String parentCategoryName = " - ";
                    if(eachCategory.getParentCategory() != null){
                        parentCategoryName = eachCategory.getParentCategory().getCategoryName();
                    }
                    categorySummaryData.add(new CategorySummary(eachCategory.getCategoryName(), parentCategoryName, categoryAmount, categoryPercentage.doubleValue(), categoryTransactionCount));
                }

            revertChartButton.setVisible(false);
            transactionSummary.setData(chartData);
            dataTable.setItems(categorySummaryData);
            transactionSummary.setLabelsVisible(true);
            transactionTable.setItems(FXCollections.observableArrayList(yearlyTransactions));
            }
        });
        category.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getCategory())   
        );
        parentCategoryColumn.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getParentCategory())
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
        percentage.setCellFactory(column -> new TableCell<CategorySummary, Double>(){
            @Override
            protected void updateItem(Double item, boolean empty){
                super.updateItem(item, empty);
                if (empty){
                    setText(null);
                } 
                else {
                    setText(String.format("%.2f", item) + "%");
                }
            }
        });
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
            layout.setCenter(createYearToDateView(layout));
        });
        transactionNote.setCellValueFactory(cellData ->
            new ReadOnlyObjectWrapper<>(cellData.getValue().getNotes())
        );

        tableArea.getChildren().addAll(dataTable, transactionTable);
        tableArea.setSpacing(10);
        tableArea.setAlignment(Pos.CENTER);
        chartArea.getChildren().addAll(transactionSummary, tableArea);
        chartArea.setSpacing(40);
        chartArea.setAlignment(Pos.CENTER);
        transactionSummary.setLegendVisible(false);
        if (!availableYears.isEmpty()){
            yearsForYearToDate.getSelectionModel().select(0);
        }
        yearToDateHeader.getChildren().addAll(yearInfo, yearlyTransactionCountLabel, revertChartButton);
        yearToDateLayout.getChildren().addAll(yearToDateHeader, chartArea);

        yearToDateLayout.setStyle(
            "-fx-border-color: gray; " +
            "-fx-border-width: 2; " +
            "-fx-border-radius: 5; " +
            "-fx-padding: 10;"
        );

        return yearToDateLayout;
    }
    private List<Integer> yearsWithinTransactionRecords(List<Transaction> transactionsList){
        List<Integer> yearlyTransactions = transactionsList.stream()
            .map(transaction -> transaction.getDate().getYear())
            .distinct()
            .sorted(Comparator.reverseOrder())
            .collect(Collectors.toList());

        return yearlyTransactions;
    }
    private void saveBudgetData(){
        BudgetData budgetData = new BudgetData(categoriesList, transactionsList);
        budgetDataManager.saveData(budgetData);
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
        tabViews.setPadding(new Insets(0, 0, 10, 0));
        tabViews.setStyle(
            "-fx-border-color: gray; " +
            "-fx-border-width: 2; " +
            "-fx-border-radius: 5; " +
            "-fx-padding: 10;"
        );
        layout.setTop(tabViews);

        januaryView.setOnAction(event -> 
            layout.setCenter(createMonthlyView(Month.JANUARY, layout))
        );
        februaryView.setOnAction(event ->
            layout.setCenter(createMonthlyView(Month.FEBRUARY, layout))
        );
        marchView.setOnAction(event -> 
            layout.setCenter(createMonthlyView(Month.MARCH, layout))
        );
        aprilView.setOnAction(event ->
            layout.setCenter(createMonthlyView(Month.APRIL, layout))
        );
        mayView.setOnAction(event -> 
            layout.setCenter(createMonthlyView(Month.MAY, layout))
        );
        juneView.setOnAction(event ->
            layout.setCenter(createMonthlyView(Month.JUNE, layout))
        );
        julyView.setOnAction(event ->
            layout.setCenter(createMonthlyView(Month.JULY, layout))
        );
        augustView.setOnAction(event ->
            layout.setCenter(createMonthlyView(Month.AUGUST, layout))
        );
        septemberView.setOnAction(event ->
            layout.setCenter(createMonthlyView(Month.SEPTEMBER, layout))
        );
        octoberView.setOnAction(event ->
            layout.setCenter(createMonthlyView(Month.OCTOBER, layout))
        );
        novemberView.setOnAction(event ->
            layout.setCenter(createMonthlyView(Month.NOVEMBER, layout))
        );
        decemberView.setOnAction(event ->
            layout.setCenter(createMonthlyView(Month.DECEMBER, layout))
        );
        yearToDate.setOnAction(event -> 
            layout.setCenter(createYearToDateView(layout))
        );
        transactionInputs.setOnAction(event ->
            layout.setCenter(transactionInputView())
        );
        transactionCategoryOptions.setOnAction(event ->
            layout.setCenter(manageCategoriesView(layout))
        );

        BudgetDataManager.LoadedBudgetData budgetData = budgetDataManager.loadBudgetData();
        categoriesList.addAll(budgetData.categories());
        transactionsList.addAll(budgetData.transactions());

        Scene scene = new Scene(layout);

        window.setOnCloseRequest(event -> {
            saveBudgetData();
        });

        window.setWidth(1400);
        window.setHeight(800);
        window.setScene(scene);
        window.show();
    }

    public static void main(String[] args) throws Exception{
        launch(BudgetTracker.class);
    }
}