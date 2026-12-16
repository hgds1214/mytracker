package com.zeus.tec.util;

import android.content.Context;
import android.content.SharedPreferences;

public class SPUtil {

    private static String NAME="app";

    private static SharedPreferences sp;

    //使用前必须初始对应 模块 名称
    public static void init(Context context,String appName){
        NAME ="SP_"+ appName;
        sp=context.getApplicationContext()
                .getSharedPreferences(
                        NAME,
                        Context.MODE_PRIVATE
                );
    }

    public static void init(Context context){
        sp=context.getApplicationContext()
                .getSharedPreferences(
                        NAME,
                        Context.MODE_PRIVATE
                );
    }

    public static void putString(
            String key,
            String value){

        sp.edit()
                .putString(key,value)
                .apply();
    }

    public static String getString(
            String key){

        return sp.getString(key,"");
    }

    public static void putInt(
            String key,
            int value){

        sp.edit()
                .putInt(key,value)
                .apply();
    }

    public static int getInt(
            String key){

        return sp.getInt(key,0);
    }

}
