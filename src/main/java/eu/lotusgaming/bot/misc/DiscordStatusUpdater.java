package eu.lotusgaming.bot.misc;

import java.io.IOException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.TimerTask;

import org.simpleyaml.configuration.file.YamlFile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.lotusgaming.bot.main.LotusManager;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.OnlineStatus;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;

public class DiscordStatusUpdater extends TimerTask {

    static int timer = 1;

    public JDA api;

    public DiscordStatusUpdater(JDA api) {
        this.api = api;
    }

    @Override
    public void run() {
        timer++;
        if (timer == 2) {
            // default presence
            YamlFile cfg = null;
            try {
                cfg = YamlFile.loadConfiguration(LotusManager.mainConfig);
            } catch (IOException e) {
                e.printStackTrace();
            }

            String value = cfg.getString("Bot.Activity.Onlinestatus");
            OnlineStatus status = null;
            switch (value) {
                case "OFFLINE":
                    status = OnlineStatus.OFFLINE;
                    break;
                case "ONLINE":
                    status = OnlineStatus.ONLINE;
                    break;
                case "IDLE":
                    status = OnlineStatus.IDLE;
                    break;
                case "DONOTDISTURB":
                    status = OnlineStatus.DO_NOT_DISTURB;
                    break;
                default:
                    status = OnlineStatus.ONLINE;
                    break;
            }
            api.getPresence().setStatus(status);

            String activityValue = cfg.getString("Bot.Activity.Type");
            String textValue = cfg.getString("Bot.Activity.Text");
            Activity activity = null;
            switch (activityValue) {
                case "PLAYING":
                    activity = Activity.playing(textValue);
                    break;
                case "LISTENING":
                    activity = Activity.listening(textValue);
                    break;
                case "WATCHING":
                    activity = Activity.watching(textValue);
                    break;
            }
            api.getPresence().setActivity(activity);
        }else if(timer == 1) {
            // LotusGaming FM
            api.getPresence().setActivity(Activity.listening("🎵 LotusGaming FM 🎵 | " + getRadioInfo()));
        }else if( timer == 3) {
            // Member Counter
            Guild guild = api.getGuildById(1153419306789507125L);
            int ctr = 0;
            for(Member m : guild.getMembers()) {
                if(!m.getUser().isBot()) {
                    ctr++;
                }
            }
            api.getPresence().setActivity(Activity.watching("over " + ctr + " Members"));
        }else {
            timer = 1;
        }
    }

    String getRadioInfo() {
        try {
            PreparedStatement ps = MySQL.getConnection().prepareStatement("SELECT currentSong FROM core_radiodata WHERE id = 1");
            ResultSet rs = ps.executeQuery();
            rs.next();
            String currentSong = rs.getString("currentSong");
            rs.close();
            ps.close();

            JsonElement data = JsonParser.parseString(currentSong);
            JsonObject jsonObject = data.getAsJsonObject();

            String toReturn = "";
            if(jsonObject.has("title")) {
                toReturn += jsonObject.get("title").getAsString();
            }else {
                toReturn += "Unknown Title";
            }

            toReturn += " - ";

            if(jsonObject.has("artist")) {
                toReturn += jsonObject.get("artist").getAsString();
            }else {
                toReturn += "Unknown Artist";
            }
            return toReturn;
        } catch (SQLException e) {
            e.printStackTrace();
            return "Unknown Title - Unknown Artist";
        }
    }
}