package cn.dawnstring.simweb.server;

import cn.dawnstring.simweb.logger.Log;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import jakarta.servlet.Servlet;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.servlet.DefaultServlet;
import org.eclipse.jetty.servlet.FilterHolder;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;

import java.io.File;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;

public class PluginJettyServer
{
    private final String pluginName;
    private final int port;
    private final Log log;
    private Server server;

    private final Map<String, Servlet> servletRegistrations = new LinkedHashMap<>();
    private final Map<String, Filter> filterRegistrations = new LinkedHashMap<>();
    private final Map<String, String> staticResourcePaths = new LinkedHashMap<>();

    public PluginJettyServer(String pluginName, int port, Log log)
    {
        this.pluginName = pluginName;
        this.port = port;
        this.log = log;
    }

    public void addServlet(String pathSpec, Servlet servlet)
    {
        servletRegistrations.put(pathSpec, servlet);
    }

    public void addFilter(String pathSpec, Filter filter)
    {
        filterRegistrations.put(pathSpec, filter);
    }

    public void addStaticResourcePath(String pathSpec, String resourceBase)
    {
        staticResourcePaths.put(pathSpec, resourceBase);
    }

    public void start() throws Exception
    {
        server = new Server();

        ServerConnector connector = new ServerConnector(server);
        connector.setPort(port);
        server.addConnector(connector);

        ServletContextHandler context = new ServletContextHandler(ServletContextHandler.SESSIONS);
        context.setContextPath("/");
        context.setDisplayName(pluginName);

        for (Map.Entry<String, Servlet> entry : servletRegistrations.entrySet())
        {
            context.addServlet(new ServletHolder(entry.getValue()), entry.getKey());
            log.info("[" + pluginName + "] Register servlet: " + entry.getKey());
        }

        for (Map.Entry<String, Filter> entry : filterRegistrations.entrySet())
        {
            context.addFilter(new FilterHolder(entry.getValue()), entry.getKey(), EnumSet.of(DispatcherType.REQUEST));
            log.info("[" + pluginName + "] Register filter: " + entry.getKey());
        }

        for (Map.Entry<String, String> entry : staticResourcePaths.entrySet())
        {
            DefaultServlet staticServlet = new DefaultServlet();
            ServletHolder holder = new ServletHolder(staticServlet);
            holder.setInitParameter("resourceBase", entry.getValue());
            holder.setInitParameter("pathInfoOnly", "true");
            context.addServlet(holder, entry.getKey());
            log.info("[" + pluginName + "] Register static resource: " + entry.getKey() + " -> " + entry.getValue());
        }

        server.setHandler(context);
        server.start();

        log.info("[" + pluginName + "] Jetty server started on port " + port);
    }

    public void stop() throws Exception
    {
        if (server != null && server.isRunning())
        {
            server.stop();
            log.info("[" + pluginName + "] Jetty server stopped");
        }
    }

    public boolean isRunning()
    {
        return server != null && server.isRunning();
    }

    public int getPort()
    {
        return port;
    }
}
