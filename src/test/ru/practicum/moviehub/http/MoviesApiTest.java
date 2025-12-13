package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import org.junit.jupiter.api.*;
import ru.practicum.moviehub.api.ErrorResponse;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MoviesApiTest {

    private static final String BASE = "http://localhost:8080";
    private static MoviesServer server;
    private static HttpClient client;
    private static Gson gson;

    @BeforeAll
    static void beforeAll() {
        gson = new Gson();

        server = new MoviesServer(new MoviesStore());
        server.start();

        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2L))
                .build();
    }

    @BeforeEach
    void cleanUp() {
        server.getMoviesStore().clear();
    }

    @AfterAll
    static void afterAll() {
        if (server != null) {
            server.stop();
        }
    }

    @Test
    void unknownMethod_returnsError() throws Exception {
        String jsonMovie = "{\"title\": \"Мстители\", \"year\": 2012}";

        HttpRequest request1 = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(jsonMovie))
                .build();

        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        HttpResponse<String> response1 = client.send(request1, responseBodyHandler);

        assertEquals(405, response1.statusCode(), "PUT /movies должен вернуть 405");

        HttpRequest request2 = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .HEAD()
                .build();

        HttpResponse<String> response2 = client.send(request2, responseBodyHandler);

        assertEquals(405, response2.statusCode(), "HEAD должен вернуть 405");
    }

    @Test
    void getMovies_whenEmpty_returnsEmptyArray() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .GET()
                .build();

        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);
        HttpResponse<String> response = client.send(request, responseBodyHandler);

        assertEquals(200, response.statusCode(), "GET /movies должен вернуть 200");

        String contentTypeHeaderValue =
                response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String movies = response.body();

        List<Movie> movieList = gson.fromJson(movies, new ListOfMoviesTypeToken().getType());
        assertTrue(movieList.isEmpty(),
                "Ожидается пустой JSON-массив");
    }

    @Test
    void getMovies_withMovie_returnsOneMovie() throws Exception {
        String jsonMovie = "{\"title\": \"Мстители: Эра Альтрона\", \"year\": 2015}";

        HttpRequest request1 = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonMovie))
                .build();

        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        client.send(request1, responseBodyHandler);

        HttpRequest request2 = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request2, responseBodyHandler);

        assertEquals(200, response.statusCode(), "GET /movies должен вернуть 200");

        String contentTypeHeaderValue =
                response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String movies = response.body();

        List<Movie> movieList = gson.fromJson(movies, new ListOfMoviesTypeToken().getType());
        assertEquals(1, movieList.size(), "Ожидается JSON-массив с одним элементом");

        Movie addedMovie = movieList.getFirst();
        assertEquals("Мстители: Эра Альтрона", addedMovie.getTitle());
        assertEquals(2015, addedMovie.getYear());
    }

    @Test
    void postMovie_returnsMovieWithId() throws Exception {
        String jsonMovie = "{\"title\": \"Мстители\", \"year\": 2012}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonMovie))
                .build();

        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        HttpResponse<String> response = client.send(request, responseBodyHandler);

        assertEquals(201, response.statusCode(), "POST /movies должен вернуть 201");

        String contentTypeHeaderValue =
                response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String body = response.body();

        Movie movie = gson.fromJson(body, Movie.class);
        assertEquals("Мстители", movie.getTitle(), "Должно вернуться название Мстители");
        assertEquals(2012, movie.getYear(), "Должен вернуться год 2012");
    }

    @Test
    void postMovie_whenIncorrectContentType_returnsError() throws Exception {
        String jsonMovie = "{\"title\": \"Мстители\", \"year\": 2012}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/xml")
                .POST(HttpRequest.BodyPublishers.ofString(jsonMovie))
                .build();

        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        HttpResponse<String> response = client.send(request, responseBodyHandler);

        assertEquals(415, response.statusCode(), "POST /movies должен вернуть 415");
    }

    @Test
    void postMovie_whenWithoutTitle_returnsError() throws Exception {
        String jsonMovie = "{\"year\": 2012}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonMovie))
                .build();

        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        HttpResponse<String> response = client.send(request, responseBodyHandler);

        assertEquals(422, response.statusCode(), "POST /movies должен вернуть 422");

        String contentTypeHeaderValue =
                response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String body = response.body();

        ErrorResponse error = gson.fromJson(body, ErrorResponse.class);
        assertEquals("Ошибка валидации", error.getError(), "Должна вернуться ошибка валидации");
        assertEquals("название не должно быть пустым", error.getDetails().getFirst());
    }

    @Test
    void postMovie_whenWithIncorrectTitle_returnsError() throws Exception {
        String jsonMovie = "{\"title\": \"Мстители" + "и".repeat(100) + "\", \"year\": 2012}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonMovie))
                .build();

        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        HttpResponse<String> response = client.send(request, responseBodyHandler);

        assertEquals(422, response.statusCode(), "POST /movies должен вернуть 422");

        String contentTypeHeaderValue =
                response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String body = response.body();

        ErrorResponse error = gson.fromJson(body, ErrorResponse.class);
        assertEquals("Ошибка валидации", error.getError(), "Должна вернуться ошибка валидации");
        assertEquals("длина названия должна быть не более 100 символов", error.getDetails().getFirst());
    }

    @Test
    void postMovie_whenWithoutYear_returnsError() throws Exception {
        String jsonMovie = "{\"title\": \"Мстители\"}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonMovie))
                .build();

        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        HttpResponse<String> response = client.send(request, responseBodyHandler);

        assertEquals(422, response.statusCode(), "POST /movies должен вернуть 422");

        String contentTypeHeaderValue =
                response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String body = response.body();

        ErrorResponse error = gson.fromJson(body, ErrorResponse.class);
        assertEquals("Ошибка валидации", error.getError(), "Должна вернуться ошибка валидации");
        assertEquals("год обязателен", error.getDetails().getFirst());
    }

    @Test
    void postMovie_whenIncorrectYear_returnsError() throws Exception {
        String jsonMovie = "{\"title\": \"Мстители\", \"year\": 2028}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonMovie))
                .build();

        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        HttpResponse<String> response = client.send(request, responseBodyHandler);

        assertEquals(422, response.statusCode(), "POST /movies должен вернуть 422");

        String contentTypeHeaderValue =
                response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String body = response.body();

        ErrorResponse error = gson.fromJson(body, ErrorResponse.class);
        assertEquals("Ошибка валидации", error.getError(), "Должна вернуться ошибка валидации");
        assertEquals("год должен быть между 1888 и 2026", error.getDetails().getFirst());
    }

    @Test
    void deleteMovie_returnsNoContent() throws Exception {
        String jsonMovie = "{\"title\": \"Мстители\", \"year\": 2012}";

        HttpRequest request1 = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonMovie))
                .build();

        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        client.send(request1, responseBodyHandler);

        HttpRequest request2 = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/0"))
                .header("Content-Type", "application/json")
                .DELETE()
                .build();

        HttpResponse<String> response = client.send(request2, responseBodyHandler);

        assertEquals(204, response.statusCode(), "DELETE /movies/0 должен вернуть 204");
    }

    @Test
    void deleteMovie_whenNotFound_returnsError() throws Exception {
        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/0"))
                .header("Content-Type", "application/json")
                .DELETE()
                .build();

        HttpResponse<String> response = client.send(request, responseBodyHandler);

        assertEquals(404, response.statusCode(), "DELETE /movies/0 должен вернуть 404");

        String contentTypeHeaderValue =
                response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String body = response.body();

        ErrorResponse error = gson.fromJson(body, ErrorResponse.class);
        assertEquals("Фильм не найден", error.getError(), "Должна вернуться ошибка об отсутствии фильма");
    }

    @Test
    void getMovie_returnsMovieWithId() throws Exception {
        String jsonMovie = "{\"title\": \"Мстители\", \"year\": 2012}";

        HttpRequest request1 = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonMovie))
                .build();

        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        client.send(request1, responseBodyHandler);

        HttpRequest request2 = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/0"))
                .header("Content-Type", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = client.send(request2, responseBodyHandler);

        assertEquals(200, response.statusCode(), "GET /movies/0 должен вернуть 200");

        String contentTypeHeaderValue =
                response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String body = response.body();

        Movie movie = gson.fromJson(body, Movie.class);
        assertEquals("Мстители", movie.getTitle(), "Должно вернуться название Мстители");
        assertEquals(2012, movie.getYear(), "Должен вернуться год 2012");
    }

    @Test
    void getMovie_whenNotFound_returnsError() throws Exception {
        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/0"))
                .header("Content-Type", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, responseBodyHandler);

        assertEquals(404, response.statusCode(), "GET /movies/0 должен вернуть 404");

        String contentTypeHeaderValue =
                response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String body = response.body();

        ErrorResponse error = gson.fromJson(body, ErrorResponse.class);
        assertEquals("Фильм не найден", error.getError(), "Должна вернуться ошибка об отсутствии фильма");
    }

    @Test
    void getMovie_whenIncorrectId_returnsError() throws Exception {
        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/id"))
                .header("Content-Type", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, responseBodyHandler);

        assertEquals(400, response.statusCode(), "GET /movies/id должен вернуть 400");

        String contentTypeHeaderValue =
                response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String body = response.body();

        ErrorResponse error = gson.fromJson(body, ErrorResponse.class);
        assertEquals("Некорректный ID", error.getError(), "Должна вернуться ошибка некорректного id");
    }

    @Test
    void getMovie_whenWithYear_returnsMovieWithThisYear() throws Exception {
        String jsonMovie = "{\"title\": \"Мстители\", \"year\": 2012}";

        HttpRequest request1 = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonMovie))
                .build();

        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        client.send(request1, responseBodyHandler);

        HttpRequest request2 = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies?year=2012"))
                .header("Content-Type", "application/json")
                .GET()
                .build();

        HttpResponse<String> response2 = client.send(request2, responseBodyHandler);

        assertEquals(200, response2.statusCode(), "GET /movies?year=2012 должен вернуть 200");

        String contentTypeHeaderValue =
                response2.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String body = response2.body();

        List<Movie> movies = gson.fromJson(body, new ListOfMoviesTypeToken().getType());
        assertEquals(1, movies.size(), "Должен вернуться один фильм");

        Movie movie = movies.getFirst();
        assertEquals("Мстители", movie.getTitle(), "Должно вернуться название Мстители");
        assertEquals(2012, movie.getYear(), "Должен вернуться год 2012");
    }

    @Test
    void getMovie_whenWithYearIsNull_returnsError() throws Exception {
        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies?year="))
                .header("Content-Type", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, responseBodyHandler);

        assertEquals(400, response.statusCode(), "GET /movies?year= должен вернуть 400");

        String contentTypeHeaderValue =
                response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String body = response.body();

        ErrorResponse error = gson.fromJson(body, ErrorResponse.class);
        assertEquals("Некорректный параметр запроса — 'year'", error.getError(), "Должна вернуться ошибка параметра запроса");
    }

    @Test
    void getMovie_whenWithIncorrectYear_returnsError() throws Exception {
        HttpResponse.BodyHandler<String> responseBodyHandler =
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies?year=sdasd"))
                .header("Content-Type", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, responseBodyHandler);

        assertEquals(400, response.statusCode(), "GET /movies?year=sdasd должен вернуть 400");

        String contentTypeHeaderValue =
                response.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        String body = response.body();

        ErrorResponse error = gson.fromJson(body, ErrorResponse.class);
        assertEquals("Некорректный параметр запроса — 'year'", error.getError(), "Должна вернуться ошибка параметра запроса");
    }
}
