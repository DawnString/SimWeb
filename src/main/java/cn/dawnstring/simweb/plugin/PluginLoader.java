package cn.dawnstring.simweb.plugin;

import cn.dawnstring.simweb.logger.Log;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PluginLoader
{
    private final File pluginsDir;
    private final Log log;

    public PluginLoader(File pluginsDir, Log log)
    {
        this.pluginsDir = pluginsDir;
        this.log = log;
    }

    public List<PluginUnit> loadAll()
    {
        List<PluginUnit> result = new ArrayList<>();

        if (!pluginsDir.exists() || !pluginsDir.isDirectory())
        {
            log.info("Plugins directory does not exist: " + pluginsDir.getAbsolutePath());
            return result;
        }

        File[] subDirs = pluginsDir.listFiles(File::isDirectory);
        if (subDirs == null || subDirs.length == 0)
        {
            log.info("No plugin directories found in " + pluginsDir.getAbsolutePath());
            return result;
        }

        for (File dir : subDirs)
        {
            PluginUnit unit = loadPlugin(dir);
            if (unit != null)
            {
                result.add(unit);
            }
        }

        return result;
    }

    public PluginUnit loadByName(String name)
    {
        if (!pluginsDir.exists() || !pluginsDir.isDirectory())
        {
            log.info("Plugins directory does not exist: " + pluginsDir.getAbsolutePath());
            return null;
        }

        File dir = new File(pluginsDir, name);
        if (!dir.exists() || !dir.isDirectory())
        {
            log.warning("Plugin directory not found: " + name);
            return null;
        }

        return loadPlugin(dir);
    }

    @SuppressWarnings("unchecked")
    private PluginUnit loadPlugin(File dir)
    {
        File metaFile = new File(dir, "plugin.yml");
        if (!metaFile.exists())
        {
            log.warning("Skipping " + dir.getName() + ": no plugin.yml found");
            return null;
        }

        PluginMeta meta;
        try (InputStream input = new FileInputStream(metaFile))
        {
            Yaml yaml = new Yaml();
            Map<String, Object> raw = yaml.load(input);
            meta = new PluginMeta();
            meta.setName((String) raw.getOrDefault("name", dir.getName()));
            meta.setVersion((String) raw.getOrDefault("version", "1.0.0"));
            meta.setMain((String) raw.get("main"));
            meta.setPort((int) raw.getOrDefault("port", 0));
            meta.setDescription((String) raw.getOrDefault("description", ""));
        }
        catch (Exception e)
        {
            log.error("Failed to parse plugin.yml in " + dir.getName(), e);
            return null;
        }

        if (meta.getName() == null || meta.getName().isEmpty())
        {
            log.warning("Skipping " + dir.getName() + ": plugin name is empty");
            return null;
        }
        if (meta.getMain() == null || meta.getMain().isEmpty())
        {
            log.warning("Skipping " + dir.getName() + ": main class not specified");
            return null;
        }
        if (meta.getPort() <= 0)
        {
            log.warning("Skipping " + dir.getName() + ": invalid port " + meta.getPort());
            return null;
        }

        File configFile = new File(dir, "config.yml");
        Map<String, Object> config = null;
        if (configFile.exists())
        {
            try (InputStream input = new FileInputStream(configFile))
            {
                Yaml yaml = new Yaml();
                config = yaml.load(input);
            }
            catch (Exception e)
            {
                log.warning("Failed to load config.yml for " + meta.getName() + ": " + e.getMessage());
            }
        }

        List<URL> jarUrls = new ArrayList<>();
        File[] jars = dir.listFiles((f, name) -> name.endsWith(".jar"));
        if (jars != null)
        {
            for (File jar : jars)
            {
                try
                {
                    jarUrls.add(jar.toURI().toURL());
                }
                catch (Exception e)
                {
                    log.warning("Failed to load JAR " + jar.getName() + ": " + e.getMessage());
                }
            }
        }

        if (jarUrls.isEmpty())
        {
            log.warning("Skipping " + meta.getName() + ": no JAR files found in " + dir.getName());
            return null;
        }

        URLClassLoader classLoader = new URLClassLoader(
                jarUrls.toArray(new URL[0]),
                getClass().getClassLoader()
        );

        return new PluginUnit(meta, dir, config, classLoader);
    }

    public static class PluginUnit
    {
        private final PluginMeta meta;
        private final File directory;
        private final Map<String, Object> config;
        private final URLClassLoader classLoader;

        public PluginUnit(PluginMeta meta, File directory, Map<String, Object> config, URLClassLoader classLoader)
        {
            this.meta = meta;
            this.directory = directory;
            this.config = config;
            this.classLoader = classLoader;
        }

        public PluginMeta getMeta()
        {
            return meta;
        }

        public File getDirectory()
        {
            return directory;
        }

        public Map<String, Object> getConfig()
        {
            return config;
        }

        public URLClassLoader getClassLoader()
        {
            return classLoader;
        }
    }
}
