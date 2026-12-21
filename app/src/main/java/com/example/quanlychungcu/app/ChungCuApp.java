package com.example.quanlychungcu.app;

import android.app.Application;
import android.content.Context;

public class ChungCuApp extends Application {
    private AppContainer container;

    @Override
    public void onCreate() {
        super.onCreate();
        container = new AppContainer(this);
    }

    public AppContainer getContainer() {
        return container;
    }

    public static AppContainer from(Context context) {
        return ((ChungCuApp) context.getApplicationContext()).getContainer();
    }
}
