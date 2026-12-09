package com.ems.util;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.SessionTrackingMode;
import jakarta.servlet.annotation.WebListener;

import java.util.Set;

/** Initializes shared services, secure session cookie flags, and shuts down HikariCP cleanly. */
@WebListener
public class AppInitializer implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();
        ctx.setAttribute(AppContext.ATTR, new AppContext());

        SessionCookieConfig cookie = ctx.getSessionCookieConfig();
        cookie.setHttpOnly(true);
        cookie.setAttribute("SameSite", "Strict");
        if (Boolean.parseBoolean(ConfigUtil.get("EMS_COOKIE_SECURE", "cookie.secure", "false"))) {
            cookie.setSecure(true);
        }
        ctx.setSessionTrackingModes(Set.of(SessionTrackingMode.COOKIE));
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        DBConnection.close();
    }
}
