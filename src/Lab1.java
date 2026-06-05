// В этой лабораторной я показываю, как работать с битовыми масками для выбора, фильтрации и объединения данных»

import java.util.*;

// Список категорий товаров
enum Category {
    FOOD,
    ELECTRONICS,
    CLOTHES
}

// Структура одного товара в магазине
class ProductModel {
    int id;
    String name;
    float price;
    Category category;
    int stock;

    public ProductModel(int id, String name, float price, Category category, int stock) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.category = category;
        this.stock = stock;
    }
}

// Выбор полей, каждое поле = 1 бит
class ProductMask {
    public static final int ID = 1;        // 00001
    public static final int NAME = 2;      // 00010
    public static final int PRICE = 4;     // 00100
    public static final int CATEGORY = 8;  // 01000
    public static final int STOCK = 16;    // 10000
}

// Операции с масками
class MaskUtils {

    public static int combine(int m1, int m2) { // объединяет маски (ИЛИ)
        return m1 | m2;
    }

    public static int intersect(int m1, int m2) { // находит общие биты (И)
        return m1 & m2;
    }

    public static int remove(int mask, int field) { // удаляет поле из маски
        return mask & ~field;
    }
}

// Вывод данных по маске, а именно нужных полей
class Printer {
    public static void print(ProductModel product, int mask) {

        if ((mask & ProductMask.ID) != 0)
            System.out.println("Id: " + product.id);

        if ((mask & ProductMask.NAME) != 0)
            System.out.println("Name: " + product.name);

        if ((mask & ProductMask.PRICE) != 0)
            System.out.println("Price: " + product.price);

        if ((mask & ProductMask.CATEGORY) != 0)
            System.out.println("Category: " + product.category);

        if ((mask & ProductMask.STOCK) != 0)
            System.out.println("Stock: " + product.stock);

        System.out.println("-----");
    }
}

// Хранилище товаров (база данных в памяти)
class ProductRepository {
    private List<ProductModel> products = new ArrayList<>();

    public void add(ProductModel product) {
        products.add(product);
    }

    public List<ProductModel> getAll() {
        return products;
    }

    public List<ProductModel> findByName(String name) {
        List<ProductModel> result = new ArrayList<>();

        for (ProductModel p : products) {
            if (p.name.equals(name)) {
                result.add(p);
            }
        }

        return result;
    }

    public List<ProductModel> mergeByMask(int mask) { // объединение одинаковых товаров по mask
        List<ProductModel> result = new ArrayList<>();

        for (ProductModel p : products) {
            boolean found = false;

            for (ProductModel r : result) {
                if (isEqualByMask(p, r, mask)) {
                    r.stock += p.stock;
                    found = true;
                    break;
                }
            }

            if (!found) {
                result.add(new ProductModel(p.id, p.name, p.price, p.category, p.stock));
            }
        }

        return result;
    }

    private boolean isEqualByMask(ProductModel a, ProductModel b, int mask) { // проверка одинаковые ли товары по mask

        if ((mask & ProductMask.ID) != 0 && a.id != b.id)
            return false;

        if ((mask & ProductMask.NAME) != 0 && !a.name.equals(b.name))
            return false;

        if ((mask & ProductMask.PRICE) != 0 && a.price != b.price)
            return false;

        if ((mask & ProductMask.CATEGORY) != 0 && a.category != b.category)
            return false;

        if ((mask & ProductMask.STOCK) != 0 && a.stock != b.stock)
            return false;

        return true;
    }
}

// MAIN
public class Lab1 {
    public static void main(String[] args) {

        ProductRepository repo = new ProductRepository();

        repo.add(new ProductModel(1, "Phone", 500, Category.ELECTRONICS, 10));
        repo.add(new ProductModel(2, "Bread", 2, Category.FOOD, 50));
        repo.add(new ProductModel(3, "Phone", 700, Category.ELECTRONICS, 5));

        System.out.println("=== FIND BY NAME ===");
        List<ProductModel> found = repo.findByName("Phone");

        int printMask = ProductMask.NAME | ProductMask.PRICE;

        for (ProductModel p : found) {
            Printer.print(p, printMask);
        }

        System.out.println("=== MERGE BY NAME + CATEGORY ===");
        int mergeMask = ProductMask.NAME | ProductMask.CATEGORY;

        List<ProductModel> merged = repo.mergeByMask(mergeMask);

        int outputMask = ProductMask.NAME | ProductMask.STOCK;

        for (ProductModel p : merged) {
            Printer.print(p, outputMask);
        }

        System.out.println("=== MASK UTILS ===");

        int m1 = ProductMask.NAME | ProductMask.PRICE;
        int m2 = ProductMask.PRICE | ProductMask.STOCK;

        System.out.println("=== BIT CALCULATION ===");

        System.out.println("m1 = NAME + PRICE = " + m1 + " -> " +
                String.format("%5s", Integer.toBinaryString(m1)).replace(' ', '0'));

        System.out.println("m2 = PRICE + STOCK = " + m2 + " -> " +
                String.format("%5s", Integer.toBinaryString(m2)).replace(' ', '0'));

        System.out.println("\n--- OPERATIONS ---");

        // COMBINE
        int combine = MaskUtils.combine(m1, m2);
        System.out.println("Combine (bitwise OR - объединение):");
        System.out.println("  m1:  " + Integer.toBinaryString(m1));
        System.out.println("  m2: " + Integer.toBinaryString(m2));
        System.out.println("  result:        " + Integer.toBinaryString(combine) + " = " + combine);

        // INTERSECT
        int intersect = MaskUtils.intersect(m1, m2);
        System.out.println("\nIntersect (bitwise AND - пересечение):");
        System.out.println("  m1:  " + Integer.toBinaryString(m1));
        System.out.println("  m2: " + Integer.toBinaryString(m2));
        System.out.println("  result:        " + Integer.toBinaryString(intersect) + " = " + intersect);

        // REMOVE PRICE
        int remove = MaskUtils.remove(m1, ProductMask.PRICE);
        System.out.println("\nRemove PRICE (bitwise NOT + AND - удаление бита):");
        System.out.println("  original:      " + Integer.toBinaryString(m1));
        System.out.println("  PRICE mask:    " + Integer.toBinaryString(ProductMask.PRICE));
        System.out.println("  result:        " + Integer.toBinaryString(remove) + " = " + remove);
    }
}