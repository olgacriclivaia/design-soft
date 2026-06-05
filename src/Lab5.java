import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

// Интерфейс чтения данных
interface SourceReader {

    // Метод чтения
    List<String> read() throws Exception;
}

// Чтение из файла
class FileSourceReader implements SourceReader {

    // Путь к файлу
    private final String path;

    public FileSourceReader(String path) {
        this.path = path;
    }

    // Читаем все строки файла
    @Override
    public List<String> read() throws IOException {

        return Files.readAllLines(Paths.get(path));
    }
}

// Чтение через интернет
class HttpSourceReader implements SourceReader {

    // URL адрес
    private final String url;

    public HttpSourceReader(String url) {
        this.url = url;
    }

    // GET запрос
    @Override
    public List<String> read() throws Exception {

        // HTTP клиент
        HttpClient client = HttpClient.newHttpClient();

        // HTTP запрос
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        // Получаем ответ
        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        // Делим текст по строкам
        return Arrays.asList(response.body().split("\\R"));
    }
}

// Интерфейс записи
interface SourceWriter {

    // Метод записи
    void write(List<String> data) throws Exception;
}

// Запись JSON
class JsonFileWriter implements SourceWriter {

    // Путь файла
    private final String path;

    public JsonFileWriter(String path) {
        this.path = path;
    }

    // Запись JSON
    @Override
    public void write(List<String> data) throws IOException {

        // Строим JSON строку
        StringBuilder json = new StringBuilder("[\n");

        for (int i = 0; i < data.size(); i++) {

            json.append("  \"")
                    .append(data.get(i))
                    .append("\"");

            // Запятая кроме последнего элемента
            if (i < data.size() - 1) {
                json.append(",");
            }

            json.append("\n");
        }

        json.append("]");

        // Запись в файл
        Files.writeString(Paths.get(path), json.toString());
    }
}

// Запись CSV
class CsvFileWriter implements SourceWriter {

    // Путь файла
    private final String path;

    public CsvFileWriter(String path) {
        this.path = path;
    }

    // Запись CSV
    @Override
    public void write(List<String> data) throws IOException {

        Files.writeString(
                Paths.get(path),
                String.join(",", data)
        );
    }
}

// Интерфейс шага pipeline
interface Step {

    // Метод обработки
    List<String> execute(List<String> data);
}

// Шаг сортировки
class SortStep implements Step {

    @Override
    public List<String> execute(List<String> data) {

        // Копируем список
        List<String> copy = new ArrayList<>(data);

        // Сортируем
        copy.sort(String::compareTo);

        return copy;
    }
}

// Шаг reverse
class ReverseStep implements Step {

    @Override
    public List<String> execute(List<String> data) {

        // Копируем список
        List<String> copy = new ArrayList<>(data);

        // Переворачиваем
        Collections.reverse(copy);

        return copy;
    }
}

// Pipeline
class PipelineService {

    // Reader
    private final SourceReader reader;

    // Steps
    private final List<Step> steps;

    // Writer
    private final SourceWriter writer;

    public PipelineService(
            SourceReader reader,
            List<Step> steps,
            SourceWriter writer
    ) {
        this.reader = reader;
        this.steps = steps;
        this.writer = writer;
    }

    // Запуск pipeline
    public void run() throws Exception {

        // Читаем данные
        List<String> data = reader.read();

        // Выполняем steps
        for (Step step : steps) {

            data = step.execute(data);
        }

        // Записываем результат
        writer.write(data);
    }
}

// Главный класс
public class Lab5 {

    public static void main(String[] args) {

        try {

            // =====================================================
            // TEST 1
            // =====================================================

            System.out.println("\nTEST 1");

            // input1.txt:
            // banana
            // apple
            // orange

            PipelineService test1 = new PipelineService(

                    new FileSourceReader("input1.txt"),

                    List.of(
                            new SortStep()
                    ),

                    new JsonFileWriter("output1.json")
            );

            test1.run();

            System.out.println("output1.json создан");

            // =====================================================
            // TEST 2
            // =====================================================

            System.out.println("\nTEST 2");

            // input2.txt:
            // dog
            // cat
            // bird

            PipelineService test2 = new PipelineService(

                    new FileSourceReader("input2.txt"),

                    List.of(
                            new SortStep()
                    ),

                    new CsvFileWriter("output2.csv")
            );

            test2.run();

            System.out.println("output2.csv создан");

            // =====================================================
            // TEST 3
            // =====================================================

            System.out.println("\nTEST 3");

            // input3.txt:
            // 1
            // 2
            // 3
            // 4

            PipelineService test3 = new PipelineService(

                    new FileSourceReader("input3.txt"),

                    List.of(
                            new ReverseStep()
                    ),

                    new CsvFileWriter("output3.csv")
            );

            test3.run();

            System.out.println("output3.csv создан");

            // =====================================================
            // TEST 4
            // =====================================================

            System.out.println("\nTEST 4");

            // input4.txt:
            // c
            // a
            // b

            PipelineService test4 = new PipelineService(

                    new FileSourceReader("input4.txt"),

                    List.of(
                            new SortStep(),
                            new ReverseStep()
                    ),

                    new CsvFileWriter("output4.csv")
            );

            test4.run();

            System.out.println("output4.csv создан");

            // =====================================================
            // TEST 5
            // =====================================================

            System.out.println("\nTEST 5");

            // empty.txt:
            // пустой файл

            PipelineService test5 = new PipelineService(

                    new FileSourceReader("empty.txt"),

                    List.of(
                            new SortStep()
                    ),

                    new JsonFileWriter("empty_output.json")
            );

            test5.run();

            System.out.println("empty_output.json создан");

            // =====================================================
            // TEST 6
            // =====================================================

            System.out.println("\nTEST 6");

            // Проверка ошибки

            try {

                PipelineService test6 = new PipelineService(

                        new FileSourceReader("missing.txt"),

                        List.of(
                                new SortStep()
                        ),

                        new JsonFileWriter("error.json")
                );

                test6.run();

            } catch (Exception e) {

                System.out.println("Ошибка:");
                System.out.println(e.getMessage());
            }

            // =====================================================
            // TEST 7
            // =====================================================

            System.out.println("\nTEST 7");

            // HTTP тест

            try {

                PipelineService test7 = new PipelineService(

                        new HttpSourceReader("https://example.com"),

                        List.of(),

                        new CsvFileWriter("http_output.csv")
                );

                test7.run();

                System.out.println("http_output.csv создан");

            } catch (Exception e) {

                System.out.println("HTTP ошибка:");
                System.out.println(e.getMessage());
            }

            System.out.println("\nВСЕ ТЕСТЫ ЗАВЕРШЕНЫ");

        } catch (Exception e) {

            e.printStackTrace();
        }
    }
}