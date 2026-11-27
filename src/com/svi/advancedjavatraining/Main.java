package com.svi.advancedjavatraining;

import com.svi.advancedjavatraining.object.City;
import com.svi.advancedjavatraining.object.CityInfo;
import com.svi.advancedjavatraining.object.PopulationData;
import com.svi.advancedjavatraining.object.Province;
import com.svi.advancedjavatraining.utils.JSONFileReader;
import com.svi.advancedjavatraining.utils.PopulationFileWriter;
import com.svi.advancedjavatraining.utils.WebLoader;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class Main {

	/** Worker threads per CPU core. The tasks mostly sit waiting on web calls and file reads
	 (sleep/I/O), so many more threads than cores can run at once without slowing each other.*/
	private static final int THREADS_PER_CORE = 8;

	/**Population used when a city has no population file or the file has no value. */
	private static final double DEFAULT_POPULATION = 0;

	public static void main(String[] args) throws Exception {
		long startTime = System.nanoTime();


		// WORK AREA

		int poolSize = Runtime.getRuntime().availableProcessors() * THREADS_PER_CORE;
		ExecutorService executor = Executors.newFixedThreadPool(poolSize);

		try {
			// 1. Load provinces and cities at the same time (own WebLoader per task)
			Future<List<Province>> provinceFuture = executor.submit(() -> new WebLoader().getProvinces());
			Future<List<City>> cityFuture = executor.submit(() -> new WebLoader().getCities());

			List<Province> provinces = provinceFuture.get();
			List<City> cities = cityFuture.get();

			// 2. Province key -> province name (the folder name)
			Map<String, String> provinceNamesByKey = new HashMap<>();
			for (Province province : provinces) {
				provinceNamesByKey.put(province.getKey(), province.getName());
			}

			// 3. One task per city: read its population file, default to 0
			List<Future<PopulationData>> populationFutures = new ArrayList<>();
			for (City city : cities) {
				String provinceName = provinceNamesByKey.get(city.getProvince());
				String fileName = (city.getName());
				String cityName = city.getName();

				populationFutures.add(executor.submit(() -> {
					CityInfo info = new JSONFileReader(provinceName, fileName).getData();
					double population = (info == null) ? DEFAULT_POPULATION : info.getPopulation();
					return new PopulationData(provinceName, cityName, population);
				}));
			}

			// 4. Collect on the main thread only (the writer is not thread-safe)
			PopulationFileWriter writer = new PopulationFileWriter();
			double totalPopulation = 0;
			int citiesWithPopulation = 0;

			for (Future<PopulationData> future : populationFutures) {
				PopulationData data = future.get();
				writer.addPopulationRecord(data);
				totalPopulation += data.getPopulation();
				if (data.getPopulation() > DEFAULT_POPULATION) {
					citiesWithPopulation++;
				}
			}

			writer.writeToFile();

			System.out.println(cities.size() + " cities, " + citiesWithPopulation + " with population");
			System.out.println(String.format("Total population: %,.0f", totalPopulation));
		} finally {
			executor.shutdown();
		}
		// END WORK AREA
		long endTime = System.nanoTime();
		long totalTime = endTime - startTime;
		long millis = TimeUnit.NANOSECONDS.toMillis(totalTime);

		long seconds = TimeUnit.NANOSECONDS.toSeconds(totalTime);

		long minutes = TimeUnit.NANOSECONDS.toMinutes(totalTime);

		long hours = TimeUnit.NANOSECONDS.toHours(totalTime);

		String time = String.format("%d:%02d:%02d.%03d", hours, minutes, seconds, millis);
		System.out.println(time);
	}
}
