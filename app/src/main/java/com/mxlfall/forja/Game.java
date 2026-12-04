package com.mxlfall.forja;
import org.json.JSONObject;
final class Game {
    final String name, system, uri;
    Game(String name,String system,String uri){this.name=name;this.system=system;this.uri=uri;}
    JSONObject json() throws org.json.JSONException {
        return new JSONObject().put("name",name).put("system",system).put("uri",uri);
    }
    static Game read(JSONObject o) throws org.json.JSONException {
        return new Game(o.getString("name"),o.getString("system"),o.getString("uri"));
    }
}
