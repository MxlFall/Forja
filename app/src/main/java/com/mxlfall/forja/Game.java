package com.mxlfall.forja;
import org.json.JSONObject;
final class Game {
    final String name, system, uri;
    boolean favorite;
    long lastLaunch;
    long addedAt=System.currentTimeMillis();
    Game(String name,String system,String uri){this.name=name;this.system=system;this.uri=uri;}
    JSONObject json() throws org.json.JSONException {
        return new JSONObject().put("name",name).put("system",system).put("uri",uri).put("favorite",favorite).put("lastLaunch",lastLaunch).put("addedAt",addedAt);
    }
    static Game read(JSONObject o) throws org.json.JSONException {
        Game g=new Game(o.getString("name"),o.getString("system"),o.getString("uri"));
        g.favorite=o.optBoolean("favorite",false);g.lastLaunch=Math.max(0,o.optLong("lastLaunch",0));g.addedAt=Math.max(0,o.optLong("addedAt",0));return g;
    }
}
