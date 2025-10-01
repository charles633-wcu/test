package com.example;

import java.io.File;

import java.net.URI;

import java.net.http.HttpClient;

import java.net.http.HttpRequest;

import java.net.http.HttpResponse;

import java.sql.Connection;

import java.sql.DriverManager;

import java.sql.PreparedStatement;

import java.sql.ResultSet;

import java.sql.Statement;

import java.util.Scanner;

import org.json.JSONArray;

import org.json.JSONObject;




public class App {




// Database connection string

private static final String DB_URL = "jdbc:sqlite:weather.db";

private static final String DB_FILE_NAME = "weather.db";




// Internal variables for settings

private String email = "someone@company.com";

private double latitude = 39.8283;

private double longitude = -98.5795;




public static void main(String[] args) {

// Create an instance of the app to run it

new App().run();

}




/**

* Main application loop to handle user input.

*/

public void run() {

Scanner scanner = new Scanner(System.in);

while (true) {

System.out.printf("\nCurrent Settings: Lat=%.4f, Long=%.4f, Email=%s%n", latitude, longitude, email);

System.out.print("Enter command (Build, Load, Status, Dump, Set, Exit, Help): ");

String input = scanner.nextLine().trim().toLowerCase();

String[] parts = input.split("\\s+", 2);

String command = parts[0];




switch (command) {

case "build":

buildDatabase();

break;

case "load":

loadData();

break;

case "status":

showStatus();

break;

case "dump":

dumpData();

break;

case "set":

handleSetCommand(parts);

break;

case "exit":

System.out.println("Exiting program.");

scanner.close();

return;

case "help":

default:

displayHelp();

break;

}

}

}




/**

* Handles the 'Set' command to update internal variables.

*/

private void handleSetCommand(String[] parts) {

if (parts.length < 2) {

System.out.println("Error: 'set' command requires a parameter (e.g., 'set email user@example.com').");

return;

}

String[] args = parts[1].split("\\s+", 2);

if (args.length < 2) {

System.out.println("Error: 'set " + args[0] + "' requires a value.");

return;

}




String setting = args[0];

String value = args[1];




switch (setting) {

case "email":

this.email = value;

System.out.println("Success: Email updated to " + this.email);

break;

case "lat":

try {

this.latitude = Double.parseDouble(value);

System.out.printf("Success: Latitude updated to %.4f%n", this.latitude);

} catch (NumberFormatException e) {

System.out.println("Error: Invalid latitude value. Please enter a number.");

}

break;

case "long":

try {

this.longitude = Double.parseDouble(value);

System.out.printf("Success: Longitude updated to %.4f%n", this.longitude);

} catch (NumberFormatException e) {

System.out.println("Error: Invalid longitude value. Please enter a number.");

}

break;

default:

System.out.println("Error: Unknown setting '" + setting + "'. Use 'email', 'lat', or 'long'.");

break;

}

}




/**

* Displays the help message with all available commands.

*/

public void displayHelp() {

System.out.println("\nAvailable Commands:");

System.out.println(" Build - Creates the database and the required table.");

System.out.println(

" Load - Clears existing data and loads new data from the API using current settings.");

System.out.println(" Status - Checks the database status and reports the number of rows.");

System.out.println(" Dump - Displays all rows from the forecasts table.");

System.out

.println(" Set email ... - Sets the email for the API user agent (e.g., set email new@example.com).");

System.out.println(" Set lat ... - Sets the latitude for the API call (e.g., set lat 40.7128).");

System.out.println(" Set long ... - Sets the longitude for the API call (e.g., set long -74.0060).");

System.out.println(" Exit - Closes the application.");

System.out.println(" Help - Displays this help message.");

}




/**

* Handles the 'Build' command. Creates the database and table.

*/

public void buildDatabase() {

String sql = "CREATE TABLE IF NOT EXISTS forecasts (\n"

+ " id INTEGER PRIMARY KEY AUTOINCREMENT,\n"

+ " location_id TEXT NOT NULL,\n"

+ " period_number INTEGER NOT NULL,\n"

+ " name TEXT NOT NULL,\n"

+ " temperature INTEGER NOT NULL,\n"

+ " temperatureUnit TEXT NOT NULL,\n"

+ " windSpeed TEXT,\n"

+ " windDirection TEXT,\n"

+ " shortForecast TEXT,\n"

+ " detailedForecast TEXT,\n"

+ " UNIQUE(location_id, period_number)\n"

+ ");";




try (Connection conn = DriverManager.getConnection(DB_URL);

Statement stmt = conn.createStatement()) {

stmt.execute(sql);

System.out.println("Success: Database and table are ready.");

} catch (Exception e) {

System.out.println("Error: Could not build database. " + e.getMessage());

}

}




/**

* Handles the 'Load' command. Fetches API data and populates the table.

*/

public void loadData() {

if (!databaseExists()) {

System.out.println("Error: Database or table not found. Please run 'Build' first.");

return;

}




try (Connection conn = DriverManager.getConnection(DB_URL);

Statement stmt = conn.createStatement()) {

stmt.execute("DELETE FROM forecasts;");

System.out.println("Cleared existing data from forecasts table.");

} catch (Exception e) {

System.out.println("Error: Could not clear table. " + e.getMessage());

return;

}




fetchAndSaveForecasts();

}




/**

* Handles the 'Status' command. Displays row count or "No Database".

*/

public void showStatus() {

if (!databaseExists()) {

System.out.println("Status: No Database");

return;

}




String sql = "SELECT COUNT(*) AS row_count FROM forecasts;";

try (Connection conn = DriverManager.getConnection(DB_URL);

Statement stmt = conn.createStatement();

ResultSet rs = stmt.executeQuery(sql)) {




if (rs.next()) {

int count = rs.getInt("row_count");

System.out.println("Status: " + count + " rows in the forecasts table.");

}

} catch (Exception e) {

System.out.println("Error: Could not retrieve database status. " + e.getMessage());

}

}




/**

* Handles the 'Dump' command. Displays all data from the forecasts table.

*/

public void dumpData() {

if (!databaseExists()) {

System.out.println("Error: Database or table not found. Please run 'Build' and 'Load' first.");

return;

}




String sql = "SELECT period_number, name, temperature, temperatureUnit, windSpeed, shortForecast FROM forecasts ORDER BY period_number;";




try (Connection conn = DriverManager.getConnection(DB_URL);

Statement stmt = conn.createStatement();

ResultSet rs = stmt.executeQuery(sql)) {




System.out.println("\n--------------------------------- FORECAST DATA ---------------------------------");

System.out.printf("%-8s %-22s %-10s %-15s %s%n", "Period", "Name", "Temp", "Wind", "Forecast");

System.out.println("-----------------------------------------------------------------------------------");




boolean hasRows = false;

while (rs.next()) {

hasRows = true;

String temp = rs.getInt("temperature") + rs.getString("temperatureUnit");

System.out.printf("%-8d %-22s %-10s %-15s %s%n",

rs.getInt("period_number"),

rs.getString("name"),

temp,

rs.getString("windSpeed"),

rs.getString("shortForecast"));

}




if (!hasRows) {

System.out.println("No data found in the table. Use the 'Load' command to populate it.");

}

System.out.println("-----------------------------------------------------------------------------------");




} catch (Exception e) {

System.out.println("Error: Could not retrieve data from table. " + e.getMessage());

}

}




/**

* Checks if the database file exists.

*/

private boolean databaseExists() {

File dbFile = new File(DB_FILE_NAME);

return dbFile.exists();

}




/**

* Main logic to fetch data from the NWS API and save it to the database.

*/

public void fetchAndSaveForecasts() {

HttpClient client = HttpClient.newHttpClient();

String userAgent = String.format("NWSAPIJavaExample/1.0 (%s)", this.email);

String pointsUrlString = String.format("https://api.weather.gov/points/%.4f,%.4f", this.latitude,

this.longitude);




try {

System.out.println("Fetching data from API for " + pointsUrlString);

HttpRequest pointsRequest = HttpRequest.newBuilder().uri(URI.create(pointsUrlString))

.header("User-Agent", userAgent).build();

HttpResponse<String> pointsResponse = client.send(pointsRequest, HttpResponse.BodyHandlers.ofString());




if (pointsResponse.statusCode() != 200) {

System.out.println("Error: Received status " + pointsResponse.statusCode() + " from points endpoint.");

System.out.println("Response Body: " + pointsResponse.body());

return;

}




JSONObject pointsJson = new JSONObject(pointsResponse.body());




JSONObject properties = pointsJson.getJSONObject("properties");

String forecastUrlString = properties.getString("forecast");

String gridId = properties.getString("gridId");

int gridX = properties.getInt("gridX");

int gridY = properties.getInt("gridY");




HttpRequest forecastRequest = HttpRequest.newBuilder().uri(URI.create(forecastUrlString))

.header("User-Agent", userAgent).build();

HttpResponse<String> forecastResponse = client.send(forecastRequest, HttpResponse.BodyHandlers.ofString());

JSONObject forecastJson = new JSONObject(forecastResponse.body());




saveForecastData(forecastJson, gridId, gridX, gridY);




} catch (Exception e) {

System.out.println("Error during API fetch or data save: " + e.getMessage());

e.printStackTrace();

}

}




/**

* Parses the forecast JSON and inserts each period's data into the database.

*/

public void saveForecastData(JSONObject forecastJson, String gridId, int gridX, int gridY) {

String locationId = String.format("%s-%d-%d", gridId, gridX, gridY);

String sql = "INSERT OR REPLACE INTO forecasts(location_id, period_number, name, temperature, temperatureUnit, windSpeed, windDirection, shortForecast, detailedForecast) VALUES(?,?,?,?,?,?,?,?,?)";




try (Connection conn = DriverManager.getConnection(DB_URL);

PreparedStatement pstmt = conn.prepareStatement(sql)) {




JSONArray periods = forecastJson.getJSONObject("properties").getJSONArray("periods");

for (int i = 0; i < periods.length(); i++) {

JSONObject period = periods.getJSONObject(i);

pstmt.setString(1, locationId);

pstmt.setInt(2, period.getInt("number"));

pstmt.setString(3, period.getString("name"));

pstmt.setInt(4, period.getInt("temperature"));

pstmt.setString(5, period.getString("temperatureUnit"));

pstmt.setString(6, period.getString("windSpeed"));

pstmt.setString(7, period.getString("windDirection"));

pstmt.setString(8, period.getString("shortForecast"));

pstmt.setString(9, period.getString("detailedForecast"));

pstmt.addBatch();

}




int[] batchResult = pstmt.executeBatch();

System.out.println("Success: Loaded " + batchResult.length + " forecast records into the database.");




} catch (Exception e) {

System.out.println("Error saving forecast data: " + e.getMessage());

e.printStackTrace();

}

}

}

