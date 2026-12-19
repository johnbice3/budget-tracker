    package budgettracker;

    public class Category {
        private static long nextId = 1L;
        private long id;
        private String name;
        private Category parent;

        public Category(String name, Category parent){
            this.name = name;
            this.parent = parent;
            this.id = nextId;
            nextId++;
        }
        public Long getCategoryId(){
            return this.id;
        }
        public String getCategoryName(){
            return this.name;
        }
        public Category getParentCategory(){
            return this.parent;
        }
        @Override 
        public String toString(){
            return this.name;
        }
        public void setCategoryName(String name){
            this.name = name;
        }
    }