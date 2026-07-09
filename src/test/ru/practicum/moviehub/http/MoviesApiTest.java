package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

public class MoviesApiTest {

    private static MoviesServer server;
    private static MoviesStore store;
    private static HttpClient client;

    private final Gson gson = new Gson();

    @BeforeAll
    static void beforeAll() {
        store = new MoviesStore();
        server = new MoviesServer(store, 8080);
        server.start();

        client = HttpClient.newHttpClient();
    }

    @BeforeEach
    void beforeEach() {
        store.clear();
    }

    @AfterAll
    static void afterAll() {
        server.stop();
    }

    @Test
    void getMovies_whenEmpty_returnsEmptyArray() throws IOException, InterruptedException {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies"))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertEquals("[]", response.body());
        assertTrue(response.headers()
                .firstValue("Content-Type")
                .orElse("")
                .contains("application/json"));
    }

    @Test
    void getMovies_whenMovieExists_returnsMovie() throws Exception {

        store.add(new Movie(0, "Avatar", 2009));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies"))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());

        Movie[] movies = gson.fromJson(response.body(), Movie[].class);

        assertEquals(1, movies.length);
        assertEquals("Avatar", movies[0].getTitle());
        assertEquals(2009, movies[0].getYear());
    }

    @Test
    void postMovie_whenValid_returnsCreatedMovie() throws Exception {

        String json = """
                {
                    "title":"Avatar",
                    "year":2009
                }
                """;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(201, response.statusCode());

        Movie movie = gson.fromJson(response.body(), Movie.class);

        assertEquals(1, movie.getId());
        assertEquals("Avatar", movie.getTitle());
        assertEquals(2009, movie.getYear());

        assertEquals(1, store.getAll().size());
    }

    @Test
    void postMovie_whenTitleEmpty_returns422() throws Exception {

        String json = """
                {
                    "title":"",
                    "year":2009
                }
                """;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(422, response.statusCode());

        assertTrue(response.body().contains("Ошибка валидации"));
        assertTrue(response.body().contains("название"));
    }

    @Test
    void postMovie_whenTitleTooLong_returns422() throws Exception {

        String title = "A".repeat(101);

        String json = String.format("""
                {
                    "title":"%s",
                    "year":2009
                }
                """, title);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(422, response.statusCode());
    }

    @Test
    void postMovie_whenYearInvalid_returns422() throws Exception {

        String json = """
                {
                    "title":"Avatar",
                    "year":1500
                }
                """;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(422, response.statusCode());
    }

    @Test
    void postMovie_whenWrongContentType_returns415() throws Exception {

        String json = """
                {
                    "title":"Avatar",
                    "year":2009
                }
                """;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies"))
                .header("Content-Type", "text/plain")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(415, response.statusCode());
    }

    @Test
    void postMovie_whenInvalidJson_returns422() throws Exception {

        String json = """
                {
                    "title":"Avatar",
                    "year":
                """;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(422, response.statusCode());
    }

    @Test
    void getMovieById_whenExists_returnsMovie() throws Exception {

        Movie created = store.add(new Movie(0, "Avatar", 2009));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies/" + created.getId()))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());

        Movie movie = gson.fromJson(response.body(), Movie.class);

        assertEquals(created.getId(), movie.getId());
        assertEquals("Avatar", movie.getTitle());
        assertEquals(2009, movie.getYear());
    }

    @Test
    void getMovieById_whenNotExists_returns404() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies/999"))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(404, response.statusCode());
        assertTrue(response.body().contains("Фильм не найден"));
    }

    @Test
    void getMovieById_whenIdIsNotNumber_returns400() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies/abc"))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("Некорректный ID"));
    }

    @Test
    void deleteMovie_whenExists_returns204() throws Exception {

        Movie movie = store.add(new Movie(0, "Avatar", 2009));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies/" + movie.getId()))
                .DELETE()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(204, response.statusCode());
        assertNull(store.getById(movie.getId()));
    }

    @Test
    void deleteMovie_whenNotExists_returns404() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies/999"))
                .DELETE()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(404, response.statusCode());
    }

    @Test
    void deleteMovie_whenIdIsNotNumber_returns400() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies/test"))
                .DELETE()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(400, response.statusCode());
    }

    @Test
    void getMoviesByYear_whenExists_returnsMovies() throws Exception {

        store.add(new Movie(0, "Avatar", 2009));
        store.add(new Movie(0, "Titanic", 1997));
        store.add(new Movie(0, "Avatar 2", 2022));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies?year=2009"))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());

        Movie[] movies = gson.fromJson(response.body(), Movie[].class);

        assertEquals(1, movies.length);
        assertEquals("Avatar", movies[0].getTitle());
    }

    @Test
    void getMoviesByYear_whenNoMovies_returnsEmptyArray() throws Exception {

        store.add(new Movie(0, "Avatar", 2009));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies?year=1995"))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertEquals("[]", response.body());
    }

    @Test
    void getMoviesByYear_whenYearIsNotNumber_returns400() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies?year=test"))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("year"));
    }

    @Test
    void putMovies_returns405() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies"))
                .PUT(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(405, response.statusCode());
    }

    @Test
    void postMovieById_returns405() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies/1"))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(405, response.statusCode());
    }

    @Test
    void successfulResponse_containsJsonContentType() throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/movies"))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        assertTrue(response.headers()
                .firstValue("Content-Type")
                .orElse("")
                .contains("application/json"));
    }
}