package com.example.firebase;

public class Showtime {
    private String id;
    private String movieId;
    private String theaterId;
    private String time;

    public Showtime() {}

    public Showtime(String id, String movieId, String theaterId, String time) {
        this.id = id;
        this.movieId = movieId;
        this.theaterId = theaterId;
        this.time = time;
    }

    public String getId() { return id; }
    public String getMovieId() { return movieId; }
    public String getTheaterId() { return theaterId; }
    public String getTime() { return time; }
}
