package cn.dawnstring.simweb.api;

public interface SimPlugin
{
    void onLoad(PluginContext context);

    void onEnable(PluginContext context);

    void onDisable(PluginContext context);
}
