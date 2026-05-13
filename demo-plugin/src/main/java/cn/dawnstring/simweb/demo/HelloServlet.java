package cn.dawnstring.simweb.demo;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class HelloServlet extends HttpServlet
{
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException
    {
        resp.setContentType("application/json;charset=utf-8");
        resp.setStatus(200);
        resp.getWriter().write("{\"message\":\"Hello from SimWeb Demo Plugin!\",\"status\":\"ok\"}");
    }
}
