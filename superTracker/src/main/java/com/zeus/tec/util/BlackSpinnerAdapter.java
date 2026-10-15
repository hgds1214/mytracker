package com.zeus.tec.util;


import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import java.util.List;

public class BlackSpinnerAdapter extends ArrayAdapter<String> {


    private Context context;


    public BlackSpinnerAdapter(
            Context context,
            List<String> data) {

        super(context,
                android.R.layout.simple_spinner_item,
                data);

        this.context=context;


        setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

    }



    @Override
    public View getView(
            int position,
            View convertView,
            ViewGroup parent) {


        TextView tv =
                (TextView) super.getView(
                        position,
                        convertView,
                        parent);



        tv.setTextColor(
                Color.rgb(50,60,70));


        tv.setTextSize(
                16);


        tv.setGravity(
                Gravity.CENTER_VERTICAL);


        return tv;

    }




    @Override
    public View getDropDownView(
            int position,
            View convertView,
            ViewGroup parent) {


        TextView tv =
                (TextView) super.getDropDownView(
                        position,
                        convertView,
                        parent);



        tv.setTextColor(
                Color.DKGRAY);


        tv.setTextSize(
                16);



        tv.setBackgroundColor(
                Color.WHITE);



        tv.setPadding(
                20,
                20,
                20,
                20);



        return tv;

    }

}