import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;


public class Main {
    public static void main(String[] args) throws IOException {
        ServerManager sm = new ServerManager();

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // "/" matches every path; the path is passed to createResponse

        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();   // "/team/drxl/5"

            System.out.println(path);

            String body = sm.createResponse(path);
            

            int status = body.equals("ERROR") ? 400 : 200;

            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            if (bytes.length == 0) {
                exchange.sendResponseHeaders(status, -1);   // no body
            } else {
                exchange.sendResponseHeaders(status, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            }
            exchange.close();
        });

        


        sm.createJSONFile();

        server.start();
        System.out.println("Listening on http://localhost:8080");
    }
}