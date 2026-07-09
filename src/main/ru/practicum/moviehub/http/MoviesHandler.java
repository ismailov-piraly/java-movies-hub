package ru.practicum.moviehub.http;

import com.google.gson.JsonSyntaxException;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.api.ErrorResponse;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

public class MoviesHandler extends BaseHttpHandler {

    private final MoviesStore store;

    public MoviesHandler(MoviesStore store) {
        this.store = store;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        String method = exchange.getRequestMethod();

        switch (method) {
            case "GET":
                handleGet(exchange);
                break;

            case "POST":
                handlePost(exchange);
                break;

            default:
                sendError(exchange, HttpStatus.METHOD_NOT_ALLOWED, "Method Not Allowed");
        }
    }

    private void handleGet(HttpExchange exchange) throws IOException {

        String query = exchange.getRequestURI().getQuery();

        // GET /movies
        if (query == null || query.isBlank()) {
            sendJson(exchange, HttpStatus.OK, store.getAll());
            return;
        }

        String yearValue = null;

        String[] params = query.split("&");

        for (String param : params) {
            String[] pair = param.split("=", 2);

            if (pair.length == 2 && pair[0].equals("year")) {
                yearValue = pair[1];
                break;
            }
        }

        if (yearValue == null) {
            sendError(exchange, HttpStatus.BAD_REQUEST,
                    "Некорректный параметр запроса — 'year'");
            return;
        }

        try {
            int year = Integer.parseInt(yearValue);
            sendJson(exchange, HttpStatus.OK, store.getByYear(year));
        } catch (NumberFormatException e) {
            sendError(exchange, HttpStatus.BAD_REQUEST,
                    "Некорректный параметр запроса — 'year'");
        }
    }

    private void handlePost(HttpExchange exchange) throws IOException {

        String contentType =
                exchange.getRequestHeaders().getFirst("Content-Type");

        if (contentType == null ||
                !contentType.startsWith("application/json")) {

            sendError(exchange, HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Unsupported Media Type");
            return;
        }

        Movie movie;

        try {
            String body = readRequestBody(exchange);

            if (body == null || body.isBlank()) {
                sendError(exchange, HttpStatus.UNPROCESSABLE_ENTITY, "Некорректный JSON");
                return;
            }

            movie = gson.fromJson(body, Movie.class);

            if (movie == null) {
                sendError(exchange, HttpStatus.UNPROCESSABLE_ENTITY, "Некорректный JSON");
                return;
            }

        } catch (JsonSyntaxException | IllegalStateException e) {
            sendError(exchange, HttpStatus.UNPROCESSABLE_ENTITY, "Некорректный JSON");
            return;
        }

        List<String> details = validate(movie);

        if (!details.isEmpty()) {

            sendError(exchange,
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    new ErrorResponse(
                            "Ошибка валидации",
                            details));

            return;
        }

        Movie created = store.add(movie);

        sendJson(exchange, HttpStatus.CREATED, created);
    }

    private List<String> validate(Movie movie) {

        List<String> errors = new ArrayList<>();

        if (movie.getTitle() == null || movie.getTitle().trim().isEmpty()) {
            errors.add("название не должно быть пустым");
        } else if (movie.getTitle().length() > 100) {
            errors.add("название не должно быть длиннее 100 символов");
        }

        int maxYear = Year.now().getValue() + 1;

        if (movie.getYear() < 1888 ||
                movie.getYear() > maxYear) {

            errors.add(
                    "год должен быть между 1888 и " + maxYear
            );
        }

        return errors;
    }

}