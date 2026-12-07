package com.example.chat1105.utilites;

import android.content.Context;
import android.content.SharedPreferences;

public class PreferenceManager {
    private final SharedPreferences sharedPreferences;

    /**
     * Creates a preference manager for the application's private shared preferences.
     *
     * @param context the context used to access shared preferences
     */
    public PreferenceManager(Context context) {
        sharedPreferences = context.getSharedPreferences(Constants.KEY_PREFERENCE_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Stores a boolean value under the specified key.
     *
     * @param key the preference key
     * @param value the boolean value to store
     */
    public void putBoolean(String key, Boolean value){
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(key, value);
        editor.apply();
    }

    /**
     * Retrieves a boolean value for the specified key.
     *
     * @param key the preference key
     * @return the stored value, or false when no value is stored
     */
    public Boolean getBoolean(String key){
        return sharedPreferences.getBoolean(key, false);
    }

    /**
     * Stores a string value under the specified key.
     *
     * @param key the preference key
     * @param value the string value to store
     */
    public void putString(String key, String value){
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(key, value);
        editor.apply();
    }

    /**
     * Retrieves a string value for the specified key.
     *
     * @param key the preference key
     * @return the stored string, or null when no value is stored
     */
    public String getString(String key){
        return sharedPreferences.getString(key, null);
    }

}