import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;


public class Main {

    int port = 8477;
    
    public static void printIntro() {
        System.out.println("\033[H\033[2J");
        System.out.println("Welcome to DATADRAGON");
        System.out.println("Version 1.0.0- Latest as of 12-14-2026");
        System.out.println("For list of commands, type 'help'");
        System.out.println("Listening on http://localhost:8080");
    }

    public static void printCommands() {
        System.out.println("Console Commands:\n");
        System.out.println("reload");
        System.out.println("open");
        System.out.println("path");
        System.out.println("league");
        System.out.println("port");
    }

    public static List<String> getCMDElements(String request) {
        List<String> result = new ArrayList<>();
        for (String part : request.split(" ")) {
            if (!part.isEmpty()) result.add(part);
        }
        return result;
    }

    public static String processCommand(String x) {
        List<String> elements = getCMDElements(x);


        return "";
    }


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

        boolean isRunning = true;




        //CONSOLE

        printIntro();

        while (isRunning) {
            // keep the server running
            System.in.read();
        }
    }
}