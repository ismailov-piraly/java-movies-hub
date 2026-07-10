package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import ru.practicum.moviehub.api.ErrorResponse;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public abstract class BaseHttpHandler implements HttpHandler {

    protected final Gson gson = new GsonBuilder().create();

    protected void sendJson(HttpExchange exchange, int statusCode, Object body)
            throws IOException {

        byte[] response = gson.toJson(body).getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(statusCode, response.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response);
        }
    }

    protected void sendError(HttpExchange exchange,
                             int statusCode,
                             String message)
            throws IOException {

        sendJson(exchange,
                statusCode,
                new ErrorResponse(message));
    }

    protected void sendError(HttpExchange exchange,
                             int statusCode,
                             ErrorResponse error)
            throws IOException {

        sendJson(exchange, statusCode, error);
    }

    protected void sendNoContent(HttpExchange exchange)
            throws IOException {

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(HttpStatus.NO_CONTENT, -1);
        exchange.close();
    }

    protected String readRequestBody(HttpExchange exchange)
            throws IOException {

        InputStream is = exchange.getRequestBody();

        return new String(
                is.readAllBytes(),
                StandardCharsets.UTF_8
        );
    }

}