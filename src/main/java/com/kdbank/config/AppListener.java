package com.kdbank.config;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class AppListener implements ServletContextListener {
    public static final String KEY = App.class.getName();

    @Override
    public void contextInitialized(ServletContextEvent event) {
        AppConfig config = AppConfig.load();
        ServletContext context = event.getServletContext();
        context.getSessionCookieConfig().setHttpOnly(true);
        context.getSessionCookieConfig().setSecure(config.isOn("KDBANK_COOKIE_SECURE"));
        context.setAttribute(KEY, new App(config));
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        App app = (App) event.getServletContext().getAttribute(KEY);
        if (app != null) app.close();
    }
}
