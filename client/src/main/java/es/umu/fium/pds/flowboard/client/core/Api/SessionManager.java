package es.umu.fium.pds.flowboard.client.core.Api;

import java.util.prefs.Preferences;

//El access token lo vamos a manejar en memoria, el refresh token en las preferences del SO
public class SessionManager {
    private static final Preferences prefs = Preferences.userRoot().node("es.umu.fium.pds.flowboard");
    private static final String REFRESH_TOKEN_KEY = "refresh_token";
    private static String accessToken;
    private static String userEmail;

    public static String getRefreshToken() {
        return prefs.get(REFRESH_TOKEN_KEY, null);
    }

    public static void setRefreshToken(String refreshToken) {
        if(refreshToken!=null){
            prefs.put(REFRESH_TOKEN_KEY, refreshToken);
        } else{
            prefs.remove(REFRESH_TOKEN_KEY); //Para ponerlo a "null", hay que borrarlo
        }
    }

    public static String getAccessToken() {
        return accessToken;
    }

    public static void setAccessToken(String accessToken) {
        SessionManager.accessToken = accessToken;
    }

    public static boolean isLoggedIn() {
        return (getRefreshToken()!=null);
    }

    public static String getUserEmail(){ return userEmail; }

    public static void setUserEmail(String userEmail){ SessionManager.userEmail = userEmail; }

    public static void logout() {
        accessToken = null;
        setRefreshToken(null);
    }
}