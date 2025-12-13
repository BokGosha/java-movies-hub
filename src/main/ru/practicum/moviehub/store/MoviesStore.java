package ru.practicum.moviehub.store;

import ru.practicum.moviehub.model.Movie;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MoviesStore {

    private Map<Integer, Movie> movies;
    private int id = -1;

    public MoviesStore() {
        movies = new HashMap<>();
    }

    public void clear() {
        movies = new HashMap<>();
        id = -1;
    }

    public void addMovie(Movie movie) {
        movie.setId(++id);
        movies.put(id, movie);
    }

    public void deleteMovie(int id) {
        movies.remove(id);
    }

    public Movie getMovie(int id) {
        return movies.get(id);
    }

    public List<Movie> getMovies() {
        return new ArrayList<>(movies.values());
    }

    public List<Movie> getMoviesByYear(int year) {
        return movies.values().stream()
                .filter(movie -> movie.getYear() == year)
                .toList();
    }
}
