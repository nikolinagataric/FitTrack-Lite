package com.example.fittracklite.utils;

import android.content.Context;
import android.util.AttributeSet;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class FitBottomNavigationView extends BottomNavigationView {

    public FitBottomNavigationView(Context context) {
        super(context);
    }

    public FitBottomNavigationView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public FitBottomNavigationView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    public int getMaxItemCount() {
        return 6;
    }
}
