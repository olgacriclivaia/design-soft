// В этой лабораторной я показываю паттерн Builder и то, как один заказ можно собирать разными подходами.

import java.util.*;

// Интерфейсы задают правила
interface Builder<T> {
    T build(); // любой билдер должен уметь build()
}

interface Identifiable {
    int getId(); // любой объект должен иметь id
}

// Класс для ошибок
class ValidationResult {
    List<String> errors = new ArrayList<>();

    void add(String msg) { // собирает ошибки
        errors.add(msg);
    }

    boolean isValid() { // проверяет, если ли ошибки
        return errors.isEmpty();
    }

    void print() { // выводит список ошибок
        for (String e : errors) System.out.println(e);
    }
}

// Mutable модели - простые объекты, поля которых можно менять, связь через id, а не через объекты, как в БД
class Address implements Identifiable {
    int id;
    String city;
    String street;
    String zip;

    public int getId() { return id; }
}

class Product implements Identifiable {
    int id;
    String name;
    double price;

    public int getId() { return id; }
}

class User implements Identifiable {
    int id;
    String name;
    int addressId;

    public int getId() { return id; }
}

class Order implements Identifiable {
    int id;
    int userId;
    List<Integer> productIds = new ArrayList<>();

    public int getId() { return id; }
}

// Immutable модели - поля final нельзя менять, задаются только в конструкторе, безопасные данные
final class AddressImmutable {
    final int id;
    final String city;
    final String street;
    final String zip;

    AddressImmutable(int id, String c, String s, String z) {
        this.id = id; this.city = c; this.street = s; this.zip = z;
    }
}

final class UserImmutable {
    final int id;
    final String name;
    final AddressImmutable address;

    UserImmutable(int id, String name, AddressImmutable a) {
        this.id = id; this.name = name; this.address = a;
    }
}

final class ProductImmutable {
    final int id;
    final String name;
    final double price;

    ProductImmutable(int id, String n, double p) {
        this.id = id; this.name = n; this.price = p;
    }
}

final class OrderImmutable {
    final int id;
    final UserImmutable user;
    final List<ProductImmutable> products;
    final double total;

    OrderImmutable(int id, UserImmutable u, List<ProductImmutable> p, double t) {
        this.id = id; this.user = u; this.products = p; this.total = t;
    }
}

// Базовый класс для билдеров
abstract class AbstractBuilder {
    ValidationResult validation = new ValidationResult(); // даёт всем валидацию

    ValidationResult getValidation() {
        return validation;
    }
}

// «Строгий и правильный» Билдер, который проверяет есть ли user, есть ли product, если ошибка → не строит объект, нужен для безопасной сборки
class StrictOrderBuilder extends AbstractBuilder implements Builder<OrderImmutable> {

    // Собирает заказ по шагам с проверками
    Order order = new Order();
    Map<Integer, User> users; // Имитация базы данных, откуда берём пользователей, товары и адреса
    Map<Integer, Product> products;
    Map<Integer, Address> addresses;

    // Через конструктор передаёт в билдер все данные, чтобы он мог проверять существование user и product
    StrictOrderBuilder(Map<Integer, User> u, Map<Integer, Product> p, Map<Integer, Address> a) {
        this.users = u;
        this.products = p;
        this.addresses = a;
    }

    // Метод билдедра
    public StrictOrderBuilder id(int id) {
        order.id = id; // задаём ID заказа
        return this; // возвращаем билдер
    }

    public StrictOrderBuilder user(int userId) {
        if (!users.containsKey(userId)) validation.add("User not found"); // проверка, есть ли пользователь
        order.userId = userId;
        return this;
    }

    public StrictOrderBuilder addProduct(int productId) {
        if (!products.containsKey(productId)) validation.add("Product not found");
        order.productIds.add(productId);
        return this;
    }

    // Добавляет сразу 2 товара, то есть уже бизнес-логика
    public StrictOrderBuilder addBundle() {
        order.productIds.addAll(Arrays.asList(1, 2));
        return this;
    }

    public OrderImmutable build() {
        if (!validation.isValid()) throw new RuntimeException("Validation failed"); // Перед созданием объекта проверяем, есть ли ошибки. Если есть — выбрасываем исключение

        // Здесь по id получает реальные объекты и связывает их
        User u = users.get(order.userId);
        Address a = addresses.get(u.addressId);

        // Преобразует mutable модели в immutable, чтобы объект нельзя было изменить
        AddressImmutable ai = new AddressImmutable(a.id, a.city, a.street, a.zip);
        UserImmutable ui = new UserImmutable(u.id, u.name, ai);

        // Список, в котором будут храниться товары заказа в immutable виде
        List<ProductImmutable> list = new ArrayList<>();
        double total = 0;

        // Проходит по всем товарам, создаёт immutable версии и считаю общую сумму
        for (int pid : order.productIds) {
            Product p = products.get(pid);
            list.add(new ProductImmutable(p.id, p.name, p.price));
            total += p.price;
        }

        return new OrderImmutable(order.id, ui, list, total);
    }
}

// Билдер, который создаёт заказ без проверок, поэтому он проще, но менее безопасный
class LenientOrderBuilder extends AbstractBuilder implements Builder<OrderImmutable> {

    Order order = new Order();
    Map<Integer, User> users;
    Map<Integer, Product> products;
    Map<Integer, Address> addresses;

    LenientOrderBuilder(Map<Integer, User> u, Map<Integer, Product> p, Map<Integer, Address> a) {
        this.users = u;
        this.products = p;
        this.addresses = a;
    }

    public LenientOrderBuilder id(int id) {
        order.id = id;
        return this;
    }

    public LenientOrderBuilder user(int userId) {
        order.userId = userId;
        return this;
    }

    // Добавляет товар в список без проверки
    public LenientOrderBuilder addProduct(int productId) {
        order.productIds.add(productId);
        return this;
    }

    // Копирует список товаров из другого билдера
    public LenientOrderBuilder copyFrom(StrictOrderBuilder other) {
        this.order.productIds.addAll(other.order.productIds);
        return this;
    }

    public OrderImmutable build() {

        // По id получает реальные объекты
        User u = users.get(order.userId);
        Address a = addresses.get(u.addressId);

        // Преобразует в неизменяемые объекты
        AddressImmutable ai = new AddressImmutable(a.id, a.city, a.street, a.zip);
        UserImmutable ui = new UserImmutable(u.id, u.name, ai);

        List<ProductImmutable> list = new ArrayList<>();
        double total = 0;

        // double total = products.stream().mapToDouble(p -> p.price).sum(); - декларативный метод

        // имеративный метод
        for (int pid : order.productIds) {
            Product p = products.get(pid);
            list.add(new ProductImmutable(p.id, p.name, p.price));
            total += p.price;
        }

        return new OrderImmutable(order.id, ui, list, total);
    }
}

// Билдер работает сразу с immutable объектами, без промежуточных моделей
class ImmutableOrderBuilder {

    // Здесь уже используются готовые объекты, а не id
    List<ProductImmutable> products = new ArrayList<>();
    UserImmutable user;
    int id;

    // Добавляет заранее заданный набор товаров
    public ImmutableOrderBuilder starterPack() {
        products.add(new ProductImmutable(1, "Mouse", 10));
        products.add(new ProductImmutable(2, "Keyboard", 20));
        return this;
    }

    // Устанавливают данные и возвращают объект для цепочки
    public ImmutableOrderBuilder id(int id) {
        this.id = id;
        return this;
    }

    public ImmutableOrderBuilder user(UserImmutable u) {
        this.user = u;
        return this;
    }

    public OrderImmutable build() {
        double total = products.stream().mapToDouble(p -> p.price).sum(); // Считает сумму через stream и создаёт заказ
        return new OrderImmutable(id, user, products, total);
    }
}

// Класс преобразует заказ в SQL-запросы
class SqlOrderBuilder {

    public String buildInsert(OrderImmutable o) {

        // Используется для эффективного построения строки
        StringBuilder sb = new StringBuilder();

        // Создаётся запрос для таблицы orders
        sb.append("INSERT INTO orders VALUES (")
                .append(o.id).append(", ")
                .append(o.user.id).append(", ")
                .append(o.total).append(");\n");

        // Для каждого товара создаётся отдельный INSERT
        for (ProductImmutable p : o.products) {
            sb.append("INSERT INTO order_products VALUES (")
                    .append(o.id).append(", ")
                    .append(p.id).append(");\n");
        }

        return sb.toString();
    }
}

public class Lab3 {
    public static void main(String[] args) {

        // Создаём mock базу - тестовые данные вместо реальной базы
        Map<Integer, User> users = new HashMap<>();
        Map<Integer, Product> products = new HashMap<>();
        Map<Integer, Address> addresses = new HashMap<>();

        // Создаём пользователя, адрес и товары
        Address a = new Address(); a.id = 1; a.city = "Chisinau";
        User u = new User(); u.id = 1; u.name = "Olga"; u.addressId = 1;

        Product p1 = new Product(); p1.id = 1; p1.name = "Mouse"; p1.price = 10;
        Product p2 = new Product(); p2.id = 2; p2.name = "Keyboard"; p2.price = 20;

        addresses.put(1, a);
        users.put(1, u);
        products.put(1, p1);
        products.put(2, p2);

        // Создаём заказ с проверками
        StrictOrderBuilder b1 = new StrictOrderBuilder(users, products, addresses);
        OrderImmutable order1 = b1.id(100).user(1).addProduct(1).addProduct(2).build();

        // Создаём заказ без проверок и копируем товары
        LenientOrderBuilder b2 = new LenientOrderBuilder(users, products, addresses);
        OrderImmutable order2 = b2.id(200).user(1).addProduct(1).copyFrom(b1).build();

        // Создаём заказ сразу из immutable объектов
        ImmutableOrderBuilder b3 = new ImmutableOrderBuilder();
        OrderImmutable order3 = b3.id(300)
                .user(new UserImmutable(1, "Olga",
                        new AddressImmutable(1, "Chisinau", "Stefan", "2001")))
                .starterPack()
                .build();

        // Выводим SQL-запрос в консоль
        SqlOrderBuilder sql = new SqlOrderBuilder();
        System.out.println(sql.buildInsert(order1));
    }
}