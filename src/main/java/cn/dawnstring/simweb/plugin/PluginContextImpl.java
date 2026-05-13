package cn.dawnstring.simweb.plugin;

import cn.dawnstring.simweb.api.PluginContext;
import cn.dawnstring.simweb.logger.Log;
import cn.dawnstring.simweb.server.PluginJettyServer;
import jakarta.servlet.Filter;
import jakarta.servlet.Servlet;

import java.io.File;
import java.util.Map;

public class PluginContextImpl implements PluginContext
{
    private final String pluginName;
    private final File dataFolder;
    private final Map<String, Object> config;
    private final PluginJettyServer server;
    private final Log log;

    public PluginContextImpl(String pluginName, File dataFolder, Map<String, Object> config, PluginJettyServer server, Log log)
    {
        this.pluginName = pluginName;
        this.dataFolder = dataFolder;
        this.config = config;
        this.server = server;
        this.log = log;
    }

    @Override
    public String getPluginName()
    {
        return pluginName;
    }

    @Override
    public File getDataFolder()
    {
        return dataFolder;
    }

    @Override
    public Map<String, Object> getConfig()
    {
        return config;
    }

    @Override
    public void addServlet(String pathSpec, Servlet servlet)
    {
        server.addServlet(pathSpec, servlet);
    }

    @Override
    public void addFilter(String pathSpec, Filter filter)
    {
        server.addFilter(pathSpec, filter);
    }

    @Override
    public void addStaticResourcePath(String pathSpec, String resourceBase)
    {
        server.addStaticResourcePath(pathSpec, resourceBase);
    }

    @Override
    public void log(String message)
    {
        log.info("[" + pluginName + "] " + message);
    }

    @Override
    public void log(String message, Throwable throwable)
    {
        log.error("[" + pluginName + "] " + message, throwable);
    }
}
