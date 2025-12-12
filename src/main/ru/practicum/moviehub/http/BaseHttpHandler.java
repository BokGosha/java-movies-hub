package ru.practicum.moviehub.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public abstract class BaseHttpHandler implements HttpHandler {

    protected static final String CT_JSON = "application/json; charset=UTF-8";
    protected static final Charset DEFAULT_CHARSET = StandardCharsets.UTF_8;

    protected void sendJson(HttpExchange httpExchange, int statusCode, String response) throws IOException {
        httpExchange.getResponseHeaders().set("Content-Type", CT_JSON);

        httpExchange.sendResponseHeaders(statusCode, 0);

        try (OutputStream outputStream = httpExchange.getResponseBody()) {
            outputStream.write(response.getBytes(DEFAULT_CHARSET));
        }
    }

    protected void sendNoContent(HttpExchange httpExchange, int statusCode) throws IOException {
        httpExchange.sendResponseHeaders(statusCode, -1);
    }
}
