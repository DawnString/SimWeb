package cn.dawnstring.simweb.demo;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

public class InfoServlet extends HttpServlet
{
    private final Map<String, Object> config;

    public InfoServlet(Map<String, Object> config)
    {
        this.config = config;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException
    {
        resp.setContentType("application/json;charset=utf-8");
        resp.setStatus(200);

        StringBuilder json = new StringBuilder();
        json.append("{");
        json.append("\"plugin\":\"demo\",");
        json.append("\"config\":{");
        if (config != null)
        {
            boolean first = true;
            for (Map.Entry<String, Object> entry : config.entrySet())
            {
                if (!first) json.append(",");
                json.append("\"").append(entry.getKey()).append("\":\"")
                        .append(entry.getValue()).append("\"");
                first = false;
            }
        }
        json.append("}");
        json.append("}");

        resp.getWriter().write(json.toString());
    }
}
