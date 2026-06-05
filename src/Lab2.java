// В этой лабораторной я рализую гибкого pipeline (конвейера), где данные проходят через шаги обработки, которые можно добавлять, заменять, перемещать и оборачивать (Decorator), не меняя основную логику системы

import java.util.*;

class BaseContext {
    boolean isDone = false; // флаг остановки pipeline
}

class TextContext extends BaseContext {
    StringBuilder text = new StringBuilder(); // хранит строку
}

class NumberContext extends BaseContext {
    int value; // хранит число

    NumberContext(int value) {
        this.value = value; // стартовое значение
    }
}

// Шаг обработки
interface IPipelineStep<T extends BaseContext> {

    // Любой шаг умеет сам себя выполнять
    void execute(T context);

    // Любой шаг умеет сам себя описывать
    void describe(StringBuilder sb);
}

// Шаг 1. Шаг для текста
class AddTextStep implements IPipelineStep<TextContext> {

    // Singleton - это когда у класса есть только один объект
    private static final AddTextStep instance = new AddTextStep();

    // Доступ к этому объекту
    public static AddTextStep getInstance() {
        return instance;
    }

    private AddTextStep() {} // запрет на создание нового объекта

    // Выполнение процесса
    public void execute(TextContext context) {
        if (context.isDone) return;
        context.text.append("Hello ");
    }

    //  Описание этого процесса
    public void describe(StringBuilder sb) {
        sb.append("AddTextStep -> adds 'Hello'\n");
    }
}

// Шаг 2. Почти копия предыдущего шага
class AddWorldStep implements IPipelineStep<TextContext> {

    private static final AddWorldStep instance = new AddWorldStep();

    public static AddWorldStep getInstance() {
        return instance;
    }

    private AddWorldStep() {}

    public void execute(TextContext context) {
        if (context.isDone) return;
        context.text.append("World");
    }

    public void describe(StringBuilder sb) {
        sb.append("AddWorldStep -> adds 'World'\n");
    }
}

// Шаг 3. Шаг для чисел
class IncrementStep implements IPipelineStep<NumberContext> {

    public void execute(NumberContext context) {
        if (context.isDone) return;
        context.value += 10;
    }

    public void describe(StringBuilder sb) {
        sb.append("IncrementStep -> +10 value\n");
    }
}

// Обёртка (Decorator) - оборачивает любой шаг
class LoggingStep<T extends BaseContext> implements IPipelineStep<T> {

    private final IPipelineStep<T> step; // хранит настоящий шаг

    public LoggingStep(IPipelineStep<T> step) {
        this.step = step;
    }

    //  Добавляет лог до и после выполнения (шаг не меняется - просто добавляется поведение)
    public void execute(T context) {
        System.out.println("[BEFORE] " + step.getClass().getSimpleName());
        step.execute(context);
        System.out.println("[AFTER] " + step.getClass().getSimpleName());
    }

    // Описывает этот лог
    public void describe(StringBuilder sb) {
        sb.append("LoggingWrapper -> wraps ").append(step.getClass().getSimpleName()).append("\n");
        step.describe(sb);
    }
}

// Главный механизм - список шагов
class Pipeline<T extends BaseContext> {

    // Все шаги Pipeline
    private List<IPipelineStep<T>> steps = new ArrayList<>();

    //  Добавляет шаг
    public void add(IPipelineStep<T> step) {
        steps.add(step);
    }

    // Выполняет шаги по порядку
    public void execute(T context) {
        for (IPipelineStep<T> step : steps) {
            if (context.isDone) break;
            step.execute(context);
        }
    }

    // Выводит, какие шаги внутри
    public void describe(StringBuilder sb) {
        sb.append("PIPELINE STRUCTURE:\n");
        for (IPipelineStep<T> step : steps) {
            step.describe(sb);
        }
    }

    // Управление pipeline

    // 1. Заменить первый найденный шаг
    public void replaceFirst(Class<?> type, IPipelineStep<T> newStep) {
        for (int i = 0; i < steps.size(); i++) {
            if (steps.get(i).getClass() == type) {
                steps.set(i, newStep);
                return;
            }
        }
    }

    // 2. Обернуть шаги (например добавить логирование ко всем)
    public void wrapAll(Class<?> type,
                        java.util.function.Function<IPipelineStep<T>, IPipelineStep<T>> wrapper) {

        for (int i = 0; i < steps.size(); i++) {
            if (steps.get(i).getClass() == type) {
                steps.set(i, wrapper.apply(steps.get(i)));
            }
        }
    }

    // 3. Переместить шаг в начало
    public void move(Class<?> type, int index) {
        IPipelineStep<T> found = null;

        for (int i = 0; i < steps.size(); i++) {
            if (steps.get(i).getClass() == type) {
                found = steps.remove(i);
                break;
            }
        }

        if (found != null) {
            steps.add(index, found);
        }
    }

    // Возвращает список шагов Pipeline
    public List<IPipelineStep<T>> getSteps() {
        return steps;
    }
}

public class Lab2 {
    public static void main(String[] args) {

        // Создаём pipeline для текста
        Pipeline<TextContext> textPipeline = new Pipeline<>();

        // Добавляем шаги с логами
        textPipeline.add(new LoggingStep<>(AddTextStep.getInstance()));
        textPipeline.add(new LoggingStep<>(AddWorldStep.getInstance()));

        // Создаём данные (пустой текст)
        TextContext textContext = new TextContext();
        // Запускаем pipeline
        textPipeline.execute(textContext);

        System.out.println("\nRESULT TEXT: " + textContext.text);

        // Новый pipeline, но уже для чисел
        Pipeline<NumberContext> numberPipeline = new Pipeline<>();

        // Добавляем шаг: +10
        numberPipeline.add(new IncrementStep());

        NumberContext numberContext = new NumberContext(5);
        numberPipeline.execute(numberContext);

        System.out.println("RESULT NUMBER: " + numberContext.value);

        // Pipeline сам описывает свои шаги
        StringBuilder sb = new StringBuilder();
        textPipeline.describe(sb);

        System.out.println("\n=== INTROSPECTION ===");
        System.out.println(sb);

        // Изменение Pipeline
        textPipeline.move(AddWorldStep.class, 0);

        System.out.println("Pipeline moved successfully.");
    }
}