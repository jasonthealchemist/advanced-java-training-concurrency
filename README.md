# Advanced Java Exercise: Concurrency
 
A training exercise on loading data faster using `ExecutorService` and `Future`.
 
## What it does
 
1. Loads the provinces and cities from the web (JSON) at the same time.
2. Matches each city to its province using the province key.
3. Reads each city's population file from `Input/<Province Name>/<City>.json`, one task per city, all running in parallel.
4. Uses a population of 0 for cities with no file or no value.
5. Adds up the population of all cities and prints the total.
6. Writes all the data to `Output/PopulationData.xlsx`.
## How it works
 
- A fixed thread pool runs the tasks. Pool size is the number of CPU cores times `THREADS_PER_CORE`.
- All tasks are submitted first, and results are collected afterwards with `Future.get()`. This lets the waiting (web calls and file reads) overlap instead of happening one after another.
- Each web task creates its own `WebLoader`, because the class is not thread-safe.
- Only the main thread adds records to the Excel writer, because the writer is not thread-safe.
- The executor is shut down in a `finally` block so the program can exit.
## Requirements
 
- Java 11 or higher (the provided code uses `String.isBlank()`)
- Maven (dependencies are in `pom.xml`)
- Internet connection (for the web data)
## How to run
 
Run `Main` from the project root folder, so the `Input` and `Output` folders are found. The `Output` folder must exist.
 
## Result
 
- Total population: **47,717,349**
- The Excel output matches the sample output provided with the exercise.
- The program also prints how long the run took.
## What I learned
 
- Futures help when most of the time is spent waiting, not computing.
- Submit all tasks first, then collect the results.
- Shared objects that are not thread-safe should only be used by one thread.
## Author
 
Jason Adrian C. Nuñez
 
