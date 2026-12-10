package com.college.academic.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.awt.Desktop;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Serves the offline-first browser interface on loopback only. */
public final class LocalWebServer {
    private static final int PORT=8765;
    private final HttpServer server;
    public LocalWebServer() throws IOException { server=HttpServer.create(new InetSocketAddress("127.0.0.1",PORT),0);server.createContext("/",this::serve); }
    public void start() throws Exception {
        server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(4,r->{Thread t=new Thread(r,"sapms-local-http");t.setDaemon(true);return t;}));server.start();
        URI home=URI.create("http://127.0.0.1:"+PORT+"/");System.out.println("SAPMS is running locally at "+home+". Keep this window open while using it.");
        if(Desktop.isDesktopSupported())Desktop.getDesktop().browse(home);
        new java.util.concurrent.CountDownLatch(1).await();
    }
    private void serve(HttpExchange exchange) throws IOException {
        String requested=exchange.getRequestURI().getPath();if(requested.contains("..")||requested.contains("\\")){send(exchange,400,"text/plain; charset=utf-8","Bad request");return;}
        final String path=requested.equals("/")?"/index.html":requested;
        String resource="/web"+path;
        try(var stream=LocalWebServer.class.getResourceAsStream(resource)){
            if(stream==null){send(exchange,404,"text/plain; charset=utf-8","Not found");return;}
            byte[] data=stream.readAllBytes();String type=Map.of(".html","text/html; charset=utf-8",".js","text/javascript; charset=utf-8",".css","text/css; charset=utf-8",".webmanifest","application/manifest+json",".svg","image/svg+xml",".json","application/json").entrySet().stream().filter(e->path.endsWith(e.getKey())).map(Map.Entry::getValue).findFirst().orElse("application/octet-stream");
            exchange.getResponseHeaders().set("Content-Type",type);exchange.getResponseHeaders().set("X-Content-Type-Options","nosniff");exchange.getResponseHeaders().set("Cache-Control",path.equals("/sw.js")?"no-cache":"no-store");exchange.getResponseHeaders().set("Content-Security-Policy","default-src 'self'; style-src 'self'; script-src 'self'; img-src 'self' data:; connect-src 'self'; object-src 'none'; base-uri 'none'");exchange.sendResponseHeaders(200,data.length);exchange.getResponseBody().write(data);exchange.close();
        }
    }
    private static void send(HttpExchange x,int code,String type,String body)throws IOException{byte[] b=body.getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type",type);x.sendResponseHeaders(code,b.length);x.getResponseBody().write(b);x.close();}
}

