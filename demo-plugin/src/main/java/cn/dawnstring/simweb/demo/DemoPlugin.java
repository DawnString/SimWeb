package cn.dawnstring.simweb.demo;

import cn.dawnstring.simweb.api.PluginContext;
import cn.dawnstring.simweb.api.SimPlugin;

public class DemoPlugin implements SimPlugin
{
    @Override
    public void onLoad(PluginContext context)
    {
        context.log("DemoPlugin loading...");
    }

    @Override
    public void onEnable(PluginContext context)
    {
        context.log("DemoPlugin enabling...");

        context.addServlet("/api/hello", new HelloServlet());

        context.addServlet("/api/info", new InfoServlet(context.getConfig()));

        String staticDir = context.getDataFolder().getAbsolutePath() + "/web";
        context.addStaticResourcePath("/*", staticDir);

        context.log("DemoPlugin enabled successfully");
        context.log("API endpoints:");
        context.log("  GET /api/hello");
        context.log("  GET /api/info");
        context.log("  Static: /* -> " + staticDir);
    }

    @Override
    public void onDisable(PluginContext context)
    {
        context.log("DemoPlugin disabled");
    }
}
