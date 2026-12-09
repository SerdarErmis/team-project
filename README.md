# Agriberg Terminal
## Team Information
### Team Members
- Iraoui Abdourahmane
- William Darko
- Dianna Chen Zhang
- Serdar Ermis
---
## Project Description
### Finance/Agriculture
Bloomberg-inspired desktop app allowing users to explore agricultural commodity prices, compare global crop production, and monitor weather conditions through interactive charts and dashboards.
---
## User Stories
### As a user, I want to search for commodities and manage a personal watchlist so I can follow the commodities I care about. (Dianna)
### As a user, I want to be able to see graph of a commodity’s historical prices over different time ranges so I can see both daily price changes and longer-term trends. (Dianna)
### As a user, I want Agriberg to retrieve historical prices for a selected commodity so I can see its latest available closing price and how it has changed over time. (Serdar)
### As a trader, I want to be able to backtest my strategies over the historical data, so that I can come up with a winning strategy. (Abdou)
### As a user, I want to compare historical crop production across different countries and years so I can understand where commodities have been produced. (William)
### As a user, I want to view historical weather data for different regions, including rainfall and temperature in order to identify conditions that can affect crop production. (Serdar)

---
## Use Cases

### 1. Search for Commodities and Manage a Personal Watchlist

**Primary actor:** User  
**Precondition:** The commodity catalog is available.  
**Trigger:** The user opens the Prices tab to find a commodity they want to follow.

**Main success scenario**

1. The user searches for a commodity by name or ticker, such as wheat or ZW.
2. The user selects a result and clicks **Add to Watchlist**.
3. Agriberg saves the commodity and changes the button to **In Watchlist**.
4. The user opens the **Watchlist** tab to see their saved commodities, along with each commodity’s latest available closing price, percentage change, and price trend.
5. The user can search within their watchlist or select a commodity and click **Remove from Watchlist**.

In **Weather**, search for a city, select a result, and click **Add to Watchlist**.
Under **Watchlist → Cities**, select a saved city and click **View weather** or **Remove city**.
Cities and commodity tickers persist together in `data/watchlist.csv`. Older ticker-only files are upgraded on the next save.

**Success outcome:** The watchlist reflects the user’s additions and removals and is available the next time they open Agriberg.

### 2. View a Commodity’s Historical Price Graph
 
**Primary actor:** User  
**Precondition:** Historical prices are available for the selected commodity.  
**Trigger:** The user selects a commodity in the Prices tab.

**Main success scenario**

1. The user selects a commodity, such as corn, from the search results.
2. Agriberg displays its latest available closing price and a candlestick graph. Each candle shows the opening, high, low, and closing prices for one trading day.
3. The user chooses a time range using the **1d**, **1w**, **1m**, or **1y** button.
4. Agriberg updates the graph to show the available trading days within that range.

**Success outcome:** The user can inspect a single day’s price movement or choose a longer range to see how the commodity’s price has changed over time.

### 3. Retrieve Historical Commodity Prices

**Primary actor:** User  
**External service:** Databento Historical API  
**Precondition:** Agriberg has a valid Databento API key, and Databento supports the selected commodity.  
**Trigger:** The user selects a commodity or time range that requires historical price data.

**Main success scenario**

1. Agriberg matches the selected commodity to its Databento symbol.
2. Agriberg requests daily price records for that symbol over the required date range.
3. Databento returns the available records. Agriberg reads each trading day’s opening, high, low, and closing prices.
4. Agriberg makes those records available to the Prices and Watchlist views. The most recent record supplies the latest available closing price.

**Success outcome:** The app can show the selected commodity’s price history and identify the closing price from the most recent available trading day.

### Backtest a Trading Strategy

**Primary actor:** Trader  
**External services:** Google Gemini API (reads the strategy), Databento Historical API (prices)  
**Precondition:** Agriberg has valid Gemini and Databento API keys.  
**Trigger:** The user types a strategy in the **Backtest** tab and presses **Send**.

**Main success scenario**

1. The user describes a strategy in plain language, such as "buy wheat when the 20-day average crosses above the 50-day, sell when it crosses back below, 5% stop loss".
2. Agriberg sends the message to Gemini, which turns it into entry rules, exit rules, an optional stop loss or take profit, a commodity, and a number of years.
3. Agriberg loads that commodity's daily prices for the requested period, plus extra earlier history so the indicators are already warmed up on the first day of the test.
4. Agriberg simulates the strategy day by day: the rules are checked after each close, and trades happen at the next day's open.
5. The bot replies with the rules it understood, any assumptions it made, and the results: total return, buy-and-hold return over the same period, maximum drawdown, number of trades, and win rate.

**Alternative scenarios**

- The request needs something Agriberg can't test (another indicator such as MACD, short selling, a commodity that isn't in the catalog), or isn't a strategy at all: the bot explains what it can test and gives an example.
- There isn't enough price history for the strategy's indicators: the bot says how many trading days it needs and how many are available.
- Gemini or Databento can't be reached, the free quota is used up, or a key is missing: the bot explains the problem instead of showing results. Temporary Gemini errors are retried automatically first.

**Success outcome:** The user sees how the strategy would have performed on past prices and how it compares with simply buying and holding.

**What the bot can test:** the closing price, SMA, EMA, and RSI; the comparisons *crosses above*, *crosses below*, *above*, and *below*; an optional stop loss and take profit; periods of 1 to 20 years. All entry rules must be true to buy; any exit rule sells.

**Simulation assumptions:** long only (buy, then sell); one unit per trade with gains reinvested; no fees; trades fill at the next day's open, so a stop loss can lose more than its percentage if prices gap; a trade still open on the last day is valued at that day's close. Prices are Databento's continuous front-month contract, which is not adjusted when contracts roll over.


### Explore Global Crop Production
Primary Actor: User<br>
Precondition: Production data is available for the selected crop and countries.<br>
Trigger: The user selects a crop in the production tab.<br>
Main Success Scenario:
1. User selects a crop, such as wheat.
2. System displays production statistics for different countries.
3. User selects countries and years to compare.
4. System updates the charts and country rankings.

Success Outcome: The user can compare crop production across countries and years.


### View Agricultural Weather Conditions

**Primary Actor:** Agricultural Commodities Analyst

**Precondition:** An internet connection is available, and the Open-Meteo APIs are accessible.

**Trigger:** The user opens the Weather tab to analyze historical weather conditions.

**Main Success Scenario:**

1. User searches for a city using the location search field.
2. System retrieves matching locations from the Open-Meteo Geocoding API.
3. User selects a city from the search results.
4. User selects a time range (1d, 1w, 1m, or 1y).
5. System retrieves historical weather observations for the selected location and time range.
6. User selects a weather indicator: temperature, rainfall, wind speed, or humidity.
7. System displays the corresponding historical weather data in an interactive chart.
8. User can change the indicator or time range to explore different weather trends.

**Alternative Scenarios:**
- If no matching location is found, the system informs the user.
- If the weather API request fails, the system displays an error message.

**Success Outcome:** The user can visualize and compare historical weather trends for a selected location, helping them analyze environmental conditions relevant to agricultural production.

(Add additional use cases as needed.)
---
## Minimal Viable Product (MVP)
| Team Member | MVP Use Case |
|-------------|--------------|
| Abdou | Backtest Strategy |
| William | View Crop Data |
| Serdar | View Weather |
| Dianna | Search Commodity |
---
## Entities

### Commodity
A commodity quote containing its ticker, price, and currency.

**Instance variables:** `String ticker`, `double price`, `String currency`.

**Relevant methods:** `getTicker()`, `getPrice()`, `getCurrency()`.

### CommodityDefinition
A commodity supported by Agriberg, including its identifying information and pricing unit.

**Instance variables:** `String id`, `String name`, `String category`, `String priceUnit`.

**Relevant methods:** `getId()`, `getName()`, `getCategory()`, `getPriceUnit()`.

### CommodityCatalog
A collection of supported commodities that allows users to retrieve commodity definitions by ID.

**Static variables:** `List<CommodityDefinition> COMMODITIES`, `Map<String, CommodityDefinition> BY_ID`.

**Relevant methods:** `getAll()`, `findById(String id)`.

### WatchlistEntry
An item saved to a personal watchlist, representing either a commodity or a geographic location.

**Instance variables:** `String ticker`, `WeatherLocation location`.

**Relevant methods:** `commodity(String ticker)`, `city(WeatherLocation location)`, `isCity()`, `getTicker()`, `getLocation()`, `equals(Object other)`, `hashCode()`.

### PriceBar
A single interval of historical commodity price data used to display candlestick graphs.

**Instance variables:** `Instant timestamp`, `double open`, `double high`, `double low`, `double close`, `long volume`.

**Relevant methods:** `getTimestamp()`, `getOpen()`, `getHigh()`, `getLow()`, `getClose()`, `getVolume()`.

### CommodityPriceSnapshot
A summary of a commodity's recent closing prices, used to calculate percentage changes and display price trends.

**Instance variables:** `String commodityId`, `double latestClose`, `double previousClose`, `Instant updatedAt`, `List<Double> recentCloses`.

**Relevant methods:** `getCommodityId()`, `getLatestClose()`, `getPreviousClose()`, `getChangePercent()`, `getUpdatedAt()`, `getRecentCloses()`.

### CommodityInfo
The agricultural production quantities of different countries for a given commodity and year.

**Instance variables:** `String commodityName`, `String year`, `Map<String, Double> productionByCountry`.

**Relevant methods:** `getCommodityName()`, `getYear()`, `getProductionByCountry()`.

### Strategy
A trading strategy containing the conditions and parameters used to perform a backtest.

**Instance variables:** `String ticker`, `List<Condition> entryConditions`, `List<Condition> exitConditions`, `Double stopLossPercent`, `Double takeProfitPercent`, `int years`, `List<String> assumptions`.

**Relevant methods:** `getTicker()`, `getEntryConditions()`, `getExitConditions()`, `getYears()`, `getAssumptions()`, `hasStopLoss()`, `hasTakeProfit()`, `getStopLossPercent()`, `getTakeProfitPercent()`.

### Condition
A trading rule that compares two operands to determine whether an entry or exit condition is satisfied.

**Instance variables:** `Operand left`, `Comparison comparison`, `Operand right`.

**Relevant methods:** `getLeft()`, `getComparison()`, `getRight()`, `toString()`, `equals(Object o)`, `hashCode()`.

### BacktestResult
The outcome of a trading strategy evaluated against historical commodity prices.

**Instance variables:** `LocalDate startDate`, `LocalDate endDate`, `double totalReturnPercent`, `double buyAndHoldReturnPercent`, `double maxDrawdownPercent`, `int numberOfTrades`, `int winningTrades`.

**Relevant methods:** `getStartDate()`, `getEndDate()`, `getTotalReturnPercent()`, `getBuyAndHoldReturnPercent()`, `getMaxDrawdownPercent()`, `getNumberOfTrades()`, `getWinningTrades()`, `getWinRatePercent()`, `beatsBuyAndHold()`.

### WeatherLocation
A geographic location used for historical weather analysis.

**Instance variables:** `String name`, `String country`, `double latitude`, `double longitude`, `ZoneId timeZone`.

**Relevant methods:** `getName()`, `getCountry()`, `getLatitude()`, `getLongitude()`, `getTimeZone()`.

### DailyWeather
A daily weather record containing temperature, precipitation, wind speed, and humidity measurements.

**Instance variables:** `LocalDate date`, `double maxTemperatureC`, `double minTemperatureC`, `double precipitationMm`, `double maxWindSpeedKmh`, `double meanRelativeHumidityPercent`.

**Relevant methods:** `getDate()`, `getMaxTemperatureC()`, `getMinTemperatureC()`, `getPrecipitationMm()`, `getMaxWindSpeedKmh()`, `getMeanRelativeHumidityPercent()`.

### HourlyWeather
An hourly weather record containing temperature, precipitation, wind speed, and humidity measurements.

**Instance variables:** `Instant timestamp`, `double temperatureC`, `double precipitationMm`, `double windSpeedKmh`, `double relativeHumidityPercent`.

**Relevant methods:** `getTimestamp()`, `getTemperatureC()`, `getPrecipitationMm()`, `getWindSpeedKmh()`, `getRelativeHumidityPercent()`.

### WeatherTimeRange (Enum)
The available time ranges for retrieving and displaying historical weather data.

**Enum constants:** `ONE_DAY`, `ONE_WEEK`, `ONE_MONTH`, `ONE_YEAR`.

**Instance variables:** `String label`, `int days`, `boolean hourly`.

**Relevant methods:** `getLabel()`, `getDays()`, `usesHourlyData()`, `fromLabel(String label)`.
### WeatherLocation
A geographic location used for historical weather analysis.

**Instance variables:** `String name`, `String country`, `double latitude`, `double longitude`, `ZoneId timeZone`.

**Relevant methods:** `getName()`, `getCountry()`, `getLatitude()`, `getLongitude()`, `getTimeZone()`.

### DailyWeather
Represents one day's historical weather observations.

**Instance variables:** `LocalDate date`, `double maxTemperatureC`, `double minTemperatureC`, `double precipitationMm`, `double maxWindSpeedKmh`, `double meanRelativeHumidityPercent`.

**Relevant methods:** `getDate()`, `getMaxTemperatureC()`, `getMinTemperatureC()`, `getPrecipitationMm()`, `getMaxWindSpeedKmh()`, `getMeanRelativeHumidityPercent()`.

### HourlyWeather
Represents one hour's historical weather observations.

**Instance variables:** `Instant timestamp`, `double temperatureC`, `double precipitationMm`, `double windSpeedKmh`, `double relativeHumidityPercent`.

**Relevant methods:** `getTimestamp()`, `getTemperatureC()`, `getPrecipitationMm()`, `getWindSpeedKmh()`, `getRelativeHumidityPercent()`.

### WeatherTimeRange (Enum)
Defines the supported historical time ranges: `ONE_DAY`, `ONE_WEEK`, `ONE_MONTH`, and `ONE_YEAR`.

**Instance variables:** `String label`, `int days`, `boolean hourly`.

**Relevant methods:** `getLabel()`, `getDays()`, `usesHourlyData()`, `fromLabel(String label)`.

---
## API Usage
**API Name:** Google Gemini API (model `gemini-3.5-flash-lite` by default)  
**Documentation:** https://ai.google.dev/gemini-api/docs  
**How it is used in the program:** The Backtest tab sends the user's strategy description, together with the instructions in `src/main/resources/prompts/strategy_prompt.txt`, to Gemini's `generateContent` endpoint and asks for a JSON answer. `StrategyJsonParser` turns that JSON into a `Strategy`. Gemini never sees prices and never calculates results: prices come from Databento, and the backtest runs locally with the ta4j library.

**Libraries used by the backtest:** ta4j 0.17 (indicators and trade simulation), org.json (reading Gemini's answer).

**API Name:** FAOSTAT API<br>
**Documentation:** https://www.fao.org/faostat/en/docs/redoc-static.html<br>
**How it is used in the program:**: It is used in the implementation `CommodityInfoDataAccessObject`, providing the historical production quantity for each available country and each available year given a specified crop. It is also used to populate the dropdowns in the Map tab to provide the possible list of crops and the respective years that can be inspected by the user.

**Libraries used by the map:** ControlsFX 11.2.2 was used to generate a clickable world map in the UI of the Map tab.

**API Name:** Databento Historical API  
**Documentation:** https://databento.com/docs  
**How it is used in the program:** The Prices, Watchlist, and Backtest tabs use Databento to retrieve historical agricultural commodity futures data, including wheat, corn, and soybeans. The application requests daily Open, High, Low, Close, and Volume (OHLCV) data from the `GLBX.MDP3` dataset using the `ohlcv-1d` schema. `DatabentoCommodityMarketDataAccessObject` retrieves the data, which is used to display historical price charts, calculate percentage price changes, and evaluate trading strategies in the Backtest tab.

**API Name:** Open-Meteo Geocoding API  
**Documentation:** https://open-meteo.com/en/docs/geocoding-api  
**How it is used in the program:** The Weather tab uses the Geocoding API to search for cities and retrieve their geographic coordinates and time zones. `OpenMeteoGeocodingDataAccessObject` handles these requests, allowing users to select a location for historical weather analysis.

**API Name:** Open-Meteo Historical Weather API  
**Documentation:** https://open-meteo.com/en/docs/historical-weather-api  
**How it is used in the program:** The Weather tab uses the Historical Weather API to retrieve hourly and daily weather data, including temperature, precipitation, wind speed, and relative humidity. `OpenMeteoWeatherHistoryDataAccessObject` retrieves the observations, which are used to generate historical weather charts for 1-day, 1-week, 1-month, and 1-year time ranges.

**Libraries used by the weather:** JavaFX 17 (`LineChart` and `BarChart`) is used to visualize historical temperature, precipitation, wind speed, and humidity data. Gson is used to parse JSON responses from the Open-Meteo APIs.

---

## Design Diagrams
### UML Class Diagram
### Sequence Diagrams

---
## Design Diagrams
### UML Class Diagram
### Sequence Diagrams
---
## How to Run
Run `app.Main` (or `app.WatchlistLauncher`). Databento is the default price source.
To use it, [create a Databento account](https://databento.com/signup) and obtain an API key from the [Databento API Keys portal](https://databento.com/portal/api-keys). 
Registration requires payment card information, although new accounts receive $125 USD in free data credits valid for six months. Usage beyond these credits may incur charges.
Set `DATABENTO_API_KEY` in your run configuration's environment variables before
starting the app. Keep your key out of source code and version control.

The Prices and Watchlist tabs use Databento historical daily candles and the
latest close returned by those requests; they do not stream real-time quotes.
A missing key or API failure does not silently substitute sample prices.

For an explicit offline demo, set `AGRIBERG_DATA_SOURCE=demo`. Remove that
override, or set it to `databento`, to use the API again. Run UI tests with
`AGRIBERG_DATA_SOURCE=demo` so they do not make paid API requests.

To use the **Backtest** tab, also set `GEMINI_API_KEY` (create a key at https://aistudio.google.com/app/apikey). Optionally set `GEMINI_MODEL` to use another Gemini model; the default is `gemini-3.5-flash-lite`. Without a Gemini key the rest of the app works normally, and the Backtest tab replies that the AI isn't set up. Backtests usually need more than the 45 days of demo data, so use Databento for that tab.

If your JDK doesn't include JavaFX (for example Eclipse Temurin), running `app.Main` directly fails with "JavaFX runtime components are missing". Run `app.AppLauncher` instead, or the Maven goal `javafx:run`.

To use the **Map** tab, you must first [register an account](https://www.fao.org/faostat/en/#developer-portal) with FAOSTAT. Then, set the environment variables `FAOSTAT_USERNAME` and `FAOSTAT_PASSWORD` to the username and password respectively of the account you just created. The app will still launch if this step is skipped but a message will appear in the Map tab explaining the missing environment variables necessary for its functionality.

The **Weather** tab uses Open-Meteo's Geocoding and Historical Weather APIs and does not require an API key, but an internet connection is necessary. The Weather tab remains functional when `AGRIBERG_DATA_SOURCE=demo` is enabled, as this setting only affects commodity market data.

---
## Notes
[Any additional project information.]
