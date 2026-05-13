package cn.dawnstring.simweb.config;

import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

public class Config
{
    private final File configFile = new File("simweb.yml");
    private final Map<String, Object> configData = new LinkedHashMap<>();

    public Config()
    {
        configData.put("logDir", "logs");
        configData.put("pluginsDir", "plugins");
    }

    @SuppressWarnings("unchecked")
    public boolean init()
    {
        if (configFile.exists())
        {
            try (InputStream input = new FileInputStream(configFile))
            {
                Yaml yaml = new Yaml();
                Map<String, Object> loaded = yaml.load(input);
                if (loaded != null)
                {
                    configData.putAll(loaded);
                }
                return true;
            }
            catch (IOException e)
            {
                System.err.println("Failed to read config: " + e.getMessage());
                return false;
            }
        }
        else
        {
            return writeDefaultConfig();
        }
    }

    private boolean writeDefaultConfig()
    {
        Yaml yaml = new Yaml();
        Map<String, Object> defaults = new LinkedHashMap<>();
        defaults.put("logDir", "logs");
        defaults.put("pluginsDir", "plugins");

        try (FileWriter writer = new FileWriter(configFile))
        {
            yaml.dump(defaults, writer);
            return true;
        }
        catch (IOException e)
        {
            System.err.println("Failed to write default config: " + e.getMessage());
            return false;
        }
    }

    public String getLogDir()
    {
        return (String) configData.getOrDefault("logDir", "logs");
    }

    public String getPluginsDir()
    {
        return (String) configData.getOrDefault("pluginsDir", "plugins");
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String key, T defaultValue)
    {
        Object value = configData.get(key);
        return value != null ? (T) value : defaultValue;
    }
}
