package budgettracker;

import javafx.collections.ObservableList;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableCell;
import javafx.scene.control.ListCell;

public class CategoryEditingCell extends TableCell<Transaction, Category>{
    private ComboBox<Category> categoryComboBox;
    private ObservableList<Category> categories;
    private boolean isInitializing = false;
    
    public CategoryEditingCell(ObservableList<Category> categories){
        this.categories = categories;
    }

    @Override
    public void startEdit(){
        super.startEdit();
        if (categoryComboBox == null){
            categoryComboBox = new ComboBox<>(categories);
            categoryComboBox.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
                if (!isInitializing) {
                    commitEdit(newValue);
                }
            });
            categoryComboBox.setCellFactory(listView -> new ListCell<Category>() {
                @Override
                protected void updateItem(Category category, boolean empty){
                    super.updateItem(category, empty);

                    if (empty || category == null){
                        setText(null);
                        setStyle("");
                        setDisable(false);
                    } 
                    else {
                        setText(category.getCategoryName());

                        if (category.getParentCategory() != null){
                            setText("    " + category.getCategoryName());
                            setStyle("");
                            setDisable(false);
                        } 
                        else {
                            setStyle("-fx-font-weight: bold;");
                            boolean hasChildren = categories.stream()
                                .anyMatch(eachCategory -> eachCategory.getParentCategory() == category);
                            this.setDisable(hasChildren);
                        }
                    }
                }
            });
        }
        
        isInitializing = true;
        categoryComboBox.setValue(this.getItem());
        isInitializing = false;
        this.setGraphic(categoryComboBox);
        this.setText("");

    }
    @Override
    public void cancelEdit(){
        super.cancelEdit();
        this.setGraphic(null);
        if (this.getItem() == null){
            this.setText("");
        } else {
            this.setText(this.getItem().getCategoryName());
        }   
    }
    @Override
    public void updateItem(Category category, boolean empty){
        super.updateItem(category, empty);

        if (empty || category == null){
            this.setGraphic(null);
            this.setText("");
        }
        else if (!this.isEditing()){
            this.setGraphic(null);
            this.setText(category.getCategoryName());
        } 
    }
}
