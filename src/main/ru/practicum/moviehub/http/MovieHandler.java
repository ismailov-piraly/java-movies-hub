package ru.practicum.moviehub.http;

import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;

public class MovieHandler extends BaseHttpHandler {

    private final MoviesStore store;

    public MovieHandler(MoviesStore store) {
        this.store = store;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        String method = exchange.getRequestMethod();

        switch (method) {
            case "GET":
                handleGet(exchange);
                break;

            case "DELETE":
                handleDelete(exchange);
                break;

            default:
                sendError(exchange, HttpStatus.METHOD_NOT_ALLOWED, "Method Not Allowed");
        }
    }

    private void handleGet(HttpExchange exchange) throws IOException {

        Integer id = extractId(exchange);

        if (id == null) {
            sendError(exchange, HttpStatus.BAD_REQUEST, "Некорректный ID");
            return;
        }

        Movie movie = store.getById(id);

        if (movie == null) {
            sendError(exchange, HttpStatus.NOT_FOUND, "Фильм не найден");
            return;
        }

        sendJson(exchange, HttpStatus.OK, movie);
    }

    private void handleDelete(HttpExchange exchange) throws IOException {

        Integer id = extractId(exchange);

        if (id == null) {
            sendError(exchange, HttpStatus.BAD_REQUEST, "Некорректный ID");
            return;
        }

        boolean deleted = store.delete(id);

        if (!deleted) {
            sendError(exchange, HttpStatus.NOT_FOUND, "Фильм не найден");
            return;
        }

        sendNoContent(exchange);
    }

    private Integer extractId(HttpExchange exchange) {

        String path = exchange.getRequestURI().getPath();

        if (!path.startsWith("/movies/")) {
            return null;
        }

        String idPart = path.substring("/movies/".length());

        // убираем завершающий "/"
        if (idPart.endsWith("/")) {
            idPart = idPart.substring(0, idPart.length() - 1);
        }

        // после удаления "/" ничего не осталось
        if (idPart.isBlank()) {
            return null;
        }

        try {
            return Integer.parseInt(idPart);
        } catch (NumberFormatException e) {
            return null;
        }
    }

}