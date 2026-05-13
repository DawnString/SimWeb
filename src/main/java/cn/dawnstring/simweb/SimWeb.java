package cn.dawnstring.simweb;

import cn.dawnstring.simweb.config.Config;
import cn.dawnstring.simweb.console.ConsoleHandler;
import cn.dawnstring.simweb.logger.Log;
import cn.dawnstring.simweb.plugin.PluginManager;

import java.io.File;

public class SimWeb
{
    public static final String VERSION = "1.0.0";
    public static final String BUILD = "20260513";

    private final Config config;
    private final Log log;
    private final PluginManager pluginManager;
    private final ConsoleHandler console;
    private long startTime;

    public SimWeb()
    {
        this.config = new Config();
        String logDir = config.getLogDir();
        this.log = new Log(logDir);
        this.pluginManager = new PluginManager(new File(config.getPluginsDir()), log);
        this.console = new ConsoleHandler(this);
    }

    public void start()
    {
        startTime = System.currentTimeMillis();

        log.info("========================================");
        log.info("  SimWeb v" + VERSION + " (Build " + BUILD + ")");
        log.info("========================================");

        log.info("Initializing core config...");
        if (!config.init())
        {
            log.warning("Core config initialization issue");
        }

        log.info("Loading plugins...");
        pluginManager.loadAndEnableAll();

        long elapsed = System.currentTimeMillis() - startTime;
        log.info("SimWeb started in " + elapsed + "ms");
        log.info(pluginManager.getActiveCount() + " plugin(s) active");

        Runtime.getRuntime().addShutdownHook(new Thread(this::shutdown));

        console.start();
    }

    public void shutdown()
    {
        log.info("Shutting down SimWeb...");
        console.stop();
        pluginManager.disableAll();
        log.info("SimWeb shutdown complete");
        log.close();
    }

    public long getStartTime()
    {
        return startTime;
    }

    public Config getConfig()
    {
        return config;
    }

    public Log getLog()
    {
        return log;
    }

    public PluginManager getPluginManager()
    {
        return pluginManager;
    }
}
