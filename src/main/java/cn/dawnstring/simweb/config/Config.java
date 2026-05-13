package cn.dawnstring.simweb.config;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Properties;

public class Config
{
    public File configFile = new File("config.conf");

    public boolean init() throws IOException
    {
        if (configFile.exists())
        {
            return true;
        }
        else
        {
            Properties pro = getDefaultConfig();
            boolean bool = configFile.createNewFile();
            OutputStream outputStream = new FileOutputStream(configFile);
            outputStream.write(pro.toString().getBytes());
            outputStream.flush();
            outputStream.close();

            return bool;
        }
    }

    private Properties getDefaultConfig()
    {
        Properties prop = new Properties();
        prop.put("logDir", "logs");

        return  prop;
    }
}
