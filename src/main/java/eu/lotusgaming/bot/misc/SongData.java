package eu.lotusgaming.bot.misc;

public class SongData {

    private String title, artist, album;
    private int id, length, releaseYear;

    public SongData(int id, String title, String artist, String album, int length, int releaseYear) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.album = album;
        this.length = length;
        this.releaseYear = releaseYear;
    }

    public String getTitle() {
        return title;
    }

    public String getArtist() {
        return artist;
    }

    public String getAlbum() {
        return album;
    }

    public int getId() {
        return id;
    }

    public int getLength() {
        return length;
    }

    public int getReleaseYear() {
        return releaseYear;
    }
}