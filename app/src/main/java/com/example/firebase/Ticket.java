package com.example.firebase;

public class Ticket {
    private String ticketId;
    private String userId;
    private String movieId;
    private String movieTitle;
    private String showtime;
    private String seat;

    public Ticket() {}

    public Ticket(String ticketId, String userId, String movieId, String movieTitle, String showtime, String seat) {
        this.ticketId = ticketId;
        this.userId = userId;
        this.movieId = movieId;
        this.movieTitle = movieTitle;
        this.showtime = showtime;
        this.seat = seat;
    }

    public String getTicketId() { return ticketId; }
    public String getUserId() { return userId; }
    public String getMovieId() { return movieId; }
    public String getMovieTitle() { return movieTitle; }
    public String getShowtime() { return showtime; }
    public String getSeat() { return seat; }
}
