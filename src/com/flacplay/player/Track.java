package com.flacplay.player;

import org.json.JSONObject;

public class Track {
    public long dur;
    public long mtime;
    public int no;
    public int disc;
    public long size;
    public int year;
    public String path = "";
    public String title = "";
    public String artist = "";
    public String albumArtist = "";
    public String album = "";
    public String genre = "";
    public String composer = "";
    public int rating;

    public JSONObject toJson() throws Exception {
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("p", this.path);
        jSONObject.put("t", this.title);
        jSONObject.put("a", this.artist);
        jSONObject.put("aa", this.albumArtist);
        jSONObject.put("al", this.album);
        jSONObject.put("g", this.genre);
        jSONObject.put("c", this.composer);
        jSONObject.put("r", this.rating);
        jSONObject.put("y", this.year);
        jSONObject.put("n", this.no);
        jSONObject.put("dn", this.disc);
        jSONObject.put("m", this.mtime);
        jSONObject.put("s", this.size);
        jSONObject.put("d", this.dur);
        return jSONObject;
    }

    public static Track fromJson(JSONObject jSONObject) {
        Track track = new Track();
        track.path = jSONObject.optString("p");
        track.title = jSONObject.optString("t");
        track.artist = jSONObject.optString("a");
        track.albumArtist = jSONObject.optString("aa");
        track.album = jSONObject.optString("al");
        track.genre = jSONObject.optString("g");
        track.composer = jSONObject.optString("c");
        track.rating = jSONObject.optInt("r", 0);
        track.year = jSONObject.optInt("y");
        track.no = jSONObject.optInt("n");
        track.disc = jSONObject.optInt("dn", -1); // -1 = в старом кэше диска нет, перечитать
        track.mtime = jSONObject.optLong("m");
        track.size = jSONObject.optLong("s");
        track.dur = jSONObject.optLong("d");
        return track;
    }
}
