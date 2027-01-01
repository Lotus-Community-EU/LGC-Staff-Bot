package eu.lotusgaming.bot.misc;

import java.io.IOException;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.TimerTask;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public class LFMAPI_Poller extends TimerTask {

    public static String baseUrl = "https://api.laut.fm/station/lotusgamingfm";

    @Override
    public void run() {
        // Poll generic data i.e. text, current/next playlist, etc.
        try {
            JsonElement mainData = RestClient.getJson(baseUrl);
            String slogan = mainData.getAsJsonObject().get("format").getAsString();
            String description = mainData.getAsJsonObject().get("description").getAsString();
            String djs = mainData.getAsJsonObject().get("djs").getAsString();
            List<String> genres = mainData.getAsJsonObject().get("genres").getAsJsonArray().asList().stream()
                    .map(JsonElement::getAsString)
                    .toList();
            String genreString = String.join(", ", genres);
            genreString = genreString.substring(0, genreString.length() - 2); // Remove trailing comma and space
            
            String imageUrl = mainData.getAsJsonObject().get("images").getAsJsonObject().get("station_640x640").getAsString();

            //current playlist
            int id = mainData.getAsJsonObject().get("current_playlist").getAsJsonObject().get("id").getAsInt();
            String name = mainData.getAsJsonObject().get("current_playlist").getAsJsonObject().get("name").getAsString();
            int stopHour = mainData.getAsJsonObject().get("current_playlist").getAsJsonObject().get("end_time").getAsInt();

            //next playlist
            int nextId = mainData.getAsJsonObject().get("next_playlist").getAsJsonObject().get("id").getAsInt();
            String nextName = mainData.getAsJsonObject().get("next_playlist").getAsJsonObject().get("name").getAsString();
            int startHour = mainData.getAsJsonObject().get("next_playlist").getAsJsonObject().get("hour").getAsInt();
            int nextStopHour = mainData.getAsJsonObject().get("next_playlist").getAsJsonObject().get("end_time").getAsInt();

            JsonObject saveData = new JsonObject();
            saveData.addProperty("slogan", slogan);
            saveData.addProperty("description", description);
            saveData.addProperty("djs", djs);
            saveData.addProperty("imageUrl", imageUrl);
            saveData.addProperty("genres", genreString);

            JsonObject currPlaylist = new JsonObject();
            currPlaylist.addProperty("id", id);
            currPlaylist.addProperty("name", name);
            currPlaylist.addProperty("stopHour", stopHour);
            saveData.add("currentPlaylist", currPlaylist);

            JsonObject nextPlaylist = new JsonObject();
            nextPlaylist.addProperty("id", nextId);
            nextPlaylist.addProperty("name", nextName);
            nextPlaylist.addProperty("startHour", startHour);
            nextPlaylist.addProperty("stopHour", nextStopHour);
            saveData.add("nextPlaylist", nextPlaylist);

            updateDB("mainData", saveData);
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }

        //current listeners
        int listeners = RestClient.getListeners(baseUrl + "/listeners");
        JsonObject listenerData = new JsonObject();
        listenerData.addProperty("listeners", listeners);
        updateDB("listeners", listenerData);

        //current song data
        try {
            JsonElement songData = RestClient.getJson(baseUrl + "/current_song");
            int id = songData.getAsJsonObject().get("id").getAsInt();
            String title = songData.getAsJsonObject().get("title").getAsString();
            String album = songData.getAsJsonObject().get("album").isJsonNull() ? "Not Available" : songData.getAsJsonObject().get("album").getAsString();
            int length = songData.getAsJsonObject().get("length").getAsInt();
            String artist = songData.getAsJsonObject().get("artist").getAsJsonObject().get("name").getAsString();
            int releaseYear = songData.getAsJsonObject().get("releaseyear").isJsonNull() ? 0 : songData.getAsJsonObject().get("releaseyear").getAsInt();

            JsonObject currentSongData = new JsonObject();
            currentSongData.addProperty("id", id);
            currentSongData.addProperty("title", title);
            currentSongData.addProperty("album", album);
            currentSongData.addProperty("length", length);
            currentSongData.addProperty("artist", artist);
            currentSongData.addProperty("releaseYear", releaseYear);
            updateDB("currentSong", currentSongData);
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
        //past songs (5 most recent)
        try {
            JsonElement pastSongs = RestClient.getJson(baseUrl + "/last_songs");
            ArrayList<SongData> songDataList = new ArrayList<>();
            pastSongs.getAsJsonArray().forEach(song -> {
                int id = song.getAsJsonObject().get("id").getAsInt();
                String title = song.getAsJsonObject().get("title").getAsString();
                String album = song.getAsJsonObject().get("album").isJsonNull() ? "Not Available" : song.getAsJsonObject().get("album").getAsString();
                int length = song.getAsJsonObject().get("length").getAsInt();
                String artist = song.getAsJsonObject().get("artist").getAsJsonObject().get("name").getAsString();
                int releaseYear = song.getAsJsonObject().get("releaseyear").isJsonNull() ? 0 : song.getAsJsonObject().get("releaseyear").getAsInt();
                songDataList.add(new SongData(id, title, artist, album, length, releaseYear));
            });
            // Update the database with the list of past songs
            // Note: This is a simplified approach; you might want to handle this differently based on your database schema
            JsonObject pastSongsData = new JsonObject();
            JsonArray songArray = new JsonArray();
            int ctr = 0;
            songDataList.remove(0); // Remove the first song as it is the current song
            for(SongData song : songDataList) {
                ctr++;
                if(ctr > 5) break; // Limit to 5 most recent songs
                JsonObject songObj = new JsonObject();
                songObj.addProperty("id", song.getId());
                songObj.addProperty("title", song.getTitle());
                songObj.addProperty("artist", song.getArtist());
                songObj.addProperty("album", song.getAlbum());
                songObj.addProperty("length", song.getLength());
                songObj.addProperty("releaseYear", song.getReleaseYear());
                songArray.add(songObj);
            }
            pastSongsData.add("songs", songArray);
            updateDB("pastSongs", pastSongsData);
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
    }

    public void updateDB(String col, JsonObject data) {
        try {
            PreparedStatement ps = MySQL.getConnection().prepareStatement("UPDATE core_radiodata SET " + col + " = ? WHERE id = 1");
            ps.setString(1, data.toString());
            ps.executeUpdate();
            ps.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}