import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;
import org.w3c.dom.Document;
import org.xml.sax.SAXException;
import java.util.HashMap;
import java.util.Map;



public class  ServerManager {

    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final ObjectMapper mapper = new ObjectMapper();

    private String DACFilePath;      // DAC data
    private String PlayersFilePath;  // players data
    private String StylesFilePath;   // styles data
    private String TeamsFilePath;    // teams data
    private String StaticJSONFilePath;  // static JSON data
    private String LiveJSONFilePath;
    private String FieldMapsFilePath;
    private Document doc;            // parsed DAC XML document
    private final String scoresUrl;        // ESPN scoreboard
    private String standingsUrl;           // ESPN standings
    private String localStaticFilePath;    // local custom data
    private final List<String> logoCache = new ArrayList<>(); // logos needed for active broadcast

    private final Map<String, JsonNode> teamsMap = new HashMap<>();
    private final Map<String, JsonNode> jsonPathMap = new HashMap<>();
    private final Map<String, JsonNode> stylesMap = new HashMap<>();
    private final Map<String, String> statAbbreviations = new HashMap<>();

    public ServerManager() {
        scoresUrl = "https://site.api.espn.com/apis/site/v2/sports/basketball/mens-college-basketball/scoreboard";
        downloadScoreboard();
        DACFilePath = "C:\\dev\\DragonsData\\DragonData\\bball.xml";
        PlayersFilePath = "C:\\dev\\DragonsData\\DragonData\\players_women.csv";
        StylesFilePath = "C:\\dev\\DragonsData\\DragonData\\styles.csv";
        TeamsFilePath = "C:\\dev\\DragonsData\\DragonData\\team_info.csv";
        StaticJSONFilePath = "C:\\dev\\DragonsData\\DragonData\\team_static.json";
        LiveJSONFilePath = "C:\\dev\\DragonsData\\DragonData\\data.json";
        FieldMapsFilePath = "C:\\dev\\DragonsData\\DragonData\\fieldmaps.json";
        parseDACXMLFile();
        assembleStaticJSONFile("C:\\dev\\DragonsData\\DragonData\\team_static.json");


        // DEBUG


        try {
            mapTeams();
            System.out.println(getTeam("ABBA"));
        } catch (IOException e) {
            System.err.println("ERROR: could not initialize JSON mappings: " + e.getMessage());
        }


        System.out.println("YOOOOOOO");
        System.out.println(getPlayerStat(doc, "Drexel", "3", "fgm"));   // 4



    }

    // ---------------------------------------------------------------------
    // Downloads
    // ---------------------------------------------------------------------

    // Replaces the Qt reply handler: saves the response body to a file
    private void saveToFile(byte[] data, String filename) {
        try {
            Files.write(Path.of(filename), data);
            System.out.println("Saved " + data.length + " bytes to " + filename);
        } catch (IOException e) {
            System.err.println("Could not write " + filename + ": " + e.getMessage());
        }
    }

    private void download(String url, String filename) {
        if (url == null) return;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).GET().build();
            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() == 200) {
                saveToFile(response.body(), filename);
            } else {
                System.err.println("Download of " + url + " failed with status " + response.statusCode());
            }
        } catch (IOException e) {
            System.err.println("Download failed: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // download scoreboard from ESPN
    private void downloadScoreboard() {
        download(scoresUrl, "scoreboard.json");
    }

    // download standings from ESPN
    private void downloadStandings() {
        download(standingsUrl, "standings.json");
    }

    



    private void downloadLogos() { }
    private void downloadHeadshots(List<String> teams) { }
    private void downloadDAC() { }
    private void downloadStaticInfo() { }
    private void parseGameXMLFile() { }

    // ---------------------------------------------------------------------
    // Request handling
    // ---------------------------------------------------------------------

    // returns a list containing a string for each part of the request
    public List<String> getRequestElements(String request) {
        List<String> result = new ArrayList<>();
        for (String part : request.split("/")) {
            if (!part.isEmpty()) result.add(part);
        }
        return result;
    }

    // check if a string is an int
    private static boolean isInt(String str) {
        try {
            Integer.parseInt(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }


    private static boolean isValidTeam() {

        return false;
    }

    // master function that processes the GET request and returns a string
    public String createResponse(String request) {
        String value = getJsonValue(request);
        return value == null ? "ERROR" : value;
    }


    //---------------------------------------------------------------------
    // XML and CSV Readers
    //---------------------------------------------------------------------


    

    /**
     * Looks up one stat for one player.
     * Example: getPlayerStat(doc, "Drexel", "10", "fgm") -> 6
     */
    public static String getPlayerStat(Document doc, String teamId, String num, String stat) {
        teamId = teamId.trim();
        num = num.trim();
        String value = "";
        try {
            XPath xpath = XPathFactory.newInstance().newXPath();
            String expr = String.format(
                    "/bbgame/team[@id='%s']/player[@uni='%s']/stats/@%s", teamId, num, stat);
            value = xpath.evaluate(expr, doc);
            if (value.isBlank()) {
                value = "error";
                //System.out.println(doc.getDocumentElement().getNodeName()); // should print bbgame
                //System.out.println("Player stat not found: team=" + teamId + ", num=" + num + ", stat=" + stat);    
            } else {
                //System.out.println("Player stat FOUND: team=" + teamId + ", num=" + num + ", stat=" + stat + " = " + value);
            }
            return value;
        } catch (XPathExpressionException e) {
            throw new IllegalStateException("Bad XPath for " + teamId + " #" + num + " " + stat, e);
        }
    }

    public static String getTeamStat(Document doc, String teamId, String stat) {
        teamId = teamId.trim();
        String value = "";
        try {
            XPath xpath = XPathFactory.newInstance().newXPath();
            String expr = String.format(
                    "/bbgame/team[@id='%s']/totals/stats/@%s", teamId, stat);
            value = xpath.evaluate(expr, doc);
            if (value.isBlank()) {
                value = "error";
                System.out.println("Team stat not found: team=" + teamId + ", stat=" + stat);
            } else {
                System.out.println("Team stat FOUND: team=" + teamId + ", stat=" + stat + " = " + value);
            }
            return value;
        } catch (XPathExpressionException e) {
            throw new IllegalStateException("Bad XPath for " + teamId + " " + stat, e);
        }
    }

    private void parseDACXMLFile() {
        try {
            DocumentBuilder builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
            doc = builder.parse(new File(DACFilePath));
            doc.getDocumentElement().normalize();
        } catch (FileNotFoundException e) {
            System.err.println("DAC file not found: " + DACFilePath);
            doc = null;
        } catch (ParserConfigurationException | SAXException | IOException e) {
            System.err.println("Could not parse " + DACFilePath + ": " + e.getMessage());
            doc = null;
        }
    }


    // Splits one CSV line on commas, respecting "quoted, fields" and "" escaped quotes
    private static List<String> splitCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');   // escaped quote
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                fields.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        fields.add(current.toString().trim());
        return fields;
    }

        // Converts one CSV data row (1 = first row after the header) into an ObjectNode
    public ObjectNode csvRowToJsonObject(String csvPath, int rowNumber) {
        ObjectNode row = mapper.createObjectNode();

        try {
            List<String> lines = Files.readAllLines(Path.of(csvPath));
            if (rowNumber < 1 || rowNumber >= lines.size()) {
                System.err.println("Row " + rowNumber + " not found in " + csvPath);
                return row;
            }

            List<String> headers = splitCsvLine(lines.get(0));
            List<String> values = splitCsvLine(lines.get(rowNumber));

            for (int c = 0; c < headers.size(); c++) {
                row.put(headers.get(c), c < values.size() ? values.get(c) : "");
            }
        } catch (NoSuchFileException e) {
            System.err.println("CSV file not found: " + csvPath);
        } catch (IOException e) {
            System.err.println("Could not read " + csvPath + ": " + e.getMessage());
        }

        return row;   // empty object if anything went wrong
    }

    // creates JSON file for static info of teams
    private void assembleStaticJSONFile(String path) {
        ObjectNode root = mapper.createObjectNode();

        ArrayNode teams = mapper.createArrayNode();



        try (BufferedReader br = new BufferedReader(new FileReader(TeamsFilePath))) {
            String line;
            boolean isHeader = true;


            // START LOOP
            while ((line = br.readLine()) != null) {
                if (isHeader) {          // skip the header row
                    isHeader = false;
                    continue;
                }
                String[] fields = line.split(",", -1);  // -1 keeps trailing empty fields
                System.out.println(fields[0] + " | " + fields[1]);

                // create a JSON object for this row
                ObjectNode team = mapper.createObjectNode();
                ObjectNode info = mapper.createObjectNode();
                info.put("Abbv", fields[0]);
                info.put("School", fields[1]);
                info.put("Name", fields[2]);
                info.put("City", fields[3]);
                info.put("Conference", fields[4]);
                info.put("Website", fields[5]);
                team.set("info", info);



                // add styles for this team
                ArrayNode teamStyles = mapper.createArrayNode();
                try (BufferedReader br2 = new BufferedReader(new FileReader(StylesFilePath))) {
                    String lineSTYLES;
                    boolean isHeaderSTYLES = true;

                    while ((lineSTYLES = br2.readLine()) != null) {
                        if (isHeaderSTYLES) {          // skip the header row
                            isHeaderSTYLES = false;
                            continue;
                        }
                        String[] fieldsSTYLES = lineSTYLES.split(",", -1);  // -1 keeps trailing empty fields
                        if (!(fieldsSTYLES[0].equals(fields[0]))) {
                            continue;  // skip styles that don't match this team
                        }
                        System.out.println(fieldsSTYLES[0] + " | " + fieldsSTYLES[1]);

                        // create a JSON object for this style
                        ObjectNode style = mapper.createObjectNode();
                        style.put("StyleName", fieldsSTYLES[1]);
                        style.put("LogoPath", fieldsSTYLES[2]);
                        style.put("Color1", fieldsSTYLES[3]);
                        style.put("Color2", fieldsSTYLES[4]);
                        style.put("Color3", fieldsSTYLES[5]);
                        teamStyles.add(style);
                        
                    }
                    team.set("styles", teamStyles);
                } catch (IOException e) {
                    e.printStackTrace();
                }

                // add players for this team
                ArrayNode players = mapper.createArrayNode();
                try (BufferedReader br3 = new BufferedReader(new FileReader(PlayersFilePath))) {
                    String linePLAYERS;
                    boolean isHeaderPLAYERS = true;

                    while ((linePLAYERS = br3.readLine()) != null) {
                        if (isHeaderPLAYERS) {          // skip the header row
                            isHeaderPLAYERS = false;
                            continue;
                        }
                        String[] fieldsPLAYERS = linePLAYERS.split(",", -1);  // -1 keeps trailing empty fields
                        if (!(fieldsPLAYERS[0].equals(fields[0]))) {
                            continue;  // skip players that don't match this team
                        }
                        System.out.println(fieldsPLAYERS[0] + " | " + fieldsPLAYERS[1]);

                        // create a JSON object for this player
                        ObjectNode player = mapper.createObjectNode();
                        player.put("number", fieldsPLAYERS[1]);
                        player.put("name", fieldsPLAYERS[2]);
                        player.put("position", fieldsPLAYERS[3]);
                        player.put("height", fieldsPLAYERS[4]);
                        player.put("year", fieldsPLAYERS[5]);
                        player.put("hometown", fieldsPLAYERS[6]);
                        player.put("major", fieldsPLAYERS[7]);
                        player.put("headshotPath", fieldsPLAYERS[8]);
                        players.add(player);
                    }
                    team.set("players", players);
                } catch (IOException e) {
                    e.printStackTrace();
                }
                teams.add(team);
            }
            
        } catch (IOException e) {
            e.printStackTrace();
        }
        root.set("teams", teams);
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(new File(path), root);
        } catch (IOException e) {
            System.err.println("Could not write " + path + ": " + e.getMessage());
            return;
        }

        try {
            mapTeams();
        } catch (IOException e) {
            System.err.println("Could not refresh JSON mappings: " + e.getMessage());
        }
    }


    //---------------------------------------------------------------------
    // JSON readers 
    //---------------------------------------------------------------------

    // Fetches one item from a JSON file by JSON Pointer path, e.g. "/teams/0/players/1/name"
    public JsonNode getJsonItem(String jsonPath, String pointer) {
        try {
            JsonNode root = mapper.readTree(new File(jsonPath));
            JsonNode item = root.at(pointer);
            if (item.isMissingNode()) {
                System.err.println("Path " + pointer + " not found in " + jsonPath);
                return null;
            }
            return item;
        } catch (FileNotFoundException e) {
            System.err.println("JSON file not found: " + jsonPath);
        } catch (IOException e) {
            System.err.println("Could not read " + jsonPath + ": " + e.getMessage());
        }
        return null;
    }

    private void mapTeams() throws IOException {
        File liveFile = new File(LiveJSONFilePath);
        JsonNode root = mapper.readTree(liveFile);
        loadStatAbbreviations();
        teamsMap.clear();
        jsonPathMap.clear();
        stylesMap.clear();
        indexJsonNode(root, "");

        JsonNode teams = root.path("teams");
        if (!teams.isArray()) {
            throw new IOException("Expected an array at 'teams' in " + LiveJSONFilePath);
        }

        for (JsonNode team : teams) {
            // Values in your file have a leading space (e.g. " Drexel"), so trim
            String abbv = team.at("/info/Abbv").asText().trim().toUpperCase();
            if (abbv.isEmpty()) {
                continue;
            }
            teamsMap.put(abbv, team);
            indexJsonNode(team, abbv);
            indexTeamInfoAliases(team.path("info"), abbv);

            indexStatAliases(team.path("stats"), abbv);
            indexStatAliases(team.path("stats"), abbv + "/stats");

            JsonNode styles = team.path("styles");
            if (styles.isArray()) {
                for (JsonNode style : styles) {
                    String styleName = style.path("StyleName").asText().trim();
                    if (!styleName.isEmpty()) {
                        String stylePath = abbv + "/" + styleName;
                        stylesMap.put(stylePath, style);
                        indexJsonNode(style, stylePath);
                        indexJsonNode(style, abbv + "/styles/" + styleName);
                    }
                }
            }

            // Index players by their jersey number for paths such as DRXL/5/name.
            JsonNode players = team.path("players");
            if (players.isArray()) {
                for (JsonNode player : players) {
                    String playerNumber = player.path("number").asText().trim();
                    if (!playerNumber.isEmpty()) {
                        String playerPath = abbv + "/" + playerNumber;
                        indexJsonNode(player, playerPath);
                        indexStatAliases(player.path("stats"), playerPath);
                    }
                }
            }
        }
    }

    private void indexTeamInfoAliases(JsonNode info, String teamPath) {
        if (!info.isObject()) {
            return;
        }

        info.fields().forEachRemaining(entry -> {
            String fieldName = entry.getKey().toLowerCase(Locale.ROOT);
            JsonNode value = entry.getValue();
            if (value.isTextual()) {
                value = mapper.getNodeFactory().textNode(value.asText().trim());
            }
            indexJsonNode(value, teamPath + "/" + fieldName);
            indexJsonNode(value, teamPath + "/info/" + fieldName);
        });
    }

    private void indexStatAliases(JsonNode stats, String path) {
        if (!stats.isArray()) {
            return;
        }

        for (JsonNode stat : stats) {
            String abbreviation = statAbbreviations.get(stat.path("statname").asText());
            if (abbreviation != null) {
                indexJsonNode(stat, path + "/" + abbreviation);
            }
        }
    }

    private void loadStatAbbreviations() throws IOException {
        JsonNode mappings = mapper.readTree(new File(FieldMapsFilePath));
        if (mappings == null || !mappings.isObject()) {
            throw new IOException("Expected an object in " + FieldMapsFilePath);
        }

        statAbbreviations.clear();
        Iterator<Map.Entry<String, JsonNode>> entries = mappings.fields();
        while (entries.hasNext()) {
            Map.Entry<String, JsonNode> entry = entries.next();
            if (entry.getKey().isBlank()
                    || !entry.getValue().isTextual()
                    || entry.getValue().asText().isBlank()) {
                throw new IOException("Invalid stat mapping in " + FieldMapsFilePath
                        + " for '" + entry.getKey() + "'");
            }
            statAbbreviations.put(entry.getKey(), entry.getValue().asText());
        }
    }

    public JsonNode getTeam(String abbv) {
        return abbv == null ? null : teamsMap.get(abbv.trim().toUpperCase());
    }

    private void indexJsonNode(JsonNode node, String path) {
        if (!path.isEmpty()) {
            jsonPathMap.put(path, node);
        }

        if (node.isObject()) {
            node.fields().forEachRemaining(entry -> {
                String childPath = path.isEmpty()
                        ? entry.getKey()
                        : path + "/" + entry.getKey();
                indexJsonNode(entry.getValue(), childPath);
            });
        } else if (node.isArray()) {
            for (int i = 0; i < node.size(); i++) {
                String childPath = path.isEmpty()
                        ? Integer.toString(i)
                        : path + "/" + i;
                indexJsonNode(node.get(i), childPath);
            }
        }
    }

    public JsonNode getJsonItem(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }

        List<String> elements = getRequestElements(path);
        if (elements.isEmpty()) {
            return null;
        }

        String requestedPath = String.join("/", elements);
        JsonNode item = stylesMap.get(requestedPath);
        if (item == null) {
            item = jsonPathMap.get(requestedPath);
        }
        if (item != null) {
            return item;
        }

        elements.set(0, elements.get(0).toUpperCase());
        requestedPath = String.join("/", elements);
        item = stylesMap.get(requestedPath);
        return item == null ? jsonPathMap.get(requestedPath) : item;
    }

    public String getJsonValue(String path) {
        JsonNode item = getJsonItem(path);
        if (item == null) {
            return null;
        }
        return item.isValueNode() ? item.asText() : item.toString();
    }











    // ---------------------------------------------------------------------
    // JSON builders
    // ---------------------------------------------------------------------

    public ObjectNode createStatJSONObject(String statname, String statcode, String team, String player, boolean isPlayerStat) {
        ObjectNode stat = mapper.createObjectNode();
        stat.put("statname", statname);
        stat.put("game", isPlayerStat ? getPlayerStat(doc, team, player, statcode) : getTeamStat(doc, team, statcode));
        stat.put("season", "0");
        return stat;
    }

    public ArrayNode createPlayerStatsArray(String playernum, String team) {
        team = team.trim();
        playernum = playernum.trim();
        System.out.println("[" + team + "] [" + playernum + "]");
        ArrayNode stats = mapper.createArrayNode();
        stats.add(createStatJSONObject("Field Goals Made", "fgm", team, playernum, true));
        stats.add(createStatJSONObject("Field Goals Att", "fga", team, playernum, true));
        stats.add(createStatJSONObject("3-pt FG Made", "fgm3", team, playernum, true));
        stats.add(createStatJSONObject("3-pt FG Att", "fga3", team, playernum, true));
        stats.add(createStatJSONObject("Free Throws Made", "ftm", team, playernum, true));
        stats.add(createStatJSONObject("Free Throws Att", "fta", team, playernum, true));
        stats.add(createStatJSONObject("Total Points", "tp", team, playernum, true));
        stats.add(createStatJSONObject("Blocks", "blk", team, playernum, true));
        stats.add(createStatJSONObject("Steals", "stl", team, playernum, true));
        stats.add(createStatJSONObject("Assists", "ast", team, playernum, true));
        stats.add(createStatJSONObject("Minutes", "min", team, playernum, true));
        stats.add(createStatJSONObject("Sec", "sec", team, playernum, true));
        stats.add(createStatJSONObject("Personal Fouls", "pf", team, playernum, true));
        stats.add(createStatJSONObject("Technical Fouls", "tf", team, playernum, true));
        stats.add(createStatJSONObject("Offensive Rebounds", "oreb", team, playernum, true));
        stats.add(createStatJSONObject("Defensive Rebounds", "dreb", team, playernum, true));
        stats.add(createStatJSONObject("Total Rebounds", "treb", team, playernum, true));
        stats.add(createStatJSONObject("Turnovers", "to", team, playernum, true));
        stats.add(createStatJSONObject("DQ", "dq", team, playernum, true));
        return stats;
    }

    public ObjectNode createTeamJSONObject(JsonNode info, JsonNode styles, JsonNode players_info) {
        ObjectNode team = mapper.createObjectNode();
        team.set("info", info);
        team.set("styles", styles);
        //team.set("players", players);
        String teamname = info.get("School").asText();
        String playernum = "0";
        ArrayNode stats = mapper.createArrayNode();
        stats.add(createStatJSONObject("Field Goals Made", "fgm", teamname, playernum, false));
        stats.add(createStatJSONObject("Field Goals Att", "fga", teamname, playernum, false));
        stats.add(createStatJSONObject("3-pt FG Made", "fgm3", teamname, playernum, false));
        stats.add(createStatJSONObject("3-pt FG Att", "fga3", teamname, playernum, false));
        stats.add(createStatJSONObject("Free Throws Made", "ftm", teamname, playernum, false));
        stats.add(createStatJSONObject("Free Throws Att", "fta", teamname, playernum, false));
        stats.add(createStatJSONObject("Total Points", "tp", teamname, playernum, false));
        stats.add(createStatJSONObject("Blocks", "blk", teamname, playernum, false));
        stats.add(createStatJSONObject("Steals", "stl", teamname, playernum, false));
        stats.add(createStatJSONObject("Assists", "ast", teamname, playernum, false));
        stats.add(createStatJSONObject("Minutes", "min", teamname, playernum, false));
        stats.add(createStatJSONObject("Sec", "sec", teamname, playernum, false));
        stats.add(createStatJSONObject("Personal Fouls", "pf", teamname, playernum, false));
        stats.add(createStatJSONObject("Technical Fouls", "tf", teamname, playernum, false));
        stats.add(createStatJSONObject("Offensive Rebounds", "oreb", teamname, playernum, false));
        stats.add(createStatJSONObject("Defensive Rebounds", "dreb", teamname, playernum, false));
        stats.add(createStatJSONObject("Total Rebounds", "treb", teamname, playernum, false));
        stats.add(createStatJSONObject("Turnovers", "to", teamname, playernum, false));
        stats.add(createStatJSONObject("DQ", "dq", teamname, playernum, false));
        team.set("stats", stats);

        ArrayNode players = mapper.createArrayNode();
        for (JsonNode player : players_info) {
            ObjectNode playerObj = (ObjectNode) player;
            String playerNum = playerObj.get("number").asText();
            ArrayNode playerStats = createPlayerStatsArray(playerNum, teamname);
            playerObj.set("stats", playerStats);
            players.add(playerObj);
        }
        
        //players.add(createPlayerJSONObject(teamname, playernum));

        team.set("players", players);
        
        return team;
    }

    public void createJSONFile() {
        String path = LiveJSONFilePath;
        ObjectNode root = mapper.createObjectNode();
        ArrayNode teams = mapper.createArrayNode();


        try {
            JsonNode readroot = mapper.readTree(new File(StaticJSONFilePath));
            // START LOOP
            for (JsonNode team : readroot.get("teams")) {
                JsonNode info = team.get("info");
                JsonNode styles = team.get("styles");
                JsonNode players = team.get("players");
                teams.add(createTeamJSONObject(info, styles, players));
            }
        } catch (FileNotFoundException e) {
            System.err.println("JSON file not found: " + StaticJSONFilePath);
        } catch (IOException e) {
            System.err.println("Could not read " + StaticJSONFilePath + ": " + e.getMessage());
        }

        /**teams.add(createTeamJSONObject());
        teams.add(createTeamJSONObject());  
        teams.add(createTeamJSONObject());
        teams.add(createTeamJSONObject()); */ 
        root.set("teams", teams);

        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(new File(path), root);
        } catch (IOException e) {
            System.err.println("Could not write " + path + ": " + e.getMessage());
        }
    }
}