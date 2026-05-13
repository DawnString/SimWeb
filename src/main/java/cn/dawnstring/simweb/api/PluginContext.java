package cn.dawnstring.simweb.api;

import jakarta.servlet.Filter;
import jakarta.servlet.Servlet;
import java.io.File;
import java.util.Map;

public interface PluginContext
{
    String getPluginName();

    File getDataFolder();

    Map<String, Object> getConfig();

    void addServlet(String pathSpec, Servlet servlet);

    void addFilter(String pathSpec, Filter filter);

    void addStaticResourcePath(String pathSpec, String resourceBase);

    void log(String message);

    void log(String message, Throwable throwable);
}
