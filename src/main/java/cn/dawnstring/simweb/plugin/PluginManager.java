package cn.dawnstring.simweb.plugin;

import cn.dawnstring.simweb.api.PluginContext;
import cn.dawnstring.simweb.api.SimPlugin;
import cn.dawnstring.simweb.logger.Log;
import cn.dawnstring.simweb.plugin.PluginLoader.PluginUnit;
import cn.dawnstring.simweb.server.PluginJettyServer;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class PluginManager
{
    private final PluginLoader loader;
    private final Log log;
    private final List<ManagedPlugin> managedPlugins = new ArrayList<>();

    public PluginManager(File pluginsDir, Log log)
    {
        this.loader = new PluginLoader(pluginsDir, log);
        this.log = log;
    }

    public void loadAndEnableAll()
    {
        List<PluginUnit> units = loader.loadAll();

        if (units.isEmpty())
        {
            log.info("No plugins loaded");
            return;
        }

        log.info("Found " + units.size() + " plugin(s)");

        for (PluginUnit unit : units)
        {
            try
            {
                loadAndEnablePlugin(unit);
            }
            catch (Exception e)
            {
                log.error("Failed to enable plugin " + unit.getMeta().getName(), e);
            }
        }

        log.info("Plugin loading complete. " + getActiveCount() + " plugin(s) active");
    }

    private void loadAndEnablePlugin(PluginUnit unit) throws Exception
    {
        String name = unit.getMeta().getName();

        log.info("Loading plugin: " + name + " v" + unit.getMeta().getVersion());

        Class<?> mainClass = Class.forName(unit.getMeta().getMain(), true, unit.getClassLoader());
        SimPlugin plugin = (SimPlugin) mainClass.getDeclaredConstructor().newInstance();

        PluginJettyServer server = new PluginJettyServer(name, unit.getMeta().getPort(), log);

        PluginContext context = new PluginContextImpl(
                name,
                unit.getDirectory(),
                unit.getConfig(),
                server,
                log
        );

        plugin.onLoad(context);
        log.info("[" + name + "] Plugin loaded");

        plugin.onEnable(context);
        log.info("[" + name + "] Plugin enabled");

        server.start();

        managedPlugins.add(new ManagedPlugin(unit, plugin, server, context));
    }

    public void disableAll()
    {
        for (int i = managedPlugins.size() - 1; i >= 0; i--)
        {
            ManagedPlugin mp = managedPlugins.get(i);
            try
            {
                mp.server.stop();
                mp.plugin.onDisable(mp.context);
                log.info("[" + mp.unit.getMeta().getName() + "] Plugin disabled");
            }
            catch (Exception e)
            {
                log.error("Error disabling plugin " + mp.unit.getMeta().getName(), e);
            }
        }
        managedPlugins.clear();
    }

    public ManagedPlugin findPlugin(String name)
    {
        for (ManagedPlugin mp : managedPlugins)
        {
            if (mp.unit.getMeta().getName().equalsIgnoreCase(name))
            {
                return mp;
            }
        }
        return null;
    }

    public boolean loadPlugin(String name)
    {
        if (findPlugin(name) != null)
        {
            log.warning("Plugin '" + name + "' is already loaded");
            return false;
        }

        PluginUnit unit = loader.loadByName(name);
        if (unit == null)
        {
            return false;
        }

        try
        {
            loadAndEnablePlugin(unit);
            log.info("Plugin '" + name + "' loaded successfully on port " + unit.getMeta().getPort());
            return true;
        }
        catch (Exception e)
        {
            log.error("Failed to load plugin '" + name + "'", e);
            return false;
        }
    }

    public boolean unloadPlugin(String name)
    {
        ManagedPlugin mp = findPlugin(name);
        if (mp == null)
        {
            log.warning("Plugin '" + name + "' is not loaded");
            return false;
        }

        try
        {
            String pluginName = mp.unit.getMeta().getName();
            mp.server.stop();
            mp.plugin.onDisable(mp.context);
            managedPlugins.remove(mp);
            log.info("[" + pluginName + "] Plugin unloaded");
            return true;
        }
        catch (Exception e)
        {
            log.error("Failed to unload plugin '" + name + "'", e);
            return false;
        }
    }

    public boolean reloadPlugin(String name)
    {
        ManagedPlugin mp = findPlugin(name);
        if (mp == null)
        {
            log.warning("Plugin '" + name + "' is not loaded");
            return false;
        }

        String actualName = mp.unit.getMeta().getName();
        int oldPort = mp.unit.getMeta().getPort();

        if (unloadPlugin(actualName))
        {
            return loadPlugin(actualName);
        }
        return false;
    }

    public int getActiveCount()
    {
        return managedPlugins.size();
    }

    public List<ManagedPlugin> getActivePlugins()
    {
        return new ArrayList<>(managedPlugins);
    }

    public static class ManagedPlugin
    {
        private final PluginUnit unit;
        private final SimPlugin plugin;
        private final PluginJettyServer server;
        private final PluginContext context;

        public ManagedPlugin(PluginUnit unit, SimPlugin plugin, PluginJettyServer server, PluginContext context)
        {
            this.unit = unit;
            this.plugin = plugin;
            this.server = server;
            this.context = context;
        }

        public PluginUnit getUnit()
        {
            return unit;
        }

        public SimPlugin getPlugin()
        {
            return plugin;
        }

        public PluginJettyServer getServer()
        {
            return server;
        }

        public PluginContext getContext()
        {
            return context;
        }
    }
}
