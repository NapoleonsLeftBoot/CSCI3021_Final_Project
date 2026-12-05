# HoliDaily

**Team:** Moon Gibson, Cristian Gonzalez, Madeleine Stamp

**Deployed URL:** https://quiver-clammy-property.ngrok-free.dev/holidaily/

Note: the site is hosted through an ngrok tunnel, which shows a warning page on the first visit. Click **Visit Site** to continue to the application.

**Test account:** username `test`, password `12345678`

## Database and tools

- Database: MySQL 8.4, accessed through JDBC
- Server: Tomcat 9, Java 26, Maven
- LLM: Google Gemini (free tier)

## Setup and run

1. Create an empty MySQL database named `holidaily` and run `holidaily.sql` in it.

2. The backend reads the database login from a file named `db.properties`, which is ignored by git because it holds the database password. Place your own `db.properties` in `src/main/resources` (in NetBeans: Other Sources/src/main/resources/\<default package\>). It must contain:

   ```
   db.url=jdbc:mysql://localhost:3306/holidaily
   db.user=your username
   db.password=your password
   ```

3. The LLM API key is read from the environment variable `GEMINI_API_KEY`.

**JDBC connection details:** MySQL driver, host `localhost`, port `3306`, database `holidaily`.

## Servlets and REST endpoints

| Servlet | URL | Method | Agent tool |
|---|---|---|---|
| RegisterServlet | `/api/register` | POST | none |
| LoginServlet | `/api/login` | POST | none |
| SessionServlet | `/api/session` | GET | none |
| HolidayServlet | `/api/holliday?date=YYYY-MM-DD` | GET | none |
| DailyPuzzleServlet | `/api/daily-puzzle` | GET | none |
| AgentServlet | `/api/agent` | POST | Runs the agent loop. Executes getUpcomingTheme, validateTheme, calculateScore, and addUserPuzzle (with `submitPuzzle: true`, inserts into `puzzles`) through AgentToolExecutor |
| DictionaryCheckServlet | `/api/tools/dictionary` | GET, POST | dictionaryCheck |
| ProfanityCheckServlet | `/api/tools/profanity` | GET, POST | profanityCheck |
| PuzzleVerifyServlet | `/api/tools/PuzzleVerify` | GET, POST | puzzleVerify |
| CalculateSolutionServlet | `/api/tools/CalculateSolution` | GET, POST | calculateSolution |
