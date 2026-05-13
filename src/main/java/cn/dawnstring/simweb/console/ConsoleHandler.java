package cn.dawnstring.simweb.console;

import cn.dawnstring.simweb.SimWeb;
import cn.dawnstring.simweb.plugin.PluginManager;
import cn.dawnstring.simweb.plugin.PluginManager.ManagedPlugin;

import java.util.List;
import java.util.Scanner;

public class ConsoleHandler
{
    private final SimWeb simweb;
    private final PluginManager pluginManager;
    private volatile boolean running = true;

    public ConsoleHandler(SimWeb simweb)
    {
        this.simweb = simweb;
        this.pluginManager = simweb.getPluginManager();
    }

    public void start()
    {
        printBanner();
        printHelp();
        Scanner scanner = new Scanner(System.in);

        while (running)
        {
            System.out.print("SimWeb> ");
            String input;
            try
            {
                input = scanner.nextLine().trim();
            }
            catch (Exception e)
            {
                break;
            }

            if (input.isEmpty())
            {
                continue;
            }

            String[] parts = input.split("\\s+", 2);
            String command = parts[0].toLowerCase();
            String argument = parts.length > 1 ? parts[1] : null;

            dispatch(command, argument);
        }

        scanner.close();
    }

    private void dispatch(String command, String argument)
    {
        switch (command)
        {
            case "help":
            case "?":
                printHelp();
                break;

            case "plugins":
            case "list":
                listPlugins();
                break;

            case "load":
                if (argument == null || argument.isEmpty())
                {
                    System.out.println("Usage: load <plugin-name>");
                }
                else
                {
                    pluginManager.loadPlugin(argument);
                }
                break;

            case "unload":
                if (argument == null || argument.isEmpty())
                {
                    System.out.println("Usage: unload <plugin-name>");
                }
                else
                {
                    pluginManager.unloadPlugin(argument);
                }
                break;

            case "reload":
                if (argument == null || argument.isEmpty())
                {
                    System.out.println("Usage: reload <plugin-name>");
                }
                else
                {
                    pluginManager.reloadPlugin(argument);
                }
                break;

            case "info":
                printInfo();
                break;

            case "cls":
            case "clear":
                clearScreen();
                break;

            case "shutdown":
            case "stop":
            case "exit":
            case "quit":
                doShutdown();
                break;

            default:
                System.out.println("Unknown command: " + command);
                System.out.println("Type 'help' or '?' to see available commands");
                break;
        }
    }

    private void printBanner()
    {
        System.out.println();
        System.out.println("  ╔═══════════════════════════════════╗");
        System.out.println("  ║        SimWeb v" + SimWeb.VERSION + " (Build " + SimWeb.BUILD + ")       ║");
        System.out.println("  ║     Modular Lightweight Server     ║");
        System.out.println("  ╚═══════════════════════════════════╝");
        System.out.println();
    }

    private void printHelp()
    {
        System.out.println("  Available commands:");
        System.out.println("  ───────────────────────────────────────────");
        System.out.println("    help, ?             Show this help");
        System.out.println("    plugins, list       List all active plugins");
        System.out.println("    load <name>         Load and enable a plugin");
        System.out.println("    unload <name>       Disable and unload a plugin");
        System.out.println("    reload <name>       Reload a plugin");
        System.out.println("    info                Show system information");
        System.out.println("    cls, clear          Clear the screen");
        System.out.println("    shutdown, exit      Gracefully shut down the server");
        System.out.println();
    }

    private void listPlugins()
    {
        List<ManagedPlugin> active = pluginManager.getActivePlugins();

        if (active.isEmpty())
        {
            System.out.println("  No plugins are currently active.");
            System.out.println("  Use 'load <name>' to load a plugin from the plugins/ directory.");
            System.out.println();
            return;
        }

        System.out.println("  Active plugins (" + active.size() + "):");
        System.out.println("  ───────────────────────────────────────────");
        System.out.printf("  %-16s %-8s %-6s %-20s%n", "Name", "Version", "Port", "Description");
        System.out.println("  " + "-".repeat(56));

        for (ManagedPlugin mp : active)
        {
            System.out.printf("  %-16s %-8s %-6d %-20s%n",
                    mp.getUnit().getMeta().getName(),
                    mp.getUnit().getMeta().getVersion(),
                    mp.getServer().getPort(),
                    mp.getUnit().getMeta().getDescription()
            );
        }
        System.out.println();
    }

    private void printInfo()
    {
        long uptime = (System.currentTimeMillis() - simweb.getStartTime()) / 1000;
        long hours = uptime / 3600;
        long minutes = (uptime % 3600) / 60;
        long seconds = uptime % 60;

        System.out.println("  System Information:");
        System.out.println("  ───────────────────────────────────────────");
        System.out.println("    Version    : SimWeb v" + SimWeb.VERSION);
        System.out.println("    Build      : " + SimWeb.BUILD);
        System.out.println("    Uptime     : " + hours + "h " + minutes + "m " + seconds + "s");
        System.out.println("    Java       : " + System.getProperty("java.version"));
        System.out.println("    OS         : " + System.getProperty("os.name"));
        System.out.println("    Processors : " + Runtime.getRuntime().availableProcessors());
        System.out.println("    Memory     : " + (Runtime.getRuntime().totalMemory() / 1024 / 1024)
                + "MB / " + (Runtime.getRuntime().maxMemory() / 1024 / 1024) + "MB (max)");
        System.out.println("    Plugins    : " + pluginManager.getActiveCount() + " active");
        System.out.println();
    }

    private void clearScreen()
    {
        try
        {
            if (System.getProperty("os.name").contains("Windows"))
            {
                new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
            }
            else
            {
                System.out.print("\033[H\033[2J");
                System.out.flush();
            }
        }
        catch (Exception e)
        {
            for (int i = 0; i < 50; i++) System.out.println();
        }
    }

    private void doShutdown()
    {
        running = false;
        simweb.shutdown();
    }

    public void stop()
    {
        running = false;
    }
}
