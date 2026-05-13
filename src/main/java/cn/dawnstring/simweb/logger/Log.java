package cn.dawnstring.simweb.logger;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

public class Log
{
    private final String logDir;
    private PrintWriter fileWriter;
    private boolean fileLogging = false;

    public Log(String logDir)
    {
        this.logDir = logDir;
        initFileLogging();
    }

    private void initFileLogging()
    {
        try
        {
            java.io.File dir = new java.io.File(logDir);
            if (!dir.exists())
            {
                dir.mkdirs();
            }
            String fileName = logDir + java.io.File.separator
                    + new SimpleDateFormat("yyyy-MM-dd").format(new Date()) + ".log";
            fileWriter = new PrintWriter(new FileWriter(fileName, true), true);
            fileLogging = true;
        }
        catch (IOException e)
        {
            System.err.println("Failed to initialize file logging: " + e.getMessage());
        }
    }

    public void info(String message)
    {
        log("INFO", message);
    }

    public void warning(String message)
    {
        log("WARN", message);
    }

    public void error(String message)
    {
        log("ERROR", message);
    }

    public void error(String message, Throwable throwable)
    {
        log("ERROR", message + " - " + throwableToString(throwable));
    }

    private void log(String level, String message)
    {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String formatted = "[" + timestamp + "] [" + level + "] " + message;

        System.out.println(formatted);

        if (fileLogging && fileWriter != null)
        {
            fileWriter.println(formatted);
        }
    }

    private String throwableToString(Throwable throwable)
    {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        throwable.printStackTrace(pw);
        return sw.toString();
    }

    public void close()
    {
        if (fileWriter != null)
        {
            fileWriter.close();
        }
    }
}
