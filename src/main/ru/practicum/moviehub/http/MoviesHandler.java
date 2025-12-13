package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.api.ErrorResponse;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

class MoviesHandler extends BaseHttpHandler {

    private final MoviesStore movies;
    private final Gson gson = new Gson();

    public MoviesHandler(MoviesStore movies) {
        this.movies = movies;
    }

    @Override
    public void handle(HttpExchange httpExchange) throws IOException {
        String method = httpExchange.getRequestMethod();
        switch (method) {
            case "POST":
                handlePostMovie(httpExchange);
                break;
            case "DELETE":
                handleDeleteMovie(httpExchange);
                break;
            case "GET":
                String path = httpExchange.getRequestURI().getPath();
                String query = httpExchange.getRequestURI().getQuery();

                if (query != null && !query.isEmpty()) {
                    handleGetFilteredMovies(httpExchange);
                } else if (path.equals("/movies")) {
                    handleGetMovies(httpExchange);
                } else {
                    handleGetMovie(httpExchange);
                }
                break;
            default:
                sendNoContent(httpExchange, 405);
        }
    }

    private void handleGetMovies(HttpExchange httpExchange) throws IOException {
        sendJson(httpExchange, 200, gson.toJson(movies.getMovies()));
    }

    private void handleGetFilteredMovies(HttpExchange httpExchange) throws IOException {
        Optional<Integer> yearOpt = getYear(httpExchange);
        if (yearOpt.isEmpty()) {
            ErrorResponse error = new ErrorResponse("Некорректный параметр запроса — 'year'", List.of());
            sendJson(httpExchange, 400, gson.toJson(error));
            return;
        }

        int year = yearOpt.get();
        sendJson(httpExchange, 200, gson.toJson(movies.getMoviesByYear(year)));
    }

    private Optional<Integer> getYear(HttpExchange httpExchange) {
        try {
            String query = httpExchange.getRequestURI().getQuery();
            int year = Integer.parseInt(query.substring(query.indexOf("=") + 1));
            return Optional.of(year);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private void handleDeleteMovie(HttpExchange httpExchange) throws IOException {
        int id = getIdOrError(httpExchange);
        if (id != -1) {
            movies.deleteMovie(id);
            sendNoContent(httpExchange, 204);
        }
    }

    private void handleGetMovie(HttpExchange httpExchange) throws IOException {
        int id = getIdOrError(httpExchange);
        if (id != -1) {
            Movie movie = movies.getMovie(id);
            sendJson(httpExchange, 200, gson.toJson(movie));
        }
    }

    private int getIdOrError(HttpExchange httpExchange) throws IOException {
        Optional<Integer> idOpt = getMovieId(httpExchange);
        if (idOpt.isEmpty()) {
            ErrorResponse error = new ErrorResponse("Некорректный ID", List.of());
            sendJson(httpExchange, 400, gson.toJson(error));
            return -1;
        }

        int id = idOpt.get();
        if (movies.getMovie(id) == null) {
            ErrorResponse error = new ErrorResponse("Фильм не найден", List.of());
            sendJson(httpExchange, 404, gson.toJson(error));
            return -1;
        }

        return id;
    }

    private Optional<Integer> getMovieId(HttpExchange httpExchange) {
        try {
            return Optional.of(Integer.parseInt(httpExchange.getRequestURI().getPath().split("/")[2]));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private void handlePostMovie(HttpExchange httpExchange) throws IOException {
        if (!"application/json".equals(httpExchange.getRequestHeaders().getFirst("Content-Type"))) {
            sendNoContent(httpExchange, 415);
            return;
        }

        String body = new String(httpExchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        JsonObject jsonObject = gson.fromJson(body, JsonObject.class);

        List<String> validationErrors = new ArrayList<>();

        if (!jsonObject.has("title") || jsonObject.get("title").isJsonNull()) {
            validationErrors.add("название не должно быть пустым");
        } else if (jsonObject.get("title").getAsString().length() > 100) {
            validationErrors.add("длина названия должна быть не более 100 символов");
        }

        if (!jsonObject.has("year")) {
            validationErrors.add("год обязателен");
        } else {
            int year = jsonObject.get("year").getAsInt();
            if (year < 1888 || year > LocalDate.now().getYear() + 1) {
                validationErrors.add("год должен быть между 1888 и " + (LocalDate.now().getYear() + 1));
            }
        }

        if (!validationErrors.isEmpty()) {
            ErrorResponse error = new ErrorResponse("Ошибка валидации", validationErrors);
            sendJson(httpExchange, 422, gson.toJson(error));
            return;
        }

        String title = jsonObject.get("title").getAsString();
        int year = jsonObject.get("year").getAsInt();

        Movie movie = new Movie(title, year);
        if (movies.getMovies().stream().anyMatch(m -> m.getTitle().equals(movie.getTitle()))) {
            ErrorResponse error = new ErrorResponse("Конфликт ресурсов", List.of());
            sendJson(httpExchange, 409, gson.toJson(error));
            return;
        }

        movies.addMovie(movie);
        sendJson(httpExchange, 201, gson.toJson(movie));
    }
}
