# Team Project

Please keep this up-to-date with information about your project throughout the term.

The readme should include information such as:
- a summary of what your application is all about
- a list of the user stories, along with who is responsible for each one
- information about the API(s) that your project uses 
- screenshots or animations demonstrating current functionality

By keeping this README up-to-date,
your team will find it easier to prepare for the final presentation
at the end of the term.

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
Primary Actor: User<br>
Precondition: Historical price data is available for the selected commodity.<br>
Trigger: The user enters a strategy description in the backtest tab.<br>
Main Success Scenario:
1. User describes a strategy in plain language, such as "buy wheat when the 20-day average crosses above the 50-day average, sell when it crosses below".
2. System converts the description into entry and exit rules and displays them, along with any assumptions it made, for the user to confirm.
3. User confirms the rules and selects a date range and starting capital.
4. System runs the strategy over the historical prices and simulates each trade.
5. System displays the results: total return, maximum drawdown, win rate, a comparison against buy-and-hold, an equity curve, and the list of trades.
6. User adjusts the strategy, such as adding a stop loss, and the system reruns the backtest and shows the new results beside the previous ones.

Success Outcome: The user can evaluate and refine a strategy based on how it would have performed on historical data.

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
Primary Actor: User<br>
Precondition: Weather data is available for the selected region.<br>
Trigger: The user selects a region in the weather tab.<br>
Main Success Scenario:
1. User selects an agricultural region.
2. System retrieves temperature and rainfall data.
3. User selects a date range.
4. System displays historical weather trends.

Success Outcome: The user can view weather conditions and trends for the selected agricultural region.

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
(Add additional entities as needed.)
---
## API Usage
**API Name:**
**Documentation:** [Link]
**How it is used in the program:**
---
## Design Diagrams
### UML Class Diagram
### Sequence Diagrams
---
## How to Run
Run `app.Main` (or `app.WatchlistLauncher`). Databento is the default price source.
Set `DATABENTO_API_KEY` in your run configuration's environment variables before
starting the app. Keep your key out of source code and version control.

The Prices and Watchlist tabs use Databento historical daily candles and the
latest close returned by those requests; they do not stream real-time quotes.
A missing key or API failure does not silently substitute sample prices.

For an explicit offline demo, set `AGRIBERG_DATA_SOURCE=demo`. Remove that
override, or set it to `databento`, to use the API again. Run UI tests with
`AGRIBERG_DATA_SOURCE=demo` so they do not make paid API requests.
---
## Notes
[Any additional project information.]
